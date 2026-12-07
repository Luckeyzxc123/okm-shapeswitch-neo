package dev.okmplus.shapeswitch.client;

import java.util.List;

import dev.okmplus.shapeswitch.OkmShapeSwitch;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/** 形状轮换：读当前形状、取下一个、交给 OKM 保存并同步。 */
public final class ShapeSwitcher {

    private static long lastSwitchMillis = Long.MIN_VALUE;
    private static boolean warnedEmpty;

    private ShapeSwitcher() {
    }

    public static long lastSwitchMillis() {
        return lastSwitchMillis;
    }

    /** 关闭模组或切换世界时清掉残留状态。 */
    public static void reset() {
        lastSwitchMillis = Long.MIN_VALUE;
        warnedEmpty = false;
    }

    /**
     * 轮盘只在真正切换过形状后短暂出现，按住 Shift 蹲下不会弹出。
     */
    public static boolean wheelVisible(long now) {
        if (!ShapeSwitchConfig.enabled() || !ShapeSwitchConfig.showWheel()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            return false;
        }
        if (lastSwitchMillis == Long.MIN_VALUE) {
            return false;
        }
        return now - lastSwitchMillis < ShapeSwitchConfig.wheelHoldMillis();
    }

    /**
     * @param direction +1 下一个，-1 上一个
     * @return 是否切换成功
     */
    public static boolean cycle(int direction) {
        if (!ShapeSwitchConfig.enabled()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return false;
        }

        List<ShapeCatalog.Entry> entries = ShapeCatalog.entries();
        if (entries.isEmpty()) {
            if (!warnedEmpty) {
                warnedEmpty = true;
                OkmShapeSwitch.LOGGER.warn("[ShapeSwitch] 没读到 OKM 的形状列表，切换功能不可用。");
            }
            return false;
        }
        if (entries.size() < 2) {
            notify(mc, entries.get(0));
            return false;
        }

        int step = direction >= 0 ? 1 : -1;
        if (ShapeSwitchConfig.invertScroll()) {
            step = -step;
        }
        int current = ShapeCatalog.indexOfSelected(entries);
        if (current < 0) {
            current = step > 0 ? -1 : 0;
        }
        int next = Math.floorMod(current + step, entries.size());
        if (next == current) {
            return false;
        }

        ShapeCatalog.Entry target = entries.get(next);
        if (!OkmBridge.setSelectedShape(target.id())) {
            OkmShapeSwitch.LOGGER.warn("[ShapeSwitch] OKM 拒绝切换到 {}", target.id());
            return false;
        }

        lastSwitchMillis = Util.getMillis();
        notify(mc, target);
        return true;
    }

    private static void notify(Minecraft mc, ShapeCatalog.Entry entry) {
        LocalPlayer player = mc.player;
        if (player == null || !ShapeSwitchConfig.showActionBar()) {
            return;
        }
        List<ShapeCatalog.Entry> entries = ShapeCatalog.entries();
        int index = Math.max(0, ShapeCatalog.indexOfSelected(entries));
        player.displayClientMessage(
                Component.translatable("okmshapeswitch.actionbar.switched",
                        entry.displayName(), index + 1, entries.size()),
                true);
    }
}
