package menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"All", "Combat", "Movement", "Player", "Visual", "Client"};
    private static String tab = "All";
    private static final int W = 480, H = 238, BG = 0xF0262130, PANEL = 0xFF1A171F,
        SELECTED = 0xFF393041, ACCENT = 0xFFC7A6EA, TEXT = 0xFFEDE6F5, MUTED = 0xFF8E8499;

    public MenuScreen() { super(Component.literal("FLUID CLIENT")); }

    private final long opened = System.nanoTime();
    private long last = System.nanoTime();

    @Override public boolean keyPressed(KeyEvent e) {
        if (e.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) { Main.wasDown = true; onClose(); return true; }
        return super.keyPressed(e);
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            int from = (a >>> s) & 255, to = (b >>> s) & 255;
            out |= (int) (from + (to - from) * t) << s;
        }
        return out;
    }

    @Override public boolean isPauseScreen() { return false; }

    // Rectangle with 3px rounded corners
    private void box(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x + 3, y, x + w - 3, y + 1, c);
        g.fill(x + 1, y + 1, x + w - 1, y + 3, c);
        g.fill(x, y + 3, x + w, y + h - 3, c);
        g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, c);
        g.fill(x + 3, y + h - 1, x + w - 3, y + h, c);
    }

    private void text(GuiGraphics g, String s, int x, int y, int c) { g.drawString(font, s, x, y, c, false); }

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        long now = System.nanoTime();
        float step = 1 - (float) Math.exp(-(now - last) / 6e7);
        last = now;
        float open = Math.min(1, (now - opened) / 2e8f);
        int x = (width - W) / 2, y = (height - H) / 2 + (int) (14 * Math.pow(1 - open, 3));
        box(g, x, y, W, H, BG);
        box(g, x + 6, y + 6, 92, H - 12, PANEL);
        g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("singleclient", "textures/icon.png"),
            x + 11, y + 11, 0, 0, 16, 16, 16, 16);
        text(g, "FLUID", x + 30, y + 16, TEXT);
        text(g, "Categories", x + 16, y + 36, ACCENT);
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 48 + i * 20;
            if (TABS[i].equals(tab)) box(g, x + 10, ty, 84, 17, SELECTED);
            text(g, TABS[i], x + 18, ty + 5, TEXT);
        }
        box(g, x + 104, y + 6, W - 110, 24, PANEL);
        text(g, tab, x + 114, y + 14, TEXT);
        int i = 0;
        for (Main.Module m : Main.MODULES) {
            if (!tab.equals("All") && !tab.equals(m.category)) continue;
            int cx = x + 104 + (i % 3) * 124, cy = y + 36 + (i / 3) * 28;
            m.anim += ((m.on ? 1 : 0) - m.anim) * step;
            box(g, cx, cy, 121, 25, inside(mx, my, cx, cy, 121, 25) ? SELECTED : PANEL);
            text(g, m.name, cx + 6, cy + 9, m.on ? TEXT : MUTED);
            box(g, cx + 95, cy + 7, 22, 10, mix(BG, ACCENT, m.anim));
            box(g, cx + 96 + Math.round(12 * m.anim), cy + 8, 8, 8, mix(MUTED, PANEL, m.anim));
            i++;
        }
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        int x = (width - W) / 2, y = (height - H) / 2;
        for (int i = 0; i < TABS.length; i++)
            if (inside(e.x(), e.y(), x + 10, y + 48 + i * 20, 84, 17)) { tab = TABS[i]; return true; }
        int i = 0;
        for (Main.Module m : Main.MODULES) {
            if (!tab.equals("All") && !tab.equals(m.category)) continue;
            if (inside(e.x(), e.y(), x + 104 + (i % 3) * 124, y + 36 + (i / 3) * 28, 121, 25)) { m.on = !m.on; return true; }
            i++;
        }
        return super.mouseClicked(e, doubled);
    }
}
