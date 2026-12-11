package dev.rics.seamless_loading_screen;

/** Added to ServerData: the per-server display mode, stored in servers.dat as "screenshotDisplayMode". Null means "use the config default". */
public interface ServerDataExtension {
    DisplayMode rics_seamless$getDisplayMode();

    void rics_seamless$setDisplayMode(DisplayMode mode);
}
