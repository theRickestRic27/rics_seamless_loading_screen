package dev.rics.seamless_loading_screen;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.rics.common_lib.client.ConfigKeybinds;

/**
 * Mod Menu entry. Provided factories from Common Lib alone did not open Configure for this mod.
 */
public final class SeamlessModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            var factory = ConfigKeybinds.screenFactory(SeamlessLoadingScreen.MOD_ID);
            if (factory != null) return factory.apply(parent);
            return new SeamlessConfigScreen(parent);
        };
    }
}
