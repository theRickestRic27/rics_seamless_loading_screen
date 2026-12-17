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
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With a seamless screenshot behind the join: hide "Logging in" / status and Cancel,
 * show ProgressBar info "Press Esc to cancel". The bar follows the connect phase and
 * creeps toward 90 % while a phase (usually resource-pack download) takes its time,
 * instead of sitting at 0 % for the whole login.
 * Esc abort is on {@link ScreenMixin} (ConnectScreen has no own {@code keyPressed}).
 */
@Mixin(ConnectScreen.class)
abstract class ConnectScreenMixin {
    @Shadow
    private Component status;

    @Unique
    private ProgressBar rics_seamless$hintBar;

    @Unique
    private long rics_seamless$connectStartedAt = Util.getMillis();

    @Inject(method = "startConnecting", at = @At("HEAD"))
    private static void rics_seamless$selectServer(Screen parent, Minecraft minecraft, ServerAddress address, ServerData data,
                                                   boolean quickPlay, TransferState transfer, CallbackInfo ci) {
        if (minecraft.gui.screen() instanceof ConnectScreen) return;
        ScreenshotLoader.selectServer(address, data);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void rics_seamless$hideCancel(CallbackInfo ci) {
        rics_seamless$connectStartedAt = Util.getMillis();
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
        // Lazy: mixin field initializers do not run for ConnectScreen's private constructor.
        if (rics_seamless$hintBar == null) rics_seamless$hintBar = new ProgressBar();
        // Drop the Esc hint as soon as the login reaches the joining phase, about a second before the
        // terrain loading screen takes over (Ric, 2026-12-15).
        String statusKey = status.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : "";
        boolean joining = statusKey.equals("connect.joining") || statusKey.equals("connect.transferring");
        rics_seamless$hintBar
                .setProgress(rics_seamless$connectProgress())
                .setColor(config.loadingBarColor)
                .setInfo(joining ? "" : Component.translatable("rics_seamless_loading_screen.connect.press_esc").getString())
                .setDrawBar(config.showLoadingBar)
                .draw(graphics, graphics.guiWidth(), graphics.guiHeight());
    }

    /** Phase base from the vanilla status key, creeping toward 90 % with elapsed connect time. */
    @Unique
    private float rics_seamless$connectProgress() {
        String key = status.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : "";
        float base = switch (key) {
            case "connect.connecting" -> 0.05f;
            case "connect.negotiating" -> 0.15f;
            case "connect.authorizing" -> 0.25f;
            case "connect.encrypting" -> 0.35f;
            case "connect.joining", "connect.transferring" -> 0.50f;
            default -> 0.50f;
        };
        double elapsedSeconds = Math.max(0L, Util.getMillis() - rics_seamless$connectStartedAt) / 1000.0;
        double creep = (0.9 - base) * (1.0 - Math.exp(-elapsedSeconds / 6.0));
        return (float) Math.min(0.9, base + creep);
    }
}
