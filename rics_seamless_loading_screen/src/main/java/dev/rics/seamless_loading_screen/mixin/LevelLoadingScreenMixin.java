package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.ScreenshotLoader;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
abstract class LevelLoadingScreenMixin {
    /** The screen closes itself once the level is ready; that is where the fade over the world begins. */
    @Inject(method = "onClose", at = @At("HEAD"))
    private void rics_seamless$startFade(CallbackInfo ci) {
        ScreenshotLoader.onLevelReady();
    }

    /** Unloaded chunk cells become see-through so the screenshot shows behind the chunk map. */
    @ModifyArg(method = "extractChunksForRendering", index = 4,
            at = @At(value = "INVOKE", ordinal = 1,
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private static int rics_seamless$seeThroughChunks(int color) {
        return color == 0xFF000000 && ScreenshotLoader.replacesBackground() ? 0xAA000000 : color;
    }
}
