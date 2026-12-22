package com.example.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class ConfigScreen extends Screen {
    private static final int W = 340;
    private static final int H = 200;
    private static final int SIDE = 90;
    private static final int ROW = 22;

    private String selected = "";

    public ConfigScreen() {
        super(Component.literal("Not Enough Mods"));
        List<String> cats = ModuleManager.categories();
        if (!cats.isEmpty()) {
            selected = cats.get(0);
        }
    }

    private List<Module> modulesInSelected() {
        List<Module> list = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            if (m.getCategory().equals(selected)) {
                list.add(m);
            }
        }
        return list;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);

        int left = (width - W) / 2;
        int top = (height - H) / 2;

        g.fill(left, top, left + W, top + H, 0xEE101018);
        g.fill(left, top, left + SIDE, top + H, 0xEE181824);
        g.text(font, Component.literal("Not Enough Mods"), left + 8, top + 6, 0xFFFFFFFF);

        int cy = top + 24;
        for (String cat : ModuleManager.categories()) {
            boolean hover = mouseX >= left && mouseX < left + SIDE && mouseY >= cy && mouseY < cy + 18;
            if (cat.equals(selected)) {
                g.fill(left, cy, left + SIDE, cy + 18, 0xFF2A4A7A);
            } else if (hover) {
                g.fill(left, cy, left + SIDE, cy + 18, 0xFF28283A);
            }
            g.text(font, Component.literal(cat), left + 8, cy + 5, 0xFFFFFFFF);
            cy += 18;
        }

        String hoverDescription = null;
        int ry = top + 28;
        int rowLeft = left + SIDE + 8;
        int rowRight = left + W - 8;
        for (Module m : modulesInSelected()) {
            boolean hover = mouseX >= rowLeft && mouseX < rowRight && mouseY >= ry && mouseY < ry + ROW - 2;
            g.fill(rowLeft, ry, rowRight, ry + ROW - 2, hover ? 0xFF2A2A3E : 0xFF1E1E2C);
            g.text(font, Component.literal(m.getName()), rowLeft + 6, ry + 6, 0xFFFFFFFF);

            int bx = rowRight - 40;
            g.fill(bx, ry + 3, bx + 34, ry + ROW - 5, m.isEnabled() ? 0xFF2E9E3E : 0xFF9E2E2E);
            g.text(font, Component.literal(m.isEnabled() ? "ON" : "OFF"),
                    bx + (m.isEnabled() ? 11 : 9), ry + 6, 0xFFFFFFFF);

            if (hover) {
                hoverDescription = m.getDescription();
            }
            ry += ROW;
        }

        if (hoverDescription != null) {
            g.text(font, Component.literal(hoverDescription), left + SIDE + 8, top + H - 14, 0xFFAAAAAA);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();
            int left = (width - W) / 2;
            int top = (height - H) / 2;

            int cy = top + 24;
            for (String cat : ModuleManager.categories()) {
                if (mx >= left && mx < left + SIDE && my >= cy && my < cy + 18) {
                    selected = cat;
                    return true;
                }
                cy += 18;
            }

            int ry = top + 28;
            int rowLeft = left + SIDE + 8;
            int rowRight = left + W - 8;
            for (Module m : modulesInSelected()) {
                if (mx >= rowLeft && mx < rowRight && my >= ry && my < ry + ROW - 2) {
                    m.toggle();
                    return true;
                }
                ry += ROW;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}