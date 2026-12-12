package dev.rics.seamless_loading_screen.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.rics.common_lib.ui.ProgressBar;
import dev.rics.seamless_loading_screen.ScreenshotLoader;
import dev.rics.seamless_loading_screen.SeamlessConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With a seamless screenshot behind the join: hide "Logging in" / status and Cancel,
 * show ProgressBar info "Press Esc to cancel" (bar at 0% when the loading bar is on).
 * Esc abort is on {@link ScreenMixin} (ConnectScreen has no own {@code keyPressed}).
 */
@Mixin(ConnectScreen.class)
abstract class ConnectScreenMixin {
    @Unique
    private final ProgressBar rics_seamless$hintBar = new ProgressBar();

    @Inject(method = "startConnecting", at = @At("HEAD"))
    private static void rics_seamless$selectServer(Screen parent, Minecraft minecraft, ServerAddress address, ServerData data,
                                                   boolean quickPlay, TransferState transfer, CallbackInfo ci) {
        if (minecraft.gui.screen() instanceof ConnectScreen) return;
        ScreenshotLoader.selectServer(address, data);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void rics_seamless$hideCancel(CallbackInfo ci) {
        if (!ScreenshotLoader.replacesBackground()) return;
        Screen self = (Screen) (Object) this;
        for (GuiEventListener child : self.children()) {
            if (child instanceof Button button) {
                button.visible = false;
                button.active = false;
                break;
            }
        }
    }

    @WrapWithCondition(method = "extractRenderState",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;centeredText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
    private boolean rics_seamless$noStatusText(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
        return !ScreenshotLoader.replacesBackground();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void rics_seamless$hint(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!ScreenshotLoader.replacesBackground()) return;
        SeamlessConfig config = SeamlessConfig.get();
        rics_seamless$hintBar
                .setProgress(0f)
                .setColor(config.loadingBarColor)
                .setInfo("Press Esc to cancel")
                .setDrawBar(config.showLoadingBar)
                .draw(graphics, graphics.guiWidth(), graphics.guiHeight());
    }
}
