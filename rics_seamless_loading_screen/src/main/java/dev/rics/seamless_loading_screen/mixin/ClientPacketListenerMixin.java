package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.ScreenshotLoader;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Feeds the chunk-based loading progress used when the server sends no stage progress
 * (remote servers): reset when a new level load starts, count terrain chunks as they arrive.
 */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Inject(method = "handleLevelChunkWithLight", at = @At("HEAD"))
    private void rics_seamless$countChunk(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        ScreenshotLoader.onLevelChunkReceived();
    }

    @Inject(method = "startWaitingForNewLevel", at = @At("HEAD"))
    private void rics_seamless$resetChunks(LocalPlayer player, ClientLevel level, LevelLoadingScreen.Reason reason, CallbackInfo ci) {
        ScreenshotLoader.onWaitingForNewLevel();
    }
}
