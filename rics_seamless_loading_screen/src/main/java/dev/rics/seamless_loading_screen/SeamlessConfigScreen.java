package dev.rics.seamless_loading_screen;

import dev.rics.common_lib.ui.ConfigPanelLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.DyeColor;

import java.util.ArrayList;
import java.util.List;

/**
 * Client configuration screen opened from Mod Menu or Keypad 4.
 * Progress bar color follows the notebook Tags Config pattern: one button that expands to the 16 dyes
 * ({@code gui-design-guidance.mdc} R2). Layout uses {@link ConfigPanelLayout} from Ric's Common Lib.
 */
final class SeamlessConfigScreen extends Screen {
    private static final int ROW = 26;
    private static final int GREY = 0xff9a9da5;
    private static final int SWATCH_ROWS = 2;
    private static final int SWATCH_COLS = 8;
    private static final int SWATCH_ROW_H = 17;
    private static final String K = "rics_seamless_loading_screen.config.";
    private static final List<String> ROW_KEYS = List.of(
            K + "wait",
            K + "fade",
            K + "lock_camera",
            K + "show_bar",
            K + "bar_color",
            K + "archive",
            K + "world_icon",
            K + "per_account",
            K + "default_servers");

    private record Row(String label, AbstractWidget widget) {}

    private final Screen parent;
    private final List<Row> rows = new ArrayList<>();
    private EditBox timeBox, fadeBox;
    private CycleButton<Boolean> cameraButton, loadingBarButton, archiveButton, iconButton, userButton;
    private CycleButton<DisplayMode> serverModeButton;
    private Button colorButton;
    private DyeColor loadingBarColor = DyeColor.RED;
    private boolean colorOpen;
    private ConfigPanelLayout.Metrics metrics;
    private int left;
    private int top;
    private int contentW;
    private int visibleRows;
    private int scroll;
    private List<FormattedCharSequence> noteLines = List.of();
    private int noteY;
    private int buttonsY;

    SeamlessConfigScreen(Screen parent) {
        super(Component.translatable(K + "title"));
        this.parent = parent;
    }

    private static String tr(String key) {
        return Component.translatable(key).getString();
    }

    private String colorLabel() {
        String name = tr("color.minecraft." + loadingBarColor.getName());
        return name + (colorOpen ? " \u25b4" : " \u25be");
    }

    private int swatchCell() {
        return contentW / SWATCH_COLS;
    }

    private int swatchHeight() {
        return SWATCH_ROWS * SWATCH_ROW_H;
    }

    /** Prefer opening upward so the grid sits over the panel, not over Save / Defaults / Cancel. */
    private int swatchTop() {
        int above = colorButton.getY() - 2 - swatchHeight();
        if (above >= top + 28) return above;
        return colorButton.getY() + colorButton.getHeight() + 2;
    }

