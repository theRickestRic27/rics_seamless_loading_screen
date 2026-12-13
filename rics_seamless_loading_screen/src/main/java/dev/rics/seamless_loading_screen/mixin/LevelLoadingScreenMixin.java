package dev.rics.seamless_loading_screen.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.rics.common_lib.ui.ProgressBar;
import dev.rics.seamless_loading_screen.ScreenshotLoader;
import dev.rics.seamless_loading_screen.SeamlessConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.ChunkLoadStatusView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
abstract class LevelLoadingScreenMixin {
    @Shadow
    private float smoothedProgress;

    @Shadow
    private LevelLoadTracker loadTracker;

    /** The screen closes itself once the level is ready; that is where the fade over the world begins. */
    @Inject(method = "onClose", at = @At("HEAD"))
    private void rics_seamless$startFade(CallbackInfo ci) {
        ScreenshotLoader.onLevelReady();
    }

    /** With the screenshot as background the chunk map and the "Loading terrain" text are not drawn. */
    @WrapWithCondition(method = "extractRenderState",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/LevelLoadingScreen;extractChunksForRendering(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILnet/minecraft/server/level/progress/ChunkLoadStatusView;)V"))
    private boolean rics_seamless$noChunkMap(GuiGraphicsExtractor graphics, int a, int b, int c, int d, ChunkLoadStatusView view) {
        return !ScreenshotLoader.replacesBackground();
    }

    @WrapWithCondition(method = "extractRenderState",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;centeredText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
    private boolean rics_seamless$noLoadingText(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
        return !ScreenshotLoader.replacesBackground();
    }

    /**
     * The vanilla bar (200 px in the centre) is never drawn: the raid bar below replaces it in
     * singleplayer and multiplayer alike, at the multiplayer size, and with the bar turned off
     * nothing is drawn at all.
     */
    @WrapWithCondition(method = "extractRenderState",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/LevelLoadingScreen;drawProgressBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V"))
    private boolean rics_seamless$noProgressBar(LevelLoadingScreen screen, GuiGraphicsExtractor graphics, int a, int b, int c, int d, float progress) {
        return false;
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void rics_seamless$raidBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        SeamlessConfig config = SeamlessConfig.get();
        if (!config.showLoadingBar) return;
        // Integrated servers feed real stage progress; remote servers send none (stays 0), so
        // there the bar follows the terrain chunks received instead of sitting empty.
        float progress = loadTracker != null && loadTracker.hasProgress()
                ? smoothedProgress
                : ScreenshotLoader.mpLoadProgress();
        ProgressBar.draw(graphics, graphics.guiWidth(), graphics.guiHeight(), progress, config.loadingBarColor);
    }
}
