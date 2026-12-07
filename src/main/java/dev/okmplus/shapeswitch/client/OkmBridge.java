package dev.okmplus.shapeswitch.client;

import java.lang.reflect.Method;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;

import dev.okmplus.shapeswitch.OkmShapeSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * OKM 公开 API 的反射封装。
 *
 * <p>OKM 发布给玩家的 NeoForge jar 是 Forgix 重命名过的，形状类名带平台后缀
 * （{@code ChainShape_neoforge}、{@code ShapeContext$Builder_neoforge} 等），
 * 其中 Builders 的名字在 Java 源码里无法引用，所以只能在运行时按名字查找。</p>
 */
public final class OkmBridge {

    private static final String API_CLASS = "org.xiyu.onekeyminer.api.OneKeyMinerAPI";
    private static final String CONFIG_MANAGER_CLASS = "org.xiyu.onekeyminer.config.ConfigManager";
    private static final String MINER_CONFIG_CLASS = "org.xiyu.onekeyminer.config.MinerConfig";

    private static final Map<Class<?>, Method> PREVIEW_METHODS = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Class<?>> BUILDER_CLASSES = new ConcurrentHashMap<>();
    private static final Map<String, Method> BUILDER_METHODS = new ConcurrentHashMap<>();
    private static final Map<String, Method> GETTERS = new ConcurrentHashMap<>();

    private static volatile Boolean available;
    private static Method mRegisteredShapes;
    private static Method mShapeById;
    private static Method mSelectedShape;
    private static Method mSetSelectedShape;
    private static Method mGetConfig;
    private static Class<?> minerConfigClass;
    private static boolean warned;

    private OkmBridge() {
    }

    public static boolean available() {
        Boolean cached = available;
        if (cached != null) {
            return cached;
        }
        synchronized (OkmBridge.class) {
            if (available != null) {
                return available;
            }
            boolean ok;
            try {
                Class<?> api = Class.forName(API_CLASS);
                mRegisteredShapes = api.getMethod("getRegisteredShapes");
                mShapeById = api.getMethod("getShape", ResourceLocation.class);
                mSelectedShape = api.getMethod("getSelectedShape");
                mSetSelectedShape = api.getMethod("setSelectedShape", String.class);
                try {
                    mGetConfig = Class.forName(CONFIG_MANAGER_CLASS).getMethod("getConfig");
                    minerConfigClass = Class.forName(MINER_CONFIG_CLASS);
                } catch (Throwable ignored) {
                    mGetConfig = null;
                    minerConfigClass = null;
                }
                ok = true;
                OkmShapeSwitch.LOGGER.info("[ShapeSwitch] OKM API: {}", sourceOf(api));
            } catch (Throwable t) {
                ok = false;
                OkmShapeSwitch.LOGGER.error("[ShapeSwitch] 找不到 OKM API {}，功能不可用", API_CLASS, t);
            }
            available = ok;
            return ok;
        }
    }

    public static List<?> registeredShapes() {
        if (!available()) {
            return List.of();
        }
        try {
            Object result = mRegisteredShapes.invoke(null);
            return result instanceof List<?> list ? list : List.of();
        } catch (Throwable t) {
            warnOnce("getRegisteredShapes", t);
            return List.of();
        }
    }

    public static Object shapeById(String id) {
        if (!available() || id == null || id.isBlank()) {
            return null;
        }
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        if (parsed == null) {
            return null;
        }
        try {
            return mShapeById.invoke(null, parsed);
        } catch (Throwable t) {
            warnOnce("getShape", t);
            return null;
        }
    }

    public static String shapeId(Object shape) {
        Object value = callGetter(shape, "getId");
        return value == null ? "" : value.toString();
    }

    public static String shapeTranslationKey(Object shape) {
        Object value = callGetter(shape, "getTranslationKey");
        return value == null ? "" : value.toString();
    }

    public static String selectedShape() {
        if (!available()) {
            return "";
        }
        try {
            Object value = mSelectedShape.invoke(null);
            return value == null ? "" : value.toString();
        } catch (Throwable t) {
            warnOnce("getSelectedShape", t);
            return "";
        }
    }

    public static boolean setSelectedShape(String id) {
        if (!available() || id == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(mSetSelectedShape.invoke(null, id));
        } catch (Throwable t) {
            warnOnce("setSelectedShape", t);
            return false;
        }
    }

    public static int configInt(String field, int fallback) {
        Object value = configField(field);
        return value instanceof Number number ? number.intValue() : fallback;
    }

    public static boolean configBool(String field, boolean fallback) {
        Object value = configField(field);
        return value instanceof Boolean flag ? flag : fallback;
    }

