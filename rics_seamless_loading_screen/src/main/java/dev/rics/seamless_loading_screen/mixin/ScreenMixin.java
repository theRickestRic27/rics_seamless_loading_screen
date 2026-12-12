package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.SeamlessConfig;
import dev.rics.seamless_loading_screen.ScreenshotLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** While joining, the screenshot replaces the panorama and the menu darkening of every loading and progress screen. */
@Mixin(Screen.class)
abstract class ScreenMixin {
    @Shadow public int width;
    @Shadow public int height;

    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void rics_seamless$screenshotPanorama(GuiGraphicsExtractor graphics, float a, CallbackInfo ci) {
        if (!ScreenshotLoader.replacesBackground()) return;
        ScreenshotLoader.drawBackground(graphics, width, height);
        ci.cancel();
    }

    @Inject(method = "extractBlurredBackground", at = @At("HEAD"), cancellable = true)
    private void rics_seamless$screenshotBlur(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (ScreenshotLoader.replacesBackground() && !SeamlessConfig.get().enableScreenshotBlur) ci.cancel();
    }

    @Inject(method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("HEAD"), cancellable = true)
    private void rics_seamless$noMenuDarkening(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (ScreenshotLoader.replacesBackground()) ci.cancel();
    }

    /**
     * ConnectScreen has no own {@code keyPressed} (vanilla {@code shouldCloseOnEsc} is false).
     * Esc must invoke the hidden Cancel button's abort when a seamless screenshot is up.
     */
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void rics_seamless$escCancelsConnect(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        Screen self = (Screen) (Object) this;
        if (!(self instanceof ConnectScreen)) return;
        if (!event.isEscape() || !ScreenshotLoader.replacesBackground()) return;
        for (GuiEventListener child : self.children()) {
            if (child instanceof Button button) {
                button.onPress(event);
                cir.setReturnValue(true);
                return;
            }
        }
    }
}
