package dev.rics.seamless_loading_screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.rics.common_lib.client.ConfigKeybinds;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class SeamlessLoadingScreen implements ClientModInitializer {
    public static final String MOD_ID = "rics_seamless_loading_screen";

    private static boolean migratedKey;

    @Override
    public void onInitializeClient() {
        SeamlessConfig.load();
        ConfigKeybinds.registerOpenConfig(MOD_ID, ConfigKeybinds.KP_4, SeamlessConfigScreen::new);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "fade"), ScreenshotLoader::extractFade);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (!migratedKey) {
                migratedKey = true;
                // 0.2.1 unbound (unknown) or 0.2.2 GLFW 324 override the SDL Keypad 4 default until reset.
                KeyMapping key = KeyMapping.get("key." + MOD_ID + ".config");
                if (key != null) {
                    String saved = key.saveString();
                    if (key.isUnbound() || "key.keyboard.324".equals(saved) || "key.keyboard.unknown".equals(saved)) {
                        key.setKey(InputConstants.Type.KEYBOARD.getOrCreate(ConfigKeybinds.KP_4));
                        minecraft.options.save();
                    }
                }
            }
            ScreenshotLoader.tick();
            LeaveCapture.tick();
        });
    }
}
