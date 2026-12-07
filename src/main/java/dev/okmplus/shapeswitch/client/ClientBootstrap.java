package dev.okmplus.shapeswitch.client;

import dev.okmplus.shapeswitch.OkmShapeSwitch;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** 客户端入口：注册 HUD、按键、输入与渲染事件。 */
public final class ClientBootstrap {

    private static final ResourceLocation WHEEL_LAYER = ResourceLocation.fromNamespaceAndPath(
            OkmShapeSwitch.MOD_ID, "shape_wheel");

    private static boolean greeted;

    private ClientBootstrap() {
    }

    public static void init(IEventBus modBus, ModContainer container) {
        modBus.addListener(ClientBootstrap::onRegisterGuiLayers);
        modBus.addListener(ClientBootstrap::onConfigEvent);
        modBus.addListener(ShapeSwitchKeys::register);

        NeoForge.EVENT_BUS.addListener(ClientBootstrap::onClientTick);
        NeoForge.EVENT_BUS.addListener(ShapeScrollHandler::onScroll);
        NeoForge.EVENT_BUS.addListener(ShapePreviewRenderer::onRenderHighlight);
        NeoForge.EVENT_BUS.addListener(PreviewToggle::onClientTick);
        NeoForge.EVENT_BUS.addListener(ModToggle::onClientTick);

        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, parent) -> new ConfigurationScreen(modContainer, parent));
    }

    /** 进世界后说一句带构建标记的话，方便确认装的是哪一版。 */
    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (greeted || mc.player == null) {
            return;
        }
        greeted = true;
        mc.gui.getChat().addMessage(Component.translatable("okmshapeswitch.message.hello",
                OkmShapeSwitch.version(), OkmShapeSwitch.BUILD_TAG));
    }

    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, WHEEL_LAYER, ShapeWheelOverlay::render);
    }

    private static void onConfigEvent(ModConfigEvent event) {
        PreviewGeometry.invalidate();
    }
}
