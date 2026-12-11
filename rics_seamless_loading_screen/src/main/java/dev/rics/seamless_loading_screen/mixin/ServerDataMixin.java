package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.DisplayMode;
import dev.rics.seamless_loading_screen.ServerDataExtension;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Same servers.dat key as the original mod, so per-server modes set with it keep working. */
@Mixin(ServerData.class)
abstract class ServerDataMixin implements ServerDataExtension {
    @Unique private static final String KEY = "screenshotDisplayMode";
    @Unique private DisplayMode rics_seamless$mode;

    @Override
    public DisplayMode rics_seamless$getDisplayMode() {
        return rics_seamless$mode;
    }

    @Override
    public void rics_seamless$setDisplayMode(DisplayMode mode) {
        rics_seamless$mode = mode;
    }

    @Inject(method = "read", at = @At("RETURN"))
    private static void rics_seamless$read(CompoundTag tag, CallbackInfoReturnable<ServerData> cir) {
        String stored = tag.getStringOr(KEY, "");
        ((ServerDataExtension) cir.getReturnValue()).rics_seamless$setDisplayMode(stored.isEmpty() ? null : DisplayMode.parse(stored, null));
    }

    @Inject(method = "write", at = @At("RETURN"))
    private void rics_seamless$write(CallbackInfoReturnable<CompoundTag> cir) {
        if (rics_seamless$mode != null) cir.getReturnValue().putString(KEY, rics_seamless$mode.name());
    }

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void rics_seamless$copy(ServerData other, CallbackInfo ci) {
        rics_seamless$mode = ((ServerDataExtension) other).rics_seamless$getDisplayMode();
    }
}
