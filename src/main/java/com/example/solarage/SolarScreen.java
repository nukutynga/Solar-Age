package com.example.solarage;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class SolarScreen extends AbstractContainerScreen<SolarMenu> {
    private static final int TEXT = 0xFF404040;

    public SolarScreen(SolarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        int x = leftPos, y = topPos;
        // window and slots, drawn with plain rectangles
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF373737);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);
        for (Slot slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF373737);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 17, y + slot.y + 17, 0xFFFFFFFF);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF8B8B8B);
        }

        int a = menu.value(0), b = menu.value(1), c = menu.value(2), d = menu.value(3);
        switch (menu.kind) {
            case CRUSHER, FURNACE -> {
                bar(g, x + 68, y + 39, 40, 8, a, b, 0xFF3FA34D);
                text(g, c > 0 ? "Солнечная энергия: " + c + " SE/т" : "Нет энергии: проверьте провод и панели", 8, 20);
                text(g, menu.kind == SolarMenu.Kind.CRUSHER ? "Сырая руда → пыль (35% на вторую)"
                        : "Руда, пыль, песок, булыжник", 8, 59);
            }
            case CONVERTER -> {
                text(g, "Выход: " + b + " RF/т", 8, 22);
                text(g, "Солнечная энергия: " + c + " SE/т, панелей: " + d, 8, 34);
                text(g, "Нагрев: " + a * 100 / 600 + "%" + (a > 420 ? "  ОПАСНО!" : ""), 8, 50);
                bar(g, x + 8, y + 60, 160, 8, a, 600, a > 420 ? 0xFFE03030 : 0xFFE09030);
            }
            case ACCUMULATOR -> {
                text(g, "Заряд: " + a + " / " + b + " RF", 8, 30);
                bar(g, x + 8, y + 46, 160, 14, a, b, 0xFFC83040);
            }
        }
    }

    private void text(GuiGraphicsExtractor g, String text, int x, int y) {
        g.text(font, text, leftPos + x, topPos + y, TEXT, false);
    }

    private static void bar(GuiGraphicsExtractor g, int x, int y, int width, int height, int value, int max, int color) {
        g.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF373737);
        g.fill(x, y, x + width, y + height, 0xFF8B8B8B);
        if (max > 0) g.fill(x, y, x + (int) ((long) width * Math.min(value, max) / max), y + height, color);
    }
}
