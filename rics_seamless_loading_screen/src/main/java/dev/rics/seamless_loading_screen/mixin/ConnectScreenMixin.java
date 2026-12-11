package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.ScreenshotLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every multiplayer join (server list, direct connect, LAN, quick play, Realms) goes through startConnecting. */
@Mixin(ConnectScreen.class)
abstract class ConnectScreenMixin {
    @Inject(method = "startConnecting", at = @At("HEAD"))
    private static void rics_seamless$selectServer(Screen parent, Minecraft minecraft, ServerAddress address, ServerData data,
                                                   boolean quickPlay, TransferState transfer, CallbackInfo ci) {
        if (minecraft.gui.screen() instanceof ConnectScreen) return;
        ScreenshotLoader.selectServer(address, data);
    }
}
