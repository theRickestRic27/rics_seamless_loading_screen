package dev.rics.seamless_loading_screen.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.rics.seamless_loading_screen.LoadingProgressBar;
import dev.rics.seamless_loading_screen.ScreenshotLoader;
import dev.rics.seamless_loading_screen.SeamlessConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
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

    /** Hide the vanilla loading progress bar; a raid-style bar is drawn instead when enabled. */
    @WrapWithCondition(method = "extractRenderState",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/LevelLoadingScreen;drawProgressBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V"))
    private boolean rics_seamless$noProgressBar(LevelLoadingScreen screen, GuiGraphicsExtractor graphics, int a, int b, int c, int d, float progress) {
        return !ScreenshotLoader.replacesBackground();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void rics_seamless$raidBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!ScreenshotLoader.replacesBackground()) return;
        SeamlessConfig config = SeamlessConfig.get();
        if (!config.showLoadingBar) return;
        LoadingProgressBar.draw(graphics, graphics.guiWidth(), graphics.guiHeight(), smoothedProgress, config.loadingBarColor);
    }
}
