package dev.okmplus.shapeswitch;

import com.mojang.logging.LogUtils;
import dev.okmplus.shapeswitch.client.ClientBootstrap;
import dev.okmplus.shapeswitch.client.ShapeSwitchConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * 一键连锁形状切换+：给 OneKeyMiner 加滚轮切形状和形状预览。
 * 纯客户端模组，服务端不用装。
 */
@Mod(value = OkmShapeSwitch.MOD_ID, dist = Dist.CLIENT)
public final class OkmShapeSwitch {

    public static final String MOD_ID = "okmshapeswitch";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** 构建标记：进游戏时的提示里会带上它，用来确认装的是不是新包。 */
    public static final String BUILD_TAG = "r3";

    public OkmShapeSwitch(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ShapeSwitchConfig.SPEC, "okm-shapeswitch-client.toml");
        ClientBootstrap.init(modBus, container);
        LOGGER.info("[ShapeSwitch] 载入构建 {}", BUILD_TAG);
    }

    /** 读取模组元数据里的版本号。 */
    public static String version() {
        return ModList.get()
                .getModContainerById(MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("?");
    }
}
