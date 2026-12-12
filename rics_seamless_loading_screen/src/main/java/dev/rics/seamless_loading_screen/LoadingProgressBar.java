package dev.rics.seamless_loading_screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

/**
 * Raid-style boss bar (white sprites tinted with a dye color, notched_10 overlay like a charging raid).
 * Drawn only while the seamless screenshot replaces the loading background, near the bottom of the screen
 * with the same 12 px margin that the vanilla boss overlay uses at the top.
 */
public final class LoadingProgressBar {
    private static final int BAR_WIDTH = 182;
    private static final int BAR_HEIGHT = 5;
    /** Same inset as the top boss-bar row (`BossHealthOverlay` starts at y = 12). */
    private static final int BAR_MARGIN = 12;
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("boss_bar/white_background");
    private static final Identifier PROGRESS = Identifier.withDefaultNamespace("boss_bar/white_progress");
    private static final Identifier NOTCH_BACKGROUND = Identifier.withDefaultNamespace("boss_bar/notched_10_background");
    private static final Identifier NOTCH_PROGRESS = Identifier.withDefaultNamespace("boss_bar/notched_10_progress");

    private LoadingProgressBar() {}

    public static void draw(GuiGraphicsExtractor graphics, int screenWidth, int screenHeight, float progress, DyeColor color) {
        int x = screenWidth / 2 - 91;
        int y = screenHeight - BAR_MARGIN - BAR_HEIGHT;
        int tint = ARGB.opaque(color.getTextureDiffuseColor() & 0xFFFFFF);
        int filled = Mth.lerpDiscrete(Math.clamp(progress, 0f, 1f), 0, BAR_WIDTH);
        blit(graphics, BACKGROUND, x, y, BAR_WIDTH, tint);
        if (filled > 0) blitFilled(graphics, PROGRESS, x, y, filled, tint);
        blit(graphics, NOTCH_BACKGROUND, x, y, BAR_WIDTH, 0xffffffff);
        if (filled > 0) blitFilled(graphics, NOTCH_PROGRESS, x, y, filled, 0xffffffff);
    }

    private static void blit(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int color) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, BAR_WIDTH, BAR_HEIGHT, 0, 0, x, y, width, BAR_HEIGHT, color);
    }

    private static void blitFilled(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int filled, int color) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, BAR_WIDTH, BAR_HEIGHT, 0, 0, x, y, filled, BAR_HEIGHT, color);
    }
}
