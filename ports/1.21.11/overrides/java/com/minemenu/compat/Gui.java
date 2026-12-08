package com.minemenu.compat;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/**
 * Text drawing for Minecraft 1.21.6+: colours are ARGB and alpha 0 means invisible (1.21.1 drew 0xRRGGBB opaque).
 * The mod's own text calls go through here (rewrite.txt) and get full alpha when they have none.
 */
public final class Gui {
    private Gui() {
    }

    public static int argb(int color) {
        return (color & 0xFF000000) == 0 ? color | 0xFF000000 : color;
    }

    public static int drawTextWithShadow(DrawContext context, TextRenderer renderer, String text, int x, int y, int color) {
        context.drawTextWithShadow(renderer, text, x, y, argb(color));
        return x + renderer.getWidth(text) + 1;
    }

    public static int drawTextWithShadow(DrawContext context, TextRenderer renderer, Text text, int x, int y, int color) {
        context.drawTextWithShadow(renderer, text, x, y, argb(color));
        return x + renderer.getWidth(text) + 1;
    }

    public static int drawTextWithShadow(DrawContext context, TextRenderer renderer, OrderedText text, int x, int y, int color) {
        context.drawTextWithShadow(renderer, text, x, y, argb(color));
        return x + renderer.getWidth(text) + 1;
    }

    public static void drawCenteredTextWithShadow(DrawContext context, TextRenderer renderer, String text, int x, int y, int color) {
        context.drawCenteredTextWithShadow(renderer, text, x, y, argb(color));
    }

    public static void drawCenteredTextWithShadow(DrawContext context, TextRenderer renderer, Text text, int x, int y, int color) {
        context.drawCenteredTextWithShadow(renderer, text, x, y, argb(color));
    }

    public static void drawCenteredTextWithShadow(DrawContext context, TextRenderer renderer, OrderedText text, int x, int y, int color) {
        context.drawCenteredTextWithShadow(renderer, text, x, y, argb(color));
    }

    public static int drawText(DrawContext context, TextRenderer renderer, String text, int x, int y, int color, boolean shadow) {
        context.drawText(renderer, text, x, y, argb(color), shadow);
        return x + renderer.getWidth(text);
    }

    public static int drawText(DrawContext context, TextRenderer renderer, Text text, int x, int y, int color, boolean shadow) {
        context.drawText(renderer, text, x, y, argb(color), shadow);
        return x + renderer.getWidth(text);
    }

    public static int drawText(DrawContext context, TextRenderer renderer, OrderedText text, int x, int y, int color, boolean shadow) {
        context.drawText(renderer, text, x, y, argb(color), shadow);
        return x + renderer.getWidth(text);
    }
}
