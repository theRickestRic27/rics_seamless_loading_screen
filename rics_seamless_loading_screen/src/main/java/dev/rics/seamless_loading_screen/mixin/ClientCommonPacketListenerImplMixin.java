package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.LeaveCapture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.DisconnectionDetails;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A kick or a server-side disconnect: take the screenshot before the disconnect screen appears. */
@Mixin(ClientCommonPacketListenerImpl.class)
abstract class ClientCommonPacketListenerImplMixin {
    @Inject(method = "onDisconnect", at = @At("HEAD"), cancellable = true)
    private void rics_seamless$captureOnKick(DisconnectionDetails details, CallbackInfo ci) {
        if (!Minecraft.getInstance().isSameThread()) return;
        ClientCommonPacketListenerImpl self = (ClientCommonPacketListenerImpl) (Object) this;
        if (LeaveCapture.intercept(() -> self.onDisconnect(details), false)) ci.cancel();
    }
}
