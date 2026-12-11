package dev.rics.seamless_loading_screen;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Delays leaving a world (disconnect button, kick, window close) by a few frames: the world is rendered once
 * more at the capture resolution, copied from the GPU, written to disk, then the original leave call runs.
 */
public final class LeaveCapture {
    private static final Logger LOGGER = LoggerFactory.getLogger("rics_seamless_loading_screen");
    /** Frames rendered after the request before the capture, so camera and resolution changes are applied. */
    private static final int WARMUP_FRAMES = 2;
    private static final long TIMEOUT_NANOS = 3_000_000_000L;

    private static Runnable continuation;
    /** Window close: the JVM exits right after the leave call, so the file must be written first. */
    private static boolean waitForSave;
    private static long requestedAt;
    private static boolean bypass;
    private static boolean captureRequested;
    private static int framesLeft;
    private static long deadline;
    private static boolean resized;
    private static int savedWidth, savedHeight;
    private static Path target;
    private static Path iconTarget;

    private LeaveCapture() {}

    /**
     * Called at the start of a leave method. Returns true when the call must be cancelled because it will be
     * re-run after the screenshot is saved.
     */
    public static boolean intercept(Runnable leave, boolean waitForFile) {
        if (bypass) return false;
        if (continuation != null) return true;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return false;
        if (ScreenshotLoader.displayMode != DisplayMode.ENABLED || ScreenshotLoader.file() == null) return false;

        continuation = leave;
        waitForSave = waitForFile;
        requestedAt = System.nanoTime();
        target = ScreenshotLoader.file();
        IntegratedServer server = minecraft.getSingleplayerServer();
        iconTarget = SeamlessConfig.get().updateWorldIcon && server != null ? server.getWorldScreenshotFile().orElse(null) : null;
        minecraft.options.setCameraType(CameraType.FIRST_PERSON);

        SeamlessConfig.Resolution resolution = SeamlessConfig.get().resolution;
        if (resolution != SeamlessConfig.Resolution.NATIVE) {
            Window window = minecraft.getWindow();
            savedWidth = window.getWidth();
            savedHeight = window.getHeight();
            window.setWidth(resolution.width);
            window.setHeight(resolution.height);
            resized = true;
        }
        captureRequested = true;
        framesLeft = WARMUP_FRAMES;
        deadline = System.nanoTime() + TIMEOUT_NANOS;
        return true;
    }

    /** Called inside GameRenderer.render right after the level is drawn, before the GUI. */
    public static void onLevelRendered(RenderTarget mainTarget) {
        if (!captureRequested || --framesLeft > 0) return;
        captureRequested = false;
        Path file = target;
        Path icon = iconTarget;
        boolean archive = SeamlessConfig.get().archiveScreenshots;
        boolean wait = waitForSave;
        Screenshot.takeScreenshot(mainTarget, image -> {
            restoreWindow();
            Util.ioPool().execute(() -> {
                try {
                    save(image, file, icon, archive);
                } finally {
                    image.close();
                    if (wait) Minecraft.getInstance().schedule(LeaveCapture::finish);
                }
            });
            if (!wait) Minecraft.getInstance().schedule(LeaveCapture::finish);
        });
    }

    /** Client tick: gives up when the frame never came (minimized window, render error). */
    public static void tick() {
        if (continuation != null && System.nanoTime() > deadline) {
            LOGGER.warn("Leave screenshot timed out, leaving without it");
            captureRequested = false;
            restoreWindow();
            finish();
        }
    }

    private static void restoreWindow() {
        if (!resized) return;
        resized = false;
        Window window = Minecraft.getInstance().getWindow();
        window.setWidth(savedWidth);
        window.setHeight(savedHeight);
    }

    private static void finish() {
        Runnable leave = continuation;
        continuation = null;
        if (leave == null) return;
        LOGGER.info("Leave delayed {} ms by the screenshot", (System.nanoTime() - requestedAt) / 1_000_000);
        bypass = true;
        try {
            leave.run();
        } finally {
            bypass = false;
        }
    }

    private static void save(NativeImage image, Path file, Path icon, boolean archive) {
        long start = System.nanoTime();
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            image.writeToFile(temp);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            if (archive) {
                String name = file.getFileName().toString();
                name = name.substring(0, name.length() - 4) + "_" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date()) + ".png";
                Path archived = ScreenshotLoader.baseDir().resolve("archive").resolve(name);
                Files.createDirectories(archived.getParent());
                Files.copy(file, archived, StandardCopyOption.REPLACE_EXISTING);
            }
            LOGGER.info("Saved leave screenshot {} ({}x{}) in {} ms", file, image.getWidth(), image.getHeight(),
                    (System.nanoTime() - start) / 1_000_000);
        } catch (Exception e) {
            LOGGER.error("Could not save the leave screenshot {}", file, e);
        }
        if (icon != null) saveIcon(image, icon);
    }

    private static void saveIcon(NativeImage image, Path icon) {
        int w = image.getWidth(), h = image.getHeight(), x = 0, y = 0;
        if (w > h) {
            x = (w - h) / 2;
            w = h;
        } else {
            y = (h - w) / 2;
            h = w;
        }
        try (NativeImage scaled = new NativeImage(64, 64, false)) {
            image.resizeSubRectTo(x, y, w, h, scaled);
            scaled.writeToFile(icon);
        } catch (Exception e) {
            LOGGER.error("Could not update the world icon {}", icon, e);
        }
    }
}
