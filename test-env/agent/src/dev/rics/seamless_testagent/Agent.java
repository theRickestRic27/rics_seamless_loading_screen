package dev.rics.seamless_testagent;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/**
 * Test-only client mod for rics_seamless_loading_screen. Reads commands (one per line) from {@code <gameDir>/agent/cmd.txt},
 * runs them one per tick on the client thread and appends results to {@code <gameDir>/agent/agent.log}.
 * Commands: wait N | echo T | cmd T | screen | widgets | click LABEL | scroll N | shot | sp LEVELID | mp INDEX |
 * addserver NAME|IP | editserver INDEX | config | state | perf | pause | quit
 */
public final class Agent implements ClientModInitializer {
    private final ArrayDeque<String> queue = new ArrayDeque<>();
    private int wait, ticks;
    private Path dir;

    public void onInitializeClient() {
        dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("agent");
        try { Files.createDirectories(dir); } catch (IOException ignored) {}
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        log("ready");
    }

    private void log(String message) {
        try { Files.writeString(dir.resolve("agent.log"), "[" + ticks + "] " + message + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
        catch (IOException ignored) {}
    }

    private void tick(Minecraft mc) {
        ticks++;
        var file = dir.resolve("cmd.txt");
        if (ticks % 5 == 0 && Files.exists(file)) {
            try { queue.addAll(Files.readAllLines(file)); Files.delete(file); } catch (IOException ignored) {}
        }
        if (wait > 0) { wait--; return; }
        var line = queue.poll();
        if (line == null || line.isBlank()) return;
        try { run(mc, line.trim()); } catch (Throwable t) { log("ERROR " + line + " -> " + t); }
    }

    private static AbstractWidget find(GuiEventListener l, String text) {
        if (l instanceof AbstractWidget w && w.visible && w.getMessage().getString().contains(text)) return w;
        if (l instanceof ContainerEventHandler c) for (var ch : c.children()) { var r = find(ch, text); if (r != null) return r; }
        return null;
    }

    private static void collect(GuiEventListener l, List<String> out) {
        if (l instanceof AbstractWidget w && !w.getMessage().getString().isEmpty())
            out.add(w.getMessage().getString() + (w.visible ? "" : "(hidden)") + "@" + w.getX() + "," + w.getY());
        if (l instanceof ContainerEventHandler c) for (var ch : c.children()) collect(ch, out);
    }

    private void state() throws Exception {
        var sb = new StringBuilder("STATE");
        for (String name : List.of("ScreenshotLoader", "LeaveCapture")) {
            Class<?> c = Class.forName("dev.rics.seamless_loading_screen." + name);
            sb.append(" [").append(name).append(']');
            for (Field f : c.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) || Modifier.isFinal(f.getModifiers())) continue;
                f.setAccessible(true);
                sb.append(' ').append(f.getName()).append('=').append(f.get(null));
            }
        }
        log(sb.toString());
    }

