package dev.rics.seamless_loading_screen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.DyeColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Client config stored in config/rics_seamless_loading_screen.json. Values are clamped on load and on save. */
public final class SeamlessConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("rics_seamless_loading_screen");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static final int MAX_TICKS = 1200;
    public static final int MIN_BLUR = 1;
    public static final int MAX_BLUR = 10;
    public static final float MAX_SOUND = 10f;

    public enum Resolution {
        NATIVE(0, 0, "Native"),
        NORMAL(4000, 1600, "Normal"),
        R4K(4000, 2160, "4K"),
        R8K(7900, 4320, "8K");

        public final int width, height;
        public final String label;

        Resolution(int width, int height, String label) {
            this.width = width;
            this.height = height;
            this.label = label;
        }

        static Resolution parse(String value, Resolution fallback) {
            if (value == null) return fallback;
            String v = value.trim().toUpperCase(Locale.ROOT);
            for (Resolution r : values()) {
                if (r.name().equals(v) || r.label.equalsIgnoreCase(v)) return r;
            }
            return fallback;
        }
    }

    // Display (player-configurable)
    public int time = 80;
    public int fade = 20;
    public boolean disableCamera = true;
    public boolean showLoadingBar = true;
    public DyeColor loadingBarColor = DyeColor.RED;
    // Locked to defaults for players (fields kept so old JSON still loads; clamp forces these)
    public boolean playSoundEffect = false;
    public String soundEffect = "minecraft:ui.toast.out";
    public float soundVolume = 1f;
    public float soundPitch = 1f;
    public boolean enableScreenshotBlur = false;
    public int screenshotBlurStrength = 5;
    public int tintColor = 0x212121;
    public int tintStrength = 30;
    /** Locked to native window size so ultrawide (and any aspect) captures the full view. */
    public Resolution resolution = Resolution.NATIVE;
    // Capturing
    public boolean archiveScreenshots = false;
    public boolean updateWorldIcon = false;
    public boolean saveScreenshotsByUsername = false;
    // Servers (blacklist field kept but unused by gameplay)
    public DisplayMode defaultServerMode = DisplayMode.ENABLED;
    public List<String> blacklistedAddresses = new ArrayList<>(List.of("play.wynncraft.com"));

    private static SeamlessConfig current = new SeamlessConfig();

    public static SeamlessConfig get() {
        return current;
    }

    public static SeamlessConfig defaults() {
        return new SeamlessConfig();
    }

    public static void set(SeamlessConfig config) {
        config.clamp();
        current = config;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("rics_seamless_loading_screen.json");
    }

    public SeamlessConfig copy() {
        return fromJson(toJson());
    }

    void clamp() {
        time = Math.clamp(time, 0, MAX_TICKS);
        fade = Math.clamp(fade, 0, MAX_TICKS);
        if (loadingBarColor == null) loadingBarColor = DyeColor.RED;
        // Always use the built-in defaults for options no longer shown to the player.
        playSoundEffect = false;
        soundEffect = "minecraft:ui.toast.out";
        soundVolume = 1f;
        soundPitch = 1f;
        enableScreenshotBlur = false;
        screenshotBlurStrength = 5;
        tintColor = 0x212121;
        tintStrength = 30;
        resolution = Resolution.NATIVE;
        if (defaultServerMode == null) defaultServerMode = DisplayMode.ENABLED;
        if (blacklistedAddresses == null) blacklistedAddresses = new ArrayList<>();
        blacklistedAddresses.removeIf(s -> s == null || s.isBlank());
    }

    public static void load() {
        Path file = path();
        SeamlessConfig loaded = new SeamlessConfig();
        if (Files.isRegularFile(file)) {
            try {
                loaded = fromJson(JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject());
            } catch (Exception e) {
                LOGGER.warn("Could not read {}, using defaults", file, e);
            }
        }
        set(loaded);
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(current.toJson()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.warn("Could not write {}", path(), e);
        }
    }

    JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("time", time);
        o.addProperty("fade", fade);
        o.addProperty("disableCamera", disableCamera);
        o.addProperty("showLoadingBar", showLoadingBar);
        o.addProperty("loadingBarColor", loadingBarColor.getSerializedName());
        o.addProperty("playSoundEffect", playSoundEffect);
        o.addProperty("soundEffect", soundEffect);
        o.addProperty("soundVolume", soundVolume);
        o.addProperty("soundPitch", soundPitch);
        o.addProperty("enableScreenshotBlur", enableScreenshotBlur);
        o.addProperty("screenshotBlurStrength", screenshotBlurStrength);
        o.addProperty("tintColor", String.format(Locale.ROOT, "#%06x", tintColor & 0xFFFFFF));
        o.addProperty("tintStrength", tintStrength);
        o.addProperty("resolution", resolution.name());
        o.addProperty("archiveScreenshots", archiveScreenshots);
        o.addProperty("updateWorldIcon", updateWorldIcon);
        o.addProperty("saveScreenshotsByUsername", saveScreenshotsByUsername);
        o.addProperty("defaultServerMode", defaultServerMode.name());
        JsonArray list = new JsonArray();
        blacklistedAddresses.forEach(list::add);
        o.add("blacklistedAddresses", list);
        return o;
    }

    static SeamlessConfig fromJson(JsonObject o) {
        SeamlessConfig c = new SeamlessConfig();
        c.time = getInt(o, "time", c.time);
        c.fade = getInt(o, "fade", c.fade);
        c.disableCamera = getBool(o, "disableCamera", c.disableCamera);
        c.showLoadingBar = getBool(o, "showLoadingBar", c.showLoadingBar);
        c.loadingBarColor = parseDye(getString(o, "loadingBarColor", null), c.loadingBarColor);
        c.playSoundEffect = getBool(o, "playSoundEffect", c.playSoundEffect);
        c.soundEffect = getString(o, "soundEffect", c.soundEffect);
        c.soundVolume = getFloat(o, "soundVolume", c.soundVolume);
        c.soundPitch = getFloat(o, "soundPitch", c.soundPitch);
        c.enableScreenshotBlur = getBool(o, "enableScreenshotBlur", c.enableScreenshotBlur);
        c.screenshotBlurStrength = getInt(o, "screenshotBlurStrength", c.screenshotBlurStrength);
        c.tintColor = parseColor(getString(o, "tintColor", null), c.tintColor);
        c.tintStrength = getInt(o, "tintStrength", c.tintStrength);
        c.resolution = Resolution.parse(getString(o, "resolution", null), c.resolution);
        c.archiveScreenshots = getBool(o, "archiveScreenshots", c.archiveScreenshots);
        c.updateWorldIcon = getBool(o, "updateWorldIcon", c.updateWorldIcon);
        c.saveScreenshotsByUsername = getBool(o, "saveScreenshotsByUsername", c.saveScreenshotsByUsername);
        c.defaultServerMode = DisplayMode.parse(getString(o, "defaultServerMode", null), c.defaultServerMode);
        if (o.get("blacklistedAddresses") instanceof JsonArray array) {
            c.blacklistedAddresses = new ArrayList<>();
            for (JsonElement e : array) {
                if (e.isJsonPrimitive()) c.blacklistedAddresses.add(e.getAsString().trim());
            }
        }
        c.clamp();
        return c;
    }

    static DyeColor parseDye(String value, DyeColor fallback) {
        if (value == null || value.isBlank()) return fallback;
        DyeColor color = DyeColor.byName(value.trim().toLowerCase(Locale.ROOT), null);
        return color != null ? color : fallback;
    }

    /** Accepts "#rrggbb", "rrggbb" or a decimal number; anything else keeps the fallback. */
    public static int parseColor(String value, int fallback) {
        if (value == null) return fallback;
        String v = value.trim();
        try {
            if (v.startsWith("#")) return Integer.parseInt(v.substring(1), 16) & 0xFFFFFF;
            if (v.matches("[0-9a-fA-F]{6}")) return Integer.parseInt(v, 16);
            return Integer.parseInt(v) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int getInt(JsonObject o, String key, int fallback) {
        try { return o.has(key) ? o.get(key).getAsInt() : fallback; } catch (Exception e) { return fallback; }
    }

    private static float getFloat(JsonObject o, String key, float fallback) {
        try { return o.has(key) ? o.get(key).getAsFloat() : fallback; } catch (Exception e) { return fallback; }
    }

    private static boolean getBool(JsonObject o, String key, boolean fallback) {
        try { return o.has(key) ? o.get(key).getAsBoolean() : fallback; } catch (Exception e) { return fallback; }
    }

    private static String getString(JsonObject o, String key, String fallback) {
        try { return o.has(key) ? o.get(key).getAsString() : fallback; } catch (Exception e) { return fallback; }
    }
}
