package dev.okmplus.shapeswitch.client;

import java.util.List;

import dev.okmplus.shapeswitch.OkmShapeSwitch;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** 屏幕中央的形状轮盘：圆形底盘、环绕的形状名、当前形状尺寸。 */
public final class ShapeWheelOverlay {

    private static final int MAX_RING_ITEMS = 24;
    private static final int MAX_LABELS = 8;
    private static final int DISC_RADIUS = 86;
    private static final int RING_RADIUS = 62;
    private static final int LABEL_RADIUS = 100;

    private ShapeWheelOverlay() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        if (!ShapeSwitcher.wheelVisible(now)) {
            return;
        }

        List<ShapeCatalog.Entry> entries = ShapeCatalog.entries();
        if (entries.isEmpty()) {
            return;
        }

        float alpha = fadeAlpha(now);
        if (alpha <= 0.02F) {
            return;
        }

        int index = Math.max(0, ShapeCatalog.indexOfSelected(entries));
        int centerX = graphics.guiWidth() / 2;
        int centerY = graphics.guiHeight() / 2 + ShapeSwitchConfig.wheelOffsetY();

        drawDisc(graphics, centerX, centerY, alpha);
        drawRing(graphics, mc, entries, index, centerX, centerY, alpha);
        drawCenter(graphics, mc, entries, index, centerX, centerY, alpha);
    }

    private static float fadeAlpha(long now) {
        long hold = ShapeSwitchConfig.wheelHoldMillis();
        long last = ShapeSwitcher.lastSwitchMillis();
        if (last == Long.MIN_VALUE) {
            return 0.0F;
        }
        long elapsed = now - last;
        if (elapsed < 0L || elapsed >= hold) {
            return 0.0F;
        }
        long solid = Math.max(1L, hold * 3L / 5L);
        if (elapsed <= solid) {
            return 1.0F;
        }
        float t = (float) (elapsed - solid) / (float) Math.max(1L, hold - solid);
        return 1.0F - t;
    }

    private static void drawDisc(GuiGraphics graphics, int centerX, int centerY, float alpha) {
        fillCircle(graphics, centerX, centerY, DISC_RADIUS, argb(alpha * 0.72F, 0x081016));
        fillCircle(graphics, centerX, centerY - 2, DISC_RADIUS - 7, argb(alpha * 0.40F, 0x18303C));
        strokeCircle(graphics, centerX, centerY, DISC_RADIUS, 2, argb(alpha * 0.85F, 0x3E7FA8));
        strokeCircle(graphics, centerX, centerY, DISC_RADIUS - 6, 1, argb(alpha * 0.35F, 0x3E7FA8));
    }

    private static void drawRing(GuiGraphics graphics, Minecraft mc, List<ShapeCatalog.Entry> entries, int selected,
            int centerX, int centerY, float alpha) {
        int total = entries.size();
        int count = Math.min(total, MAX_RING_ITEMS);
        if (count <= 0) {
            return;
        }
        int start = selected >= count ? selected - count + 1 : 0;
        int ringSelected = selected - start;

        drawChips(graphics, count, ringSelected, centerX, centerY, alpha);
        if (count <= MAX_LABELS) {
            drawLabels(graphics, mc, entries, start, count, ringSelected, centerX, centerY, alpha);
        }
    }

    private static void drawChips(GuiGraphics graphics, int count, int ringSelected, int centerX, int centerY,
            float alpha) {
        double step = 360.0D / count;
        int chipColor = argb(alpha * 0.75F, 0x6E8CA3);
        int chipEdge = argb(alpha * 0.55F, 0x081016);
        int glowColor = argb(alpha * 0.22F, 0xFFE066);
        int selectedColor = argb(alpha, 0xFFE066);
        int selectedEdge = argb(alpha * 0.9F, 0x3A2A10);

        for (int i = 0; i < count; i++) {
            double angle = Math.toRadians(-90.0D + step * i);
            int x = centerX + (int) Math.round(Math.cos(angle) * RING_RADIUS);
            int y = centerY + (int) Math.round(Math.sin(angle) * RING_RADIUS);
            if (i == ringSelected) {
                fillCircle(graphics, x, y, 14, glowColor);
                fillCircle(graphics, x, y, 9, selectedColor);
                strokeCircle(graphics, x, y, 9, 1, selectedEdge);
            } else {
                fillCircle(graphics, x, y, 5, chipColor);
                strokeCircle(graphics, x, y, 6, 1, chipEdge);
            }
        }
    }

    private static void drawLabels(GuiGraphics graphics, Minecraft mc, List<ShapeCatalog.Entry> entries, int start,
            int count, int ringSelected, int centerX, int centerY, float alpha) {
        var font = mc.font;
        double step = 360.0D / count;
        int labelColor = argb(alpha * 0.80F, 0xAFC6D6);
        int selectedLabelColor = argb(alpha, 0xFFF2C0);

        for (int i = 0; i < count; i++) {
            double angle = Math.toRadians(-90.0D + step * i);
            int x = centerX + (int) Math.round(Math.cos(angle) * LABEL_RADIUS);
            int y = centerY + (int) Math.round(Math.sin(angle) * LABEL_RADIUS) - 4;
            String text = entries.get(start + i).displayName().getString();
            int half = font.width(text) / 2 + 2;
            int dx = Math.max(4 + half, Math.min(graphics.guiWidth() - 4 - half, x));
            int dy = Math.max(4, Math.min(graphics.guiHeight() - 12, y));
            boolean selectedLabel = i == ringSelected;
            if (selectedLabel) {
                graphics.fill(dx - half, dy - 2, dx + half, dy + 10, argb(alpha * 0.55F, 0x081016));
            }
            graphics.drawCenteredString(font, text, dx, selectedLabel ? dy - 1 : dy, 
                    selectedLabel ? selectedLabelColor : labelColor);
        }
    }

    private static void drawCenter(GuiGraphics graphics, Minecraft mc, List<ShapeCatalog.Entry> entries, int index,
            int centerX, int centerY, float alpha) {
        var font = mc.font;
        String shapeName = entries.get(index).displayName().getString();
        String sizeText = sizeText();
        String info = (index + 1) + " / " + entries.size();

        int contentWidth = Math.max(Math.max(font.width(shapeName), font.width(sizeText)), font.width(info));
        int panelWidth = Math.max(contentWidth, 92) + 16;
        int left = centerX - panelWidth / 2;
        int right = centerX + panelWidth / 2;
        int top = centerY - 24;
        int bottom = centerY + 14;

        graphics.fill(left, top, right, bottom, argb(alpha * 0.80F, 0x081016));
        graphics.fill(left, top, right, top + 1, argb(alpha * 0.55F, 0x3E7FA8));
        graphics.fill(left, bottom - 1, right, bottom, argb(alpha * 0.55F, 0x3E7FA8));

        graphics.drawCenteredString(font, shapeName, centerX, centerY - 18, argb(alpha, 0xFFFFFF));
        graphics.drawCenteredString(font, sizeText, centerX, centerY - 7, argb(alpha, 0x9EE8FF));
        graphics.drawCenteredString(font, info, centerX, centerY + 4, argb(alpha * 0.85F, 0xB9D4E8));

        String hint = Component.translatable("okmshapeswitch.wheel.hint").getString()
                + "  v" + OkmShapeSwitch.version();
        int hintWidth = font.width(hint) / 2 + 4;
        graphics.fill(centerX - hintWidth, centerY + 28, centerX + hintWidth, centerY + 40,
                argb(alpha * 0.62F, 0x081016));
        graphics.drawCenteredString(font, hint, centerX, centerY + 30, argb(alpha * 0.70F, 0x8FA6B8));
    }

    private static String sizeText() {
        PreviewGeometry.Size size = PreviewGeometry.lastSize();
        if (size == null) {
            return Component.translatable("okmshapeswitch.wheel.size_unknown").getString();
        }
        return Component.translatable("okmshapeswitch.wheel.size",
                size.x(), size.y(), size.z(), size.count()).getString();
    }

    private static void fillCircle(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = (int) Math.floor(Math.sqrt((double) radius * radius - (double) dy * dy));
            if (dx >= 0) {
                graphics.fill(centerX - dx, centerY + dy, centerX + dx + 1, centerY + dy + 1, color);
            }
        }
    }

    private static void strokeCircle(GuiGraphics graphics, int centerX, int centerY, int radius, int thickness,
            int color) {
        int inner = Math.max(0, radius - thickness);
        for (int dy = -radius; dy <= radius; dy++) {
            int outerDx = (int) Math.floor(Math.sqrt((double) radius * radius - (double) dy * dy));
            int absDy = Math.abs(dy);
            if (absDy <= inner) {
                int innerDx = (int) Math.floor(Math.sqrt((double) inner * inner - (double) absDy * absDy));
                if (innerDx > 0) {
                    graphics.fill(centerX - outerDx, centerY + dy, centerX - innerDx, centerY + dy + 1, color);
                }
                graphics.fill(centerX + innerDx, centerY + dy, centerX + outerDx + 1, centerY + dy + 1, color);
            } else {
                graphics.fill(centerX - outerDx, centerY + dy, centerX + outerDx + 1, centerY + dy + 1, color);
            }
        }
    }

    private static int argb(float alpha, int rgb) {
        int a = (int) (Math.clamp(alpha, 0.0F, 1.0F) * 255.0F);
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
