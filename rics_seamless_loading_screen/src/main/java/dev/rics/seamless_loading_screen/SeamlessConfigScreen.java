package dev.rics.seamless_loading_screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Client configuration screen opened from Mod Menu or the (unbound) key. 17 rows, so the rows scroll inside the panel. */
final class SeamlessConfigScreen extends Screen {
    private static final int PANEL_WIDTH = 260;
    private static final int ROW = 26;
    private static final int GREY = 0xff9a9da5;

    private record Row(String label, AbstractWidget widget) {}

    private final Screen parent;
    private final List<Row> rows = new ArrayList<>();
    private EditBox timeBox, fadeBox, soundBox, volumeBox, pitchBox, blurBox, tintColorBox, tintStrengthBox, blacklistBox;
    private CycleButton<Boolean> cameraButton, soundButton, blurButton, archiveButton, iconButton, userButton;
    private CycleButton<SeamlessConfig.Resolution> resolutionButton;
    private CycleButton<DisplayMode> serverModeButton;
    private int left;
    private int top;
    private int visibleRows;
    private int scroll;

    SeamlessConfigScreen(Screen parent) {
        super(Component.literal("Ric's Seamless Loading Screen"));
        this.parent = parent;
    }

    private int contentHeight() {
        return 28 + visibleRows * ROW + 50;
    }

