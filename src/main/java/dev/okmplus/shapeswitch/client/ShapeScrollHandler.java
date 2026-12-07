package dev.okmplus.shapeswitch.client;

import dev.okmplus.shapeswitch.OkmShapeSwitch;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;

/** Shift + 滚轮切换形状。事件在原版处理快捷栏滚动之前触发。 */
public final class ShapeScrollHandler {

    private ShapeScrollHandler() {
    }

    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (!ShapeSwitchConfig.enabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) {
            return;
        }
        if (ShapeSwitchConfig.requireShift() && !ShiftTracker.isShiftDown(mc)) {
            return;
        }

        double delta = event.getScrollDeltaY();
        if (delta == 0.0D) {
            return;
        }

        boolean switched;
        try {
            switched = ShapeSwitcher.cycle(delta > 0.0D ? 1 : -1);
        } catch (RuntimeException | LinkageError e) {
            OkmShapeSwitch.LOGGER.error("[ShapeSwitch] 切换形状失败", e);
            return;
        }

        if (switched) {
            event.setCanceled(true);
        }
    }
}
