package dev.okmplus.shapeswitch.client;

import dev.okmplus.shapeswitch.OkmShapeSwitch;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** B 键：只开关形状预览。 */
public final class PreviewToggle {

    private PreviewToggle() {
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        while (ShapeSwitchKeys.TOGGLE_PREVIEW.consumeClick()) {
            boolean enable = !ShapeSwitchConfig.previewEnabled();
            String mode = enable ? "always" : "off";
            try {
                ShapeSwitchConfig.PREVIEW_MODE.set(mode);
                ShapeSwitchConfig.SPEC.save();
            } catch (RuntimeException e) {
                OkmShapeSwitch.LOGGER.warn("[ShapeSwitch] 保存预览开关失败", e);
            }
            PreviewGeometry.invalidate();
            mc.player.displayClientMessage(
                    Component.translatable(enable
                            ? "okmshapeswitch.message.preview_on"
                            : "okmshapeswitch.message.preview_off"),
                    true);
        }
    }
}
