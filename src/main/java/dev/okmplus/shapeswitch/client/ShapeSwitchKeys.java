package dev.okmplus.shapeswitch.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** 按键绑定。 */
public final class ShapeSwitchKeys {

    /** V：开关整个模组（轮盘 + 滚轮切换）。 */
    public static final KeyMapping TOGGLE_MOD = new KeyMapping(
            "key.okmshapeswitch.toggle_mod",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.okmshapeswitch");

    /** B：只开关形状预览。 */
    public static final KeyMapping TOGGLE_PREVIEW = new KeyMapping(
            "key.okmshapeswitch.toggle_preview",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.okmshapeswitch");

    private ShapeSwitchKeys() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_MOD);
        event.register(TOGGLE_PREVIEW);
    }
}
