package dev.rics.seamless_loading_screen;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Per-server choice of what happens with the screenshot. FREEZE shows the stored screenshot but never replaces it. */
public enum DisplayMode {
    ENABLED, FREEZE, DISABLED;

    public Component label() {
        return Component.translatable("rics_seamless_loading_screen.displayMode." + name().toLowerCase(Locale.ROOT));
    }

    public static DisplayMode parse(String value, DisplayMode fallback) {
        if (value == null) return fallback;
        for (DisplayMode mode : values()) {
            if (mode.name().equalsIgnoreCase(value.trim())) return mode;
        }
        return fallback;
    }
}
