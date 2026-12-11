package dev.rics.seamless_loading_screen.mixin;

import dev.rics.seamless_loading_screen.DisplayMode;
import dev.rics.seamless_loading_screen.SeamlessConfig;
import dev.rics.seamless_loading_screen.ServerDataExtension;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the per-server "Seamless Screen" mode under the resource pack button and moves Done/Cancel down one row. */
@Mixin(ManageServerScreen.class)
abstract class ManageServerScreenMixin extends Screen {
    @Shadow @Final private ServerData serverData;

    private ManageServerScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void rics_seamless$addModeButton(CallbackInfo ci) {
        int firstMoved = height / 4 + 96 + 18;
        for (GuiEventListener child : children()) {
            if (child instanceof Button button && !(child instanceof CycleButton<?>) && button.getY() >= firstMoved) {
                button.setY(button.getY() + 24);
            }
        }
        ServerDataExtension data = (ServerDataExtension) serverData;
        DisplayMode stored = data.rics_seamless$getDisplayMode();
        addRenderableWidget(CycleButton.builder(DisplayMode::label, stored != null ? stored : SeamlessConfig.get().defaultServerMode)
                .withValues(DisplayMode.values())
                .create(width / 2 - 100, height / 4 + 96, 200, 20,
                        Component.translatable("rics_seamless_loading_screen.displayMode"),
                        (button, value) -> data.rics_seamless$setDisplayMode(value)));
    }
}
