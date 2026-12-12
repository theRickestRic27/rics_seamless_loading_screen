package dev.rics.seamless_loading_screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

/**
 * Raid-style boss bar (white sprites tinted with a dye color, notched_10 overlay).
 * Mutable API matches the Common Lib ProgressBar plan ({@code setProgress}/{@code setColor}/{@code setInfo}/{@code draw});
 * migrate to {@code dev.rics.common_lib} when that ships. Info text is drawn above the bar slot even when the bar is off.
 */
public final class LoadingProgressBar {
    private static final int BAR_WIDTH = 182;
    private static final int BAR_HEIGHT = 5;
    /** Same inset as the top boss-bar row ({@code BossHealthOverlay} starts at y = 12). */
    private static final int BAR_MARGIN = 12;
    private static final int INFO_GAP = 4;
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("boss_bar/white_background");
    private static final Identifier PROGRESS = Identifier.withDefaultNamespace("boss_bar/white_progress");
    private static final Identifier NOTCH_BACKGROUND = Identifier.withDefaultNamespace("boss_bar/notched_10_background");
    private static final Identifier NOTCH_PROGRESS = Identifier.withDefaultNamespace("boss_bar/notched_10_progress");

    private float progress;
    private int tint = ARGB.opaque(DyeColor.RED.getTextureDiffuseColor() & 0xFFFFFF);
    private Component info;
    private boolean drawBar = true;

    public LoadingProgressBar setProgress(float progress) {
        this.progress = progress;
        return this;
    }

    public LoadingProgressBar setColor(DyeColor color) {
        this.tint = ARGB.opaque(color.getTextureDiffuseColor() & 0xFFFFFF);
        return this;
    }

    public LoadingProgressBar setColor(int rgb) {
        this.tint = ARGB.opaque(rgb & 0xFFFFFF);
        return this;
    }

    public LoadingProgressBar setInfo(String text) {
        this.info = text == null || text.isEmpty() ? null : Component.literal(text);
        return this;
    }

    public LoadingProgressBar setInfo(Component text) {
        this.info = text;
        return this;
    }

    /** When false, only the info line is drawn (still at the bar slot). */
    public LoadingProgressBar setDrawBar(boolean drawBar) {
        this.drawBar = drawBar;
        return this;
    }

    public void draw(GuiGraphicsExtractor graphics, int screenWidth, int screenHeight) {
        int x = screenWidth / 2 - 91;
        int y = screenHeight - BAR_MARGIN - BAR_HEIGHT;
        if (info != null) {
            int infoY = y - INFO_GAP - Minecraft.getInstance().font.lineHeight;
            graphics.centeredText(Minecraft.getInstance().font, info, screenWidth / 2, infoY, 0xffffffff);
        }
        if (!drawBar) return;
        int filled = Mth.lerpDiscrete(Math.clamp(progress, 0f, 1f), 0, BAR_WIDTH);
        blit(graphics, BACKGROUND, x, y, BAR_WIDTH, tint);
        if (filled > 0) blitFilled(graphics, PROGRESS, x, y, filled, tint);
        blit(graphics, NOTCH_BACKGROUND, x, y, BAR_WIDTH, 0xffffffff);
        if (filled > 0) blitFilled(graphics, NOTCH_PROGRESS, x, y, filled, 0xffffffff);
    }

    /** Level-loading helper: bar only, no info. */
    public static void draw(GuiGraphicsExtractor graphics, int screenWidth, int screenHeight, float progress, DyeColor color) {
        new LoadingProgressBar().setProgress(progress).setColor(color).setDrawBar(true).draw(graphics, screenWidth, screenHeight);
    }

    private static void blit(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int color) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, BAR_WIDTH, BAR_HEIGHT, 0, 0, x, y, width, BAR_HEIGHT, color);
    }

    private static void blitFilled(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int filled, int color) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, BAR_WIDTH, BAR_HEIGHT, 0, 0, x, y, filled, BAR_HEIGHT, color);
    }
}