    /** 调 shape#getPreviewPositions，失败返回空列表。 */
    public static List<BlockPos> previewPositions(Object shape, Level level, BlockPos pos, BlockState state,
            Direction facing, Direction vertical, int maxBlocks, int maxDistance, boolean allowDiagonal) {
        if (!available() || shape == null || level == null || pos == null || state == null) {
            return List.of();
        }
        try {
            Method preview = PREVIEW_METHODS.get(shape.getClass());
            if (preview == null) {
                preview = findPreviewMethod(shape.getClass());
                if (preview == null) {
                    warnOnce("getPreviewPositions 不存在", null);
                    return List.of();
                }
                PREVIEW_METHODS.put(shape.getClass(), preview);
            }

            Object builder = newBuilder(preview.getParameterTypes()[0]);
            if (builder == null) {
                warnOnce("找不到 ShapeContext Builder", null);
                return List.of();
            }

            invokeBuilder(builder, "level", level);
            invokeBuilder(builder, "originPos", pos);
            invokeBuilder(builder, "originState", state);
            invokeBuilder(builder, "playerFacing", facing);
            invokeBuilder(builder, "playerLookingVertical", vertical);
            invokeBuilder(builder, "maxBlocks", maxBlocks);
            invokeBuilder(builder, "maxDistance", maxDistance);
            invokeBuilder(builder, "allowDiagonal", allowDiagonal);
            applyBlockMatcher(builder);

            Object context = invokeZeroArg(builder, "build");
            if (context == null) {
                return List.of();
            }
            Object result = preview.invoke(shape, context);
            if (!(result instanceof List<?> raw)) {
                return List.of();
            }
            List<BlockPos> out = new ArrayList<>(raw.size());
            for (Object element : raw) {
                if (element instanceof BlockPos blockPos) {
                    out.add(blockPos);
                }
            }
            return out;
        } catch (Throwable t) {
            warnOnce("计算预览", t);
            return List.of();
        }
    }

    private static Object configField(String field) {
        if (!available() || mGetConfig == null || minerConfigClass == null) {
            return null;
        }
        try {
            Object config = mGetConfig.invoke(null);
            return config == null ? null : minerConfigClass.getField(field).get(config);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object callGetter(Object shape, String name) {
        if (shape == null) {
            return null;
        }
        try {
            String key = shape.getClass().getName() + "#" + name;
            Method method = GETTERS.get(key);
            if (method == null) {
                method = shape.getClass().getMethod(name);
                GETTERS.put(key, method);
            }
            return method.invoke(shape);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Method findPreviewMethod(Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            Method found = oneArgMethodNamed(c.getMethods(), "getPreviewPositions");
            if (found != null) {
                return found;
            }
        }
        for (Class<?> iface : type.getInterfaces()) {
            Method found = oneArgMethodNamed(iface.getMethods(), "getPreviewPositions");
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static Method oneArgMethodNamed(Method[] methods, String name) {
        for (Method method : methods) {
            if (method.getName().equals(name) && method.getParameterCount() == 1) {
                return method;
            }
        }
        return null;
    }

    private static Object newBuilder(Class<?> contextClass) {
        try {
            Class<?> builderClass = BUILDER_CLASSES.get(contextClass);
            if (builderClass == null) {
                builderClass = resolveBuilderClass(contextClass);
                if (builderClass == null) {
                    return null;
                }
                BUILDER_CLASSES.put(contextClass, builderClass);
            }
            return builderClass.getDeclaredConstructor().newInstance();
        } catch (Throwable t) {
            return null;
        }
    }

    /** 依次尝试 Forgix 重命名后 Builder 可能出现的几种类名。 */
    private static Class<?> resolveBuilderClass(Class<?> contextClass) {
        String name = contextClass.getName();
        boolean suffixed = name.endsWith("_neoforge");
        String outer = suffixed ? name.substring(0, name.length() - "_neoforge".length()) : name;
        String suffix = suffixed ? "_neoforge" : "";
        String[] candidates = {
                name + "$Builder",
                outer + "$Builder" + suffix,
                name + "$Builder" + suffix,
                outer + "$Builder",
        };
        for (String candidate : candidates) {
            try {
                return Class.forName(candidate);
            } catch (Throwable ignored) {
                // 试下一个
            }
        }
        return null;
    }

    private static Object invokeBuilder(Object builder, String name, Object argument) {
        try {
            String key = builder.getClass().getName() + "#" + name;
            Method method = BUILDER_METHODS.get(key);
            if (method == null) {
                method = oneArgMethodNamed(builder.getClass().getMethods(), name);
                if (method == null) {
                    return null;
                }
                BUILDER_METHODS.put(key, method);
            }
            return method.invoke(builder, argument);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object invokeZeroArg(Object target, String name) {
        try {
            return target.getClass().getMethod(name).invoke(target);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void applyBlockMatcher(Object builder) {
        try {
            Method method = oneArgMethodNamed(builder.getClass().getMethods(), "blockMatcher");
            if (method == null) {
                return;
            }
            BiPredicate<BlockState, BlockState> matcher = (origin, target) -> target != null
                    && origin != null
                    && !target.isAir()
                    && target.getBlock() == origin.getBlock();
            method.invoke(builder, matcher);
        } catch (Throwable ignored) {
            // 没有 blockMatcher 就用 OKM 默认匹配
        }
    }

    private static String sourceOf(Class<?> type) {
        try {
            CodeSource source = type.getProtectionDomain().getCodeSource();
            return source == null || source.getLocation() == null ? "unknown" : source.getLocation().toString();
        } catch (Throwable t) {
            return "unknown";
        }
    }

    private static void warnOnce(String where, Throwable error) {
        if (warned) {
            return;
        }
        warned = true;
        if (error == null) {
            OkmShapeSwitch.LOGGER.warn("[ShapeSwitch] OKM 调用失败：{}", where);
        } else {
            OkmShapeSwitch.LOGGER.error("[ShapeSwitch] OKM 调用失败：" + where, error);
        }
    }
}
