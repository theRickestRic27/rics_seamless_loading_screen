package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.SeamlessConfig;
import dev.rics.seamless_loading_screen.ScreenshotLoader;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The vanilla blur reads its radius from this option; the screenshot blur uses its own strength instead. */
@Mixin(Options.class)
abstract class OptionsMixin {
    @Inject(method = "getMenuBackgroundBlurriness", at = @At("RETURN"), cancellable = true)
    private void rics_seamless$blurStrength(CallbackInfoReturnable<Integer> cir) {
        if (ScreenshotLoader.blurActive()) cir.setReturnValue(SeamlessConfig.get().screenshotBlurStrength);
    }
}
