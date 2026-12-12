package dev.rics.seamless_loading_screen.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.rics.seamless_loading_screen.LoadingProgressBar;
import dev.rics.seamless_loading_screen.ScreenshotLoader;
import dev.rics.seamless_loading_screen.SeamlessConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * With a seamless screenshot behind the join: hide "Logging in" / status and Cancel,
 * show ProgressBar info "Press Esc to cancel" (bar at 0% when the loading bar is on), Esc aborts like Cancel.
 */
@Mixin(ConnectScreen.class)
abstract class ConnectScreenMixin {
    @Unique
    private Button rics_seamless$cancel;
    @Unique
    private final LoadingProgressBar rics_seamless$hintBar = new LoadingProgressBar();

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
                rics_seamless$cancel = button;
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

    /** Vanilla ConnectScreen returns false from shouldCloseOnEsc; Esc must call Cancel's abort. */
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void rics_seamless$escCancels(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!event.isEscape() || !ScreenshotLoader.replacesBackground()) return;
        if (rics_seamless$cancel == null) return;
        rics_seamless$cancel.onPress(event);
        cir.setReturnValue(true);
    }
}
