package dev.rics.seamless_loading_screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class SeamlessLoadingScreen implements ClientModInitializer {
    public static final String MOD_ID = "rics_seamless_loading_screen";

    private static KeyMapping openConfig;

    @Override
    public void onInitializeClient() {
        SeamlessConfig.load();
        // Default KP_4 (324) per config-open-keybind.mdc.
        openConfig = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.rics_seamless_loading_screen.config",
                InputConstants.Type.KEYBOARD,
                324,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"))));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "fade"), ScreenshotLoader::extractFade);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            ScreenshotLoader.tick();
            LeaveCapture.tick();
            while (openConfig.consumeClick()) {
                minecraft.gui.setScreen(new SeamlessConfigScreen(minecraft.gui.screen()));
            }
        });
    }
}
