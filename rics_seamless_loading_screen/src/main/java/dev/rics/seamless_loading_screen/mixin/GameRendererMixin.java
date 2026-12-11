package dev.rics.seamless_loading_screen.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.rics.seamless_loading_screen.LeaveCapture;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Shadow @Final private RenderTarget mainRenderTarget;

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;tryTakeScreenshotIfNeeded()V"))
    private void rics_seamless$captureWorld(CallbackInfo ci) {
        LeaveCapture.onLevelRendered(mainRenderTarget);
    }
}
