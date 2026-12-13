package dev.rics.seamless_loading_screen;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.SharedConstants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Picks the screenshot file for the world being joined, shows it behind the loading screens and fades it out
 * over the world once the level is ready. All methods run on the client thread.
 */
public final class ScreenshotLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger("rics_seamless_loading_screen");
    private static final Pattern RESERVED_FILENAMES = Pattern.compile(".*\\.|(?:COM|CLOCK\\$|CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\\..*)?", Pattern.CASE_INSENSITIVE);
    public static final Identifier SCREENSHOT = Identifier.fromNamespaceAndPath(SeamlessLoadingScreen.MOD_ID, "screenshot");
    /** Mode of the world being joined or played; decides whether leaving takes a new screenshot. */
    public static DisplayMode displayMode = DisplayMode.ENABLED;
    /** Screenshot file of the current world, relative to the game directory. Null outside a world. */
    private static Path file;

    private static boolean loaded;
    private static double imageRatio = 16 / 9.0;
    private static boolean replaceBackground;
    private static boolean fadePending;
    private static boolean fading;
    private static int fadeAge;
    private static int holdTicks;
    private static int fadeTicks;
    // Remote servers send no stage progress (vanilla draws no bar there), so terrain progress is
    // counted from chunk packets instead: 7x7 chunks around the player, the vanilla tracker's count.
    private static final int EXPECTED_PLAYER_CHUNKS = 49;
    private static boolean countingChunks;
    private static int chunksSinceLevelStart;
    private static float mpLoadProgress;

    private ScreenshotLoader() {}

    public static Path file() {
        return file;
    }

    public static boolean replacesBackground() {
        return replaceBackground && loaded;
    }

    public static boolean isFading() {
        return fading;
    }

    /** New level load (login or dimension change): restart the chunk count behind the loading bar. */
    public static void onWaitingForNewLevel() {
        chunksSinceLevelStart = 0;
        countingChunks = true;
        mpLoadProgress = 0f;
    }

    public static void onLevelChunkReceived() {
        if (countingChunks) chunksSinceLevelStart++;
    }

    /** Smoothed chunk-based progress for loads without server stage progress (remote servers). */
    public static float mpLoadProgress() {
        return mpLoadProgress;
    }

    public static boolean blurActive() {
        return SeamlessConfig.get().enableScreenshotBlur && (replacesBackground() || fading);
    }

    public static void selectSingleplayer(String levelId) {
        displayMode = DisplayMode.ENABLED;
        select("singleplayer", levelId);
    }

    public static void selectServer(ServerAddress address, ServerData data) {
        displayMode = effectiveMode(address, data);
        if (data != null && data.isRealm()) select("realms", clean(data.name));
        else select("servers", clean(address.getHost()) + "_" + address.getPort());
    }

    public static DisplayMode effectiveMode(ServerAddress address, ServerData data) {
        SeamlessConfig config = SeamlessConfig.get();
        // blacklistedAddresses is kept in the config for compatibility but is not applied.
        DisplayMode stored = data instanceof ServerDataExtension ext ? ext.rics_seamless$getDisplayMode() : null;
        return stored != null ? stored : config.defaultServerMode;
    }

    @SuppressWarnings("unused")
    private static boolean matches(String blocked, ServerAddress address, ServerData data) {
        String b = blocked.trim().toLowerCase(Locale.ROOT);
        if (b.isEmpty()) return false;
        if (data != null && data.ip != null && data.ip.toLowerCase(Locale.ROOT).contains(b)) return true;
        return (address.getHost() + ":" + address.getPort()).toLowerCase(Locale.ROOT).contains(b);
    }

    private static void select(String folder, String name) {
        Path base = baseDir();
        file = base.resolve(folder).resolve(name + ".png");
        release();
        if (displayMode == DisplayMode.DISABLED) return;

        Path legacy = base.resolve("screenshots").resolve("worlds").resolve(folder).resolve(name + ".png");
        Path source = Files.isRegularFile(file) ? file : Files.isRegularFile(legacy) ? legacy : null;
        if (source == null) return;

        long start = System.nanoTime();
        try (InputStream in = Files.newInputStream(source)) {
            NativeImage image = fitToWindow(NativeImage.read(in));
            imageRatio = image.getWidth() / (double) image.getHeight();
            Minecraft.getInstance().getTextureManager().register(SCREENSHOT, new ScreenshotTexture(image));
            loaded = true;
            replaceBackground = true;
            fadePending = true;
            LOGGER.info("Loaded loading screenshot {} ({}x{}) in {} ms", source, image.getWidth(), image.getHeight(),
                    (System.nanoTime() - start) / 1_000_000);
        } catch (Exception e) {
            LOGGER.warn("Could not load the screenshot {}", source, e);
        }
    }

    /** Scales a large capture down to the window height once, so drawing it later is a plain 1:1 blit. */
    private static NativeImage fitToWindow(NativeImage image) {
        int targetHeight = Math.max(1, Minecraft.getInstance().getWindow().getHeight());
        if (image.getHeight() <= targetHeight) return image;
        int targetWidth = Math.max(1, (int) Math.round(image.getWidth() * (targetHeight / (double) image.getHeight())));
        NativeImage scaled = new NativeImage(targetWidth, targetHeight, false);
        image.resizeSubRectTo(0, 0, image.getWidth(), image.getHeight(), scaled);
        image.close();
        return scaled;
    }

    public static Path baseDir() {
        Path screenshots = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
        if (!SeamlessConfig.get().saveScreenshotsByUsername) return screenshots.resolve("worlds");
        User user = Minecraft.getInstance().getUser();
        UUID offline = UUIDUtil.createOfflinePlayerUUID(user.getName());
        UUID profile = user.getProfileId();
        String userDir = profile != null && !profile.equals(offline) ? clean(user.getName()) : "offline";
        return screenshots.resolve(userDir).resolve("worlds");
    }

    static String clean(String name) {
        for (char c : SharedConstants.ILLEGAL_FILE_CHARACTERS) name = name.replace(c, '_');
        if (RESERVED_FILENAMES.matcher(name).matches()) name = "_" + name + "_";
        if (name.length() > 255 - 4) name = name.substring(0, 255 - 4);
        return name;
    }

    /** Called from Gui.setScreen before the screen changes. */
    public static void onScreenChange(Screen next) {
        if (next == null) {
            replaceBackground = false;
            if (!fading) fadePending = false;
            return;
        }
        if (fading) endFade();
        if (next instanceof TitleScreen || next instanceof JoinMultiplayerScreen || next instanceof SelectWorldScreen
                || next instanceof DisconnectedScreen || next.getClass().getName().equals("com.mojang.realmsclient.RealmsMainScreen")) {
            replaceBackground = false;
            fadePending = false;
            countingChunks = false;
            file = null;
            release();
        }
    }

    /** Called when the level loading screen closes because the level is ready. */
    public static void onLevelReady() {
        countingChunks = false;
        if (!fadePending || !loaded) return;
        fadePending = false;
        replaceBackground = false;
        SeamlessConfig config = SeamlessConfig.get();
        holdTicks = config.time;
        fadeTicks = config.fade;
        if (holdTicks + fadeTicks <= 0) {
            release();
            return;
        }
        fading = true;
        fadeAge = 0;
        if (config.playSoundEffect) playSound(config);
    }

    private static void playSound(SeamlessConfig config) {
        Identifier id = Identifier.tryParse(config.soundEffect);
        SoundEvent sound = id == null ? null : BuiltInRegistries.SOUND_EVENT.getOptional(id).orElse(null);
        if (sound == null) sound = SoundEvents.UI_TOAST_OUT;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, config.soundPitch, config.soundVolume));
    }

    public static void tick() {
        if (countingChunks) {
            float target = Math.clamp(chunksSinceLevelStart / (float) EXPECTED_PLAYER_CHUNKS, 0f, 0.99f);
            mpLoadProgress += (target - mpLoadProgress) * 0.2f;
        }
        if (!fading) return;
        if (++fadeAge >= holdTicks + fadeTicks) endFade();
    }

    private static void endFade() {
        fading = false;
        release();
    }

    private static void release() {
        if (loaded) Minecraft.getInstance().getTextureManager().release(SCREENSHOT);
        loaded = false;
    }

    /** Replaces the panorama/world behind a loading screen. */
    public static void drawBackground(GuiGraphicsExtractor graphics, int width, int height) {
        draw(graphics, width, height, 1f);
        if (SeamlessConfig.get().enableScreenshotBlur) graphics.nextStratum();
    }

    /** HUD layer drawn over the world while the screenshot fades out. */
    public static void extractFade(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (!fading || !loaded) return;
        float age = fadeAge + delta.getGameTimeDeltaPartialTick(false);
        float alpha = age <= holdTicks || fadeTicks == 0 ? 1f : Math.clamp(1f - (age - holdTicks) / fadeTicks, 0f, 1f);
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        draw(graphics, width, height, alpha);

        Minecraft minecraft = Minecraft.getInstance();
        if (SeamlessConfig.get().enableScreenshotBlur && minecraft.gui.screen() == null) {
            graphics.nextStratum();
            graphics.blurBeforeThisStratum();
        }
    }

    /** Cover the GUI: scale to fill width and height, crop overflow (no grey side bars). */
    private static void draw(GuiGraphicsExtractor graphics, int width, int height, float alpha) {
        int w = (int) Math.round(imageRatio * height);
        int h = height;
        if (w < width) {
            w = width;
            h = Math.max(1, (int) Math.round(width / imageRatio));
        }
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        graphics.enableScissor(0, 0, width, height);
        graphics.blit(RenderPipelines.GUI_TEXTURED, SCREENSHOT, x, y, 0f, 0f, w, h, w, h, w, h, ARGB.white(alpha));
        graphics.disableScissor();
        SeamlessConfig config = SeamlessConfig.get();
        int tintAlpha = Math.round(255 * config.tintStrength / 100f * alpha);
        if (tintAlpha > 0) graphics.fill(0, 0, width, height, ARGB.color(tintAlpha, config.tintColor));
    }

    /** Linear filtering: the screenshot is drawn at about its own size, so this only smooths GUI-scale rounding. */
    private static final class ScreenshotTexture extends DynamicTexture {
        ScreenshotTexture(NativeImage image) {
            super(() -> "rics_seamless_loading_screen screenshot", image);
            this.sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                    FilterMode.LINEAR, FilterMode.LINEAR, false);
        }
    }
}