    @Override
    protected void init() {
        SeamlessConfig c = SeamlessConfig.get();
        rows.clear();
        visibleRows = Math.clamp((height - 16 - 28 - 50) / ROW, 3, 17);
        left = (width - PANEL_WIDTH) / 2;
        top = Math.max(8, (height - contentHeight()) / 2);

        timeBox = number("Wait before the fade (ticks)", 4, c.time);
        fadeBox = number("Fade duration (ticks)", 4, c.fade);
        cameraButton = toggle("Lock camera while fading", c.disableCamera);
        soundButton = toggle("Play a sound when the fade starts", c.playSoundEffect);
        soundBox = text("Sound id", 128, c.soundEffect);
        volumeBox = number("Sound volume (%)", 4, Math.round(c.soundVolume * 100));
        pitchBox = number("Sound pitch (%)", 4, Math.round(c.soundPitch * 100));
        blurButton = toggle("Blur the screenshot", c.enableScreenshotBlur);
        blurBox = number("Blur strength (1 to 10)", 2, c.screenshotBlurStrength);
        tintColorBox = box("Tint color (#rrggbb)", 70, 7, String.format(Locale.ROOT, "#%06x", c.tintColor));
        tintStrengthBox = number("Tint strength (%)", 3, c.tintStrength);
        resolutionButton = add("Capture resolution", CycleButton.<SeamlessConfig.Resolution>builder(r -> Component.literal(r.label), c.resolution)
                .withValues(SeamlessConfig.Resolution.values()).displayOnlyValue()
                .create(0, 0, 70, 18, Component.literal("Capture resolution")));
        archiveButton = toggle("Keep old screenshots (archive)", c.archiveScreenshots);
        iconButton = toggle("Update the world icon", c.updateWorldIcon);
        userButton = toggle("One folder per account", c.saveScreenshotsByUsername);
        serverModeButton = add("Default for servers", CycleButton.builder(DisplayMode::label, c.defaultServerMode)
                .withValues(DisplayMode.values()).displayOnlyValue()
                .create(0, 0, 100, 18, Component.literal("Default for servers")));
        blacklistBox = text("Blocked servers", 1024, String.join(", ", c.blacklistedAddresses));

        scroll = Math.clamp(scroll, 0, maxScroll());
        layoutRows();

        int buttons = top + 28 + visibleRows * ROW + 26;
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> save()).bounds(left, buttons, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Defaults"), b -> fill(SeamlessConfig.defaults()))
                .bounds(left + 90, buttons, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose()).bounds(left + 180, buttons, 80, 20).build());
    }

    private <T extends AbstractWidget> T add(String label, T widget) {
        rows.add(new Row(label, widget));
        addRenderableWidget(widget);
        return widget;
    }

    private EditBox box(String label, int width, int maxLength, String value) {
        EditBox box = new EditBox(font, 0, 0, width, 18, Component.literal(label));
        box.setMaxLength(maxLength);
        box.setValue(value);
        return add(label, box);
    }

    private EditBox text(String label, int maxLength, String value) {
        return box(label, 130, maxLength, value);
    }

    private EditBox number(String label, int maxLength, int value) {
        EditBox box = box(label, 70, maxLength, Integer.toString(value));
        box.setResponder(text -> {
            String digits = text.replaceAll("\\D", "");
            if (!digits.equals(text)) box.setValue(digits);
        });
        return box;
    }

    private CycleButton<Boolean> toggle(String label, boolean value) {
        return add(label, CycleButton.onOffBuilder(value).displayOnlyValue().create(0, 0, 70, 18, Component.literal(label)));
    }

    private int maxScroll() {
        return Math.max(0, rows.size() - visibleRows);
    }

    private void layoutRows() {
        for (int i = 0; i < rows.size(); i++) {
            AbstractWidget w = rows.get(i).widget();
            int slot = i - scroll;
            boolean shown = slot >= 0 && slot < visibleRows;
            w.visible = shown;
            w.active = shown;
            w.setX(left + PANEL_WIDTH - w.getWidth());
            w.setY(top + 28 + Math.max(0, Math.min(slot, visibleRows - 1)) * ROW);
            if (!shown && getFocused() == w) setFocused(null);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int next = Math.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
        if (next != scroll) {
            scroll = next;
            layoutRows();
        }
        return true;
    }

    private void fill(SeamlessConfig d) {
        timeBox.setValue(Integer.toString(d.time));
        fadeBox.setValue(Integer.toString(d.fade));
        cameraButton.setValue(d.disableCamera);
        soundButton.setValue(d.playSoundEffect);
        soundBox.setValue(d.soundEffect);
        volumeBox.setValue(Integer.toString(Math.round(d.soundVolume * 100)));
        pitchBox.setValue(Integer.toString(Math.round(d.soundPitch * 100)));
        blurButton.setValue(d.enableScreenshotBlur);
        blurBox.setValue(Integer.toString(d.screenshotBlurStrength));
        tintColorBox.setValue(String.format(Locale.ROOT, "#%06x", d.tintColor));
        tintStrengthBox.setValue(Integer.toString(d.tintStrength));
        resolutionButton.setValue(d.resolution);
        archiveButton.setValue(d.archiveScreenshots);
        iconButton.setValue(d.updateWorldIcon);
        userButton.setValue(d.saveScreenshotsByUsername);
        serverModeButton.setValue(d.defaultServerMode);
        blacklistBox.setValue(String.join(", ", d.blacklistedAddresses));
    }

    private static int parse(EditBox box, int fallback) {
        try {
            return Integer.parseInt(box.getValue());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void save() {
        SeamlessConfig old = SeamlessConfig.get();
        SeamlessConfig c = old.copy();
        c.time = Math.clamp(parse(timeBox, old.time), 0, SeamlessConfig.MAX_TICKS);
        c.fade = Math.clamp(parse(fadeBox, old.fade), 0, SeamlessConfig.MAX_TICKS);
        c.disableCamera = cameraButton.getValue();
        c.playSoundEffect = soundButton.getValue();
        c.soundEffect = soundBox.getValue().isBlank() ? old.soundEffect : soundBox.getValue().trim();
        c.soundVolume = Math.clamp(parse(volumeBox, Math.round(old.soundVolume * 100)), 0, 1000) / 100f;
        c.soundPitch = Math.clamp(parse(pitchBox, Math.round(old.soundPitch * 100)), 0, 1000) / 100f;
        c.enableScreenshotBlur = blurButton.getValue();
        c.screenshotBlurStrength = Math.clamp(parse(blurBox, old.screenshotBlurStrength), SeamlessConfig.MIN_BLUR, SeamlessConfig.MAX_BLUR);
        c.tintColor = SeamlessConfig.parseColor(tintColorBox.getValue(), old.tintColor);
        c.tintStrength = Math.clamp(parse(tintStrengthBox, old.tintStrength), 0, 100);
        c.resolution = resolutionButton.getValue();
        c.archiveScreenshots = archiveButton.getValue();
        c.updateWorldIcon = iconButton.getValue();
        c.saveScreenshotsByUsername = userButton.getValue();
        c.defaultServerMode = serverModeButton.getValue();
        c.blacklistedAddresses = new ArrayList<>(Arrays.stream(blacklistBox.getValue().split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList());
        SeamlessConfig.set(c);
        SeamlessConfig.save();
        onClose();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Dark bevelled panel behind the widgets so the text stays readable over any background. */
    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        int x = left - 10;
        int y = top - 8;
        int w = PANEL_WIDTH + 20;
        int h = contentHeight() + 10;
        g.fill(x, y, x + w, y + h, 0xff000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xff3c3c44);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xff1c1c21);
        g.fill(x + w - 3, y + 2, x + w - 2, y + h - 2, 0xff101013);
        g.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, 0xff101013);

        int max = maxScroll();
        if (max > 0) {
            int trackTop = top + 28;
            int trackHeight = visibleRows * ROW - 8;
            int thumb = Math.max(10, trackHeight * visibleRows / rows.size());
            int thumbTop = trackTop + (trackHeight - thumb) * scroll / max;
            int sx = left + PANEL_WIDTH + 4;
            g.fill(sx, trackTop, sx + 3, trackTop + trackHeight, 0xff101013);
            g.fill(sx, thumbTop, sx + 3, thumbTop + thumb, 0xff3c3c44);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, "Ric's Seamless Loading Screen configuration", left, top, 0xffffdf77, false);
        g.text(font, "20 ticks = 1 second. Scroll for more.", left, top + 12, GREY, false);
        for (int i = 0; i < visibleRows && scroll + i < rows.size(); i++) {
            Row row = rows.get(scroll + i);
            g.text(font, row.label(), left, top + 33 + i * ROW, 0xffffffff, false);
        }
        int notes = top + 28 + visibleRows * ROW + 2;
        g.text(font, "In config/rics_seamless_loading_screen.json", left, notes, GREY, false);
        g.text(font, "Servers: comma list. Per server: Edit Server.", left, notes + 11, GREY, false);
    }
}