    private void run(Minecraft mc, String line) throws Exception {
        var parts = line.split(" ", 2);
        var arg = parts.length > 1 ? parts[1].trim() : "";
        switch (parts[0]) {
            case "wait" -> wait = Integer.parseInt(arg);
            case "echo" -> log("ECHO " + arg);
            case "cmd" -> mc.player.connection.sendCommand(arg);
            case "screen" -> log("SCREEN " + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName()));
            case "widgets" -> {
                var names = new ArrayList<String>();
                if (mc.gui.screen() != null) collect(mc.gui.screen(), names);
                log("WIDGETS " + names);
            }
            case "click" -> {
                var s = mc.gui.screen();
                if (s == null) { log("CLICK no screen"); break; }
                AbstractWidget w = find(s, arg);
                if (w == null) { log("CLICK not found: " + arg); break; }
                var ev = new MouseButtonEvent(w.getX() + w.getWidth() / 2.0, w.getY() + w.getHeight() / 2.0, new MouseButtonInfo(1, 0));
                boolean ok = s.mouseClicked(ev, false);
                s.mouseReleased(ev);
                log("CLICK " + w.getMessage().getString() + " handled=" + ok);
            }
            case "scroll" -> {
                var s = mc.gui.screen();
                s.mouseScrolled(s.width / 2.0, s.height / 2.0, 0, Double.parseDouble(arg));
                log("SCROLL " + arg);
            }
            case "shot" -> { Screenshot.grab(mc, false); log("SHOT requested"); }
            case "sp" -> { mc.createWorldOpenFlows().openWorld(arg, () -> log("SP cancelled")); log("SP " + arg); }
            case "mp" -> {
                ServerList list = new ServerList(mc);
                list.load();
                ServerData data = list.get(Integer.parseInt(arg));
                ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(data.ip), data, false, null);
                log("MP " + data.name + " " + data.ip);
            }
            case "addserver" -> {
                var v = arg.split("\\|");
                ServerList list = new ServerList(mc);
                list.load();
                list.add(new ServerData(v[0], v[1], ServerData.Type.OTHER), false);
                list.save();
                log("ADDSERVER " + list.size());
            }
            case "editserver" -> {
                int index = Integer.parseInt(arg);
                ServerList list = new ServerList(mc);
                list.load();
                ServerData original = list.get(index);
                ServerData copy = new ServerData(original.name, original.ip, ServerData.Type.OTHER);
                copy.copyFrom(original);
                mc.gui.setScreen(new ManageServerScreen(new TitleScreen(), Component.literal("Edit Server Info"), ok -> {
                    if (ok) { original.copyFrom(copy); list.save(); }
                    log("EDITSERVER done ok=" + ok);
                    mc.gui.setScreen(new TitleScreen());
                }, copy));
                log("EDITSERVER " + original.name);
            }
            case "config" -> {
                var ctor = Class.forName("dev.rics.seamless_loading_screen.SeamlessConfigScreen").getDeclaredConstructor(Screen.class);
                ctor.setAccessible(true);
                mc.gui.setScreen((Screen) ctor.newInstance(mc.gui.screen()));
                log("CONFIG opened");
            }
            case "modmenu" -> {
                Class<?> mm = Class.forName("com.terraformersmc.modmenu.ModMenu");
                boolean has = (boolean) mm.getMethod("hasConfigScreen", String.class).invoke(null, arg);
                Screen screen = (Screen) mm.getMethod("getConfigScreen", String.class, Screen.class).invoke(null, arg, mc.gui.screen());
                log("MODMENU has=" + has + " screen=" + (screen == null ? "null" : screen.getClass().getName()));
                if (screen != null) mc.gui.setScreen(screen);
            }
            case "keys" -> {
                for (var k : mc.options.keyMappings) if (k.getName().contains("seamless"))
                    log("KEY " + k.getName() + " = " + k.saveString()
                            + " unbound=" + k.isUnbound()
                            + " category=" + k.getCategory().id()
                            + " default=" + k.getDefaultKey());
            }
            case "pressconfig" -> {
                KeyMapping k = KeyMapping.get("key.rics_seamless_loading_screen.config");
                if (k == null) { log("PRESSCONFIG missing"); break; }
                KeyMapping.click(k.getDefaultKey());
                int n = 0;
                while (k.consumeClick()) n++;
                log("PRESSCONFIG " + k.saveString() + " unbound=" + k.isUnbound() + " clicks=" + n);
                if (n > 0) {
                    Object fn = Class.forName("dev.rics.common_lib.client.ConfigKeybinds")
                            .getMethod("screenFactory", String.class)
                            .invoke(null, "rics_seamless_loading_screen");
                    if (fn != null) {
                        @SuppressWarnings("unchecked")
                        java.util.function.Function<Screen, Screen> factory = (java.util.function.Function<Screen, Screen>) fn;
                        Screen opened = factory.apply(mc.gui.screen());
                        mc.gui.setScreen(opened);
                        log("PRESSCONFIG opened " + opened.getClass().getName());
                    }
                }
            }
            case "state" -> state();
            case "perf" -> {
                var server = mc.getSingleplayerServer();
                String mspt = server == null ? "n/a" : String.format(Locale.ROOT, "%.3f", server.getAverageTickTimeNanos() / 1e6);
                String p99 = "n/a";
                if (server != null) {
                    long[] t = server.getTickTimesNanos().clone();
                    Arrays.sort(t);
                    p99 = String.format(Locale.ROOT, "%.3f", t[(int) Math.floor(t.length * 0.99)] / 1e6);
                }
                log("PERF fps=" + mc.getFps() + " mspt=" + mspt + " p99=" + p99);
            }
            case "pause" -> { mc.pauseGame(false); log("PAUSE screen=" + mc.gui.screen()); }
            case "quit" -> { log("QUIT"); mc.stop(); }
            default -> log("UNKNOWN " + line);
        }
    }
}