    @Override
    protected void init() {
        SeamlessConfig c = SeamlessConfig.get();
        loadingBarColor = c.loadingBarColor;
        colorOpen = false;
        rows.clear();

        List<String> rowLabels = ROW_KEYS.stream().map(SeamlessConfigScreen::tr).toList();
        String save = tr(K + "save");
        String defaults = tr(K + "defaults");
        String cancel = tr(K + "cancel");
        int saveW = ConfigPanelLayout.buttonWidth(font, save);
        int defW = ConfigPanelLayout.buttonWidth(font, defaults);
        int cancelW = ConfigPanelLayout.buttonWidth(font, cancel);
        int rowW = ConfigPanelLayout.rowWidth(saveW, defW, cancelW);
        int preferredW = ConfigPanelLayout.fitContentWidth(
                font, rowLabels, ConfigPanelLayout.INPUT_WIDTH, 8, ConfigPanelLayout.DEFAULT_CONTENT_WIDTH, rowW);

        String note1 = tr(K + "note_file");
        String note2 = tr(K + "note_server");
        String hint = tr(K + "hint");

        // Target ~80 % of the screen height; notes and Save row sit at the bottom of the panel.
        int preferredH = Math.max(200, (int) Math.floor(height * 0.80) - 2 * ConfigPanelLayout.PANEL_PAD_Y);
        metrics = ConfigPanelLayout.layout(width, height, preferredW, preferredH);
        left = metrics.left();
        top = metrics.top();
        contentW = metrics.contentW();
        noteLines = new ArrayList<>();
        noteLines.addAll(ConfigPanelLayout.wrap(font, hint, contentW));
        noteLines.addAll(ConfigPanelLayout.wrap(font, note1, contentW));
        noteLines.addAll(ConfigPanelLayout.wrap(font, note2, contentW));
        // 10 px clear between the bottom buttons and the panel background edge (was 2 px).
        buttonsY = top + metrics.contentH() - ConfigPanelLayout.BUTTON_HEIGHT - 8;
        noteY = buttonsY - ConfigPanelLayout.noteHeight(noteLines.size()) - 6;
        int listBottom = noteY - 4;
        visibleRows = Math.clamp((listBottom - (top + 28)) / ROW, 3, Math.max(3, ROW_KEYS.size()));

        timeBox = number(rowLabels.get(0), 4, c.time);
        fadeBox = number(rowLabels.get(1), 4, c.fade);
        cameraButton = toggle(rowLabels.get(2), c.disableCamera);
        loadingBarButton = toggle(rowLabels.get(3), c.showLoadingBar);
        colorButton = add(rowLabels.get(4), Button.builder(Component.literal(colorLabel()), b -> {
            colorOpen = !colorOpen;
            colorButton.setMessage(Component.literal(colorLabel()));
        }).bounds(0, 0, Math.max(100, ConfigPanelLayout.INPUT_WIDTH + 30), 18).build());
        archiveButton = toggle(rowLabels.get(5), c.archiveScreenshots);
        iconButton = toggle(rowLabels.get(6), c.updateWorldIcon);
        userButton = toggle(rowLabels.get(7), c.saveScreenshotsByUsername);
        serverModeButton = add(rowLabels.get(8), CycleButton.builder(DisplayMode::label, c.defaultServerMode)
                .withValues(DisplayMode.values()).displayOnlyValue()
                .create(0, 0, Math.max(100, ConfigPanelLayout.INPUT_WIDTH + 30), 18, Component.literal(rowLabels.get(8))));

        scroll = Math.clamp(scroll, 0, maxScroll());
        layoutRows();
        int x = left;
        addRenderableWidget(Button.builder(Component.literal(save), b -> save())
                .bounds(x, buttonsY, saveW, ConfigPanelLayout.BUTTON_HEIGHT).build());
        x += saveW + 10;
        addRenderableWidget(Button.builder(Component.literal(defaults), b -> fill(SeamlessConfig.defaults()))
                .bounds(x, buttonsY, defW, ConfigPanelLayout.BUTTON_HEIGHT).build());
        x += defW + 10;
        addRenderableWidget(Button.builder(Component.literal(cancel), b -> onClose())
                .bounds(x, buttonsY, cancelW, ConfigPanelLayout.BUTTON_HEIGHT).build());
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

    private EditBox number(String label, int maxLength, int value) {
        EditBox box = box(label, ConfigPanelLayout.INPUT_WIDTH, maxLength, Integer.toString(value));
        box.setResponder(text -> {
            String digits = text.replaceAll("\\D", "");
            if (!digits.equals(text)) box.setValue(digits);
        });
        return box;
    }

    private CycleButton<Boolean> toggle(String label, boolean value) {
        return add(label, CycleButton.onOffBuilder(value).displayOnlyValue()
                .create(0, 0, ConfigPanelLayout.INPUT_WIDTH, 18, Component.literal(label)));
    }

    private int maxScroll() {
        return Math.max(0, rows.size() - visibleRows);
    }

    private void layoutRows() {
        int inputRight = left + contentW;
        for (int i = 0; i < rows.size(); i++) {
            AbstractWidget w = rows.get(i).widget();
            int slot = i - scroll;
            boolean shown = slot >= 0 && slot < visibleRows;
            w.visible = shown;
            w.active = shown;
            w.setX(inputRight - w.getWidth());
            w.setY(top + 28 + Math.max(0, Math.min(slot, visibleRows - 1)) * ROW);
            if (!shown && getFocused() == w) setFocused(null);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (colorOpen) {
            colorOpen = false;
            colorButton.setMessage(Component.literal(colorLabel()));
        }
        int next = Math.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
        if (next != scroll) {
            scroll = next;
            layoutRows();
        }
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (colorOpen && event.button() == 1 && colorButton.visible) {
            int cell = swatchCell();
            int st = swatchTop();
            double x = event.x();
            double y = event.y();
            if (x >= left && x < left + SWATCH_COLS * cell && y >= st && y < st + SWATCH_ROWS * SWATCH_ROW_H) {
                int col = (int) (x - left) / cell;
                int row = (int) (y - st) / SWATCH_ROW_H;
                int index = row * SWATCH_COLS + col;
                if (index >= 0 && index < DyeColor.VALUES.size()) {
                    loadingBarColor = DyeColor.VALUES.get(index);
                    colorOpen = false;
                    colorButton.setMessage(Component.literal(colorLabel()));
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void fill(SeamlessConfig d) {
        timeBox.setValue(Integer.toString(d.time));
        fadeBox.setValue(Integer.toString(d.fade));
        cameraButton.setValue(d.disableCamera);
        loadingBarButton.setValue(d.showLoadingBar);
        loadingBarColor = d.loadingBarColor;
        colorOpen = false;
        colorButton.setMessage(Component.literal(colorLabel()));
        archiveButton.setValue(d.archiveScreenshots);
        iconButton.setValue(d.updateWorldIcon);
        userButton.setValue(d.saveScreenshotsByUsername);
        serverModeButton.setValue(d.defaultServerMode);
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
        c.showLoadingBar = loadingBarButton.getValue();
        c.loadingBarColor = loadingBarColor;
        c.archiveScreenshots = archiveButton.getValue();
        c.updateWorldIcon = iconButton.getValue();
        c.saveScreenshotsByUsername = userButton.getValue();
        c.defaultServerMode = serverModeButton.getValue();
        c.blacklistedAddresses = new ArrayList<>(old.blacklistedAddresses);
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

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        ConfigPanelLayout.drawBevelledPanel(g, metrics);

        int max = maxScroll();
        if (max > 0) {
            int trackTop = top + 28;
            int trackHeight = visibleRows * ROW - 8;
            int thumb = Math.max(10, trackHeight * visibleRows / rows.size());
            int thumbTop = trackTop + (trackHeight - thumb) * scroll / max;
            int sx = left + contentW + 4;
            g.fill(sx, trackTop, sx + 3, trackTop + trackHeight, 0xff101013);
            g.fill(sx, thumbTop, sx + 3, thumbTop + thumb, 0xff3c3c44);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, tr(K + "heading"), left, top, 0xffffdf77, false);
        for (int i = 0; i < visibleRows && scroll + i < rows.size(); i++) {
            Row row = rows.get(scroll + i);
            g.text(font, row.label(), left, top + 33 + i * ROW, 0xffffffff, false);
        }
        int y = noteY;
        for (FormattedCharSequence line : noteLines) {
            g.text(font, line, left, y, GREY, false);
            y += ConfigPanelLayout.NOTE_LINE;
        }

        if (colorButton.visible) {
            int sx = colorButton.getX() + 4;
            int sy = colorButton.getY() + 4;
            g.fill(sx, sy, sx + 10, sy + 10, 0xff000000);
            g.fill(sx + 1, sy + 1, sx + 9, sy + 9, 0xff000000 | (loadingBarColor.getTextureDiffuseColor() & 0xffffff));
        }
        if (colorOpen && colorButton.visible) {
            int cell = swatchCell();
            int st = swatchTop();
            for (int i = 0; i < 16; i++) {
                int sx = left + i % SWATCH_COLS * cell;
                int sy = st + i / SWATCH_COLS * SWATCH_ROW_H;
                DyeColor dye = DyeColor.VALUES.get(i);
                g.fill(sx - 1, sy - 1, sx + cell - 1, sy + 16, 0xff3c3c44);
                g.fill(sx, sy, sx + cell - 2, sy + 15, 0xff000000 | (dye.getTextureDiffuseColor() & 0xffffff));
                if (dye == loadingBarColor) g.outline(sx - 1, sy - 1, cell, 17, 0xffffffff);
            }
        }
    }
}
