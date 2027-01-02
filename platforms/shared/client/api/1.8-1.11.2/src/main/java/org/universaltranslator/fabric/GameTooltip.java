package org.universaltranslator.fabric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The text beside the pointer.
 *
 * <p>Up to Minecraft 1.11.2 a screen shows it for nobody else, so this draws the same box.
 */
final class GameTooltip {
    private static final int BACKGROUND = 0xF0100010;
    /** The frame gets darker from top to bottom, in {@link #SHADES} steps. */
    private static final int FRAME_TOP = 0x505000FF;
    private static final int FRAME_BOTTOM = 0x5028007F;
    private static final int SHADES = 7;
    private static final int BESIDE_POINTER = 12;
    private static final int MARGIN = 3;
    private static final int TEXT_HEIGHT = 8;

    private GameTooltip() {
    }

    static void show(Screen screen, String text, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        Component line = Texts.literal(text);
        int width = font.width(text);
        int beside = mouseX + BESIDE_POINTER;
        int left = beside + width + MARGIN <= screen.width ? beside : mouseX - BESIDE_POINTER - width;
        int top = Math.min(mouseY - BESIDE_POINTER, screen.height - TEXT_HEIGHT - 2 * MARGIN);
        GamePainter painter = new GamePainter();
        painter.onTop(() -> {
            box(painter, left - MARGIN, top - MARGIN, left + width + MARGIN, top + TEXT_HEIGHT + MARGIN);
            painter.centeredText(font, line, left + width / 2, top, 0xFFFFFFFF);
        });
    }

    private static void box(GamePainter painter, int left, int top, int right, int bottom) {
        painter.fill(left, top - 1, right, bottom + 1, BACKGROUND);
        painter.fill(left - 1, top, left, bottom, BACKGROUND);
        painter.fill(right, top, right + 1, bottom, BACKGROUND);
        painter.fill(left, top, right, top + 1, FRAME_TOP);
        painter.fill(left, bottom - 1, right, bottom, FRAME_BOTTOM);
        int height = bottom - top - 2;
        for (int shade = 0; shade < SHADES; shade++) {
            int from = top + 1 + height * shade / SHADES;
            int to = top + 1 + height * (shade + 1) / SHADES;
            int color = mixed(shade / (float) SHADES);
            painter.fill(left, from, left + 1, to, color);
            painter.fill(right - 1, from, right, to, color);
        }
    }

    private static int mixed(float down) {
        int color = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int first = FRAME_TOP >>> shift & 0xFF;
            int last = FRAME_BOTTOM >>> shift & 0xFF;
            color |= Math.round(first + (last - first) * down) << shift;
        }
        return color;
    }
}
