package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.ScreenshotLoader;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "setScreen", at = @At("HEAD"))
    private void rics_seamless$screenChange(Screen screen, CallbackInfo ci) {
        ScreenshotLoader.onScreenChange(screen);
    }
}
