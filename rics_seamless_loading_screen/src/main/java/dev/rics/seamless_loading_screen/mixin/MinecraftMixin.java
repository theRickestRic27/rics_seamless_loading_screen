package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.LeaveCapture;
import dev.rics.seamless_loading_screen.ScreenshotLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.WorldStem;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "doWorldLoad", at = @At("HEAD"))
    private void rics_seamless$selectWorld(LevelStorageSource.LevelStorageAccess access, PackRepository packs, WorldStem stem,
                                           Optional<GameRules> gameRules, boolean newWorld, CallbackInfo ci) {
        ScreenshotLoader.selectSingleplayer(access.getLevelId());
    }

    @Inject(method = "disconnectFromWorld", at = @At("HEAD"), cancellable = true)
    private void rics_seamless$captureOnDisconnect(Component message, CallbackInfo ci) {
        Minecraft self = (Minecraft) (Object) this;
        if (LeaveCapture.intercept(() -> self.disconnectFromWorld(message), false)) ci.cancel();
    }

    @Inject(method = "stop", at = @At("HEAD"), cancellable = true)
    private void rics_seamless$captureOnClose(CallbackInfo ci) {
        Minecraft self = (Minecraft) (Object) this;
        if (LeaveCapture.intercept(self::stop, true)) ci.cancel();
    }
}
