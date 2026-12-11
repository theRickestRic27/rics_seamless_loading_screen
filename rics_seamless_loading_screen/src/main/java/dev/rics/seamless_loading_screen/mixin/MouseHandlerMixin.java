package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.SeamlessConfig;
import dev.rics.seamless_loading_screen.ScreenshotLoader;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void rics_seamless$lockCamera(double mousea, CallbackInfo ci) {
        if (ScreenshotLoader.isFading() && SeamlessConfig.get().disableCamera) ci.cancel();
    }
}
