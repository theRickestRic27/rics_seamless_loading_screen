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
    /** SDL scancode for keypad 4 (26.3 uses SDL, not GLFW 324). */
    public static final int KP_4 = 92;

    private static KeyMapping openConfig;
    private static boolean migratedKey;

    @Override
    public void onInitializeClient() {
        SeamlessConfig.load();
        openConfig = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.rics_seamless_loading_screen.config",
                InputConstants.Type.KEYBOARD,
                KP_4,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"))));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "fade"), ScreenshotLoader::extractFade);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (!migratedKey) {
                migratedKey = true;
                // 0.2.1 saved unbound as key.keyboard.unknown; that overrides a new default until reset.
                if (openConfig.isUnbound()) {
                    openConfig.setKey(InputConstants.Type.KEYBOARD.getOrCreate(KP_4));
                    minecraft.options.save();
                }
            }
            ScreenshotLoader.tick();
            LeaveCapture.tick();
            while (openConfig.consumeClick()) {
                minecraft.gui.setScreen(new SeamlessConfigScreen(minecraft.gui.screen()));
            }
        });
    }
}
