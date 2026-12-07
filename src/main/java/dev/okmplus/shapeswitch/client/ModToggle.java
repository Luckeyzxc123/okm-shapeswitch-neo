package dev.okmplus.shapeswitch.client;

import dev.okmplus.shapeswitch.OkmShapeSwitch;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** V 键：一键开关整个模组（轮盘、滚轮切换、形状预览）。 */
public final class ModToggle {

    /** 关掉模组前预览用的模式，重新打开时还原。 */
    private static String previewBackup = "always";

    private ModToggle() {
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        while (ShapeSwitchKeys.TOGGLE_MOD.consumeClick()) {
            boolean enable = !ShapeSwitchConfig.enabled();
            try {
                if (enable) {
                    ShapeSwitchConfig.ENABLED.set(true);
                    ShapeSwitchConfig.PREVIEW_MODE.set(previewBackup);
                } else {
                    previewBackup = ShapeSwitchConfig.previewMode();
                    ShapeSwitchConfig.ENABLED.set(false);
                    ShapeSwitchConfig.PREVIEW_MODE.set("off");
                }
                ShapeSwitchConfig.SPEC.save();
            } catch (RuntimeException e) {
                OkmShapeSwitch.LOGGER.warn("[ShapeSwitch] 保存开关失败", e);
            }
            PreviewGeometry.invalidate();
            if (!enable) {
                ShapeSwitcher.reset();
            }
            mc.player.displayClientMessage(
                    Component.translatable(enable
                            ? "okmshapeswitch.message.mod_on"
                            : "okmshapeswitch.message.mod_off"),
                    true);
        }
    }
}
