package dev.okmplus.shapeswitch.client;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import net.neoforged.neoforge.common.ModConfigSpec;

/** 客户端配置。配置没读出来时统一退回默认值，不影响功能。 */
public final class ShapeSwitchConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("总开关：是否允许 Shift + 滚轮 切换挖掘形状。")
            .define("enabled", true);

    public static final ModConfigSpec.BooleanValue REQUIRE_SHIFT = BUILDER
            .comment("切换时要按住 Shift。改成 false 则单独滚轮就能切换（会顶掉快捷栏滚动）。")
            .define("requireShift", true);

    public static final ModConfigSpec.BooleanValue INVERT_SCROLL = BUILDER
            .comment("反转滚轮方向（默认上滚 = 下一个形状）。")
            .define("invertScroll", false);

    public static final ModConfigSpec.BooleanValue SHOW_WHEEL = BUILDER
            .comment("显示形状轮盘（按住 Shift 时）。")
            .define("showWheel", true);

    public static final ModConfigSpec.IntValue WHEEL_HOLD_MS = BUILDER
            .comment("松开 Shift 后轮盘继续显示的时长（毫秒）。")
            .defineInRange("wheelHoldMillis", 1200, 200, 10_000);

    public static final ModConfigSpec.IntValue HUD_OFFSET_Y = BUILDER
            .comment("轮盘中心相对屏幕中心的垂直偏移（像素，正数向下）。")
            .defineInRange("wheelOffsetY", 0, -200, 200);

    public static final ModConfigSpec.BooleanValue SHOW_ACTION_BAR = BUILDER
            .comment("切换时在物品栏上方提示形状名。")
            .define("showActionBar", true);

    // 不用 defineInList：首次生成配置时 NeoForge 会拿 null 去测可选值，List.of 的 contains(null) 会抛 NPE。
    public static final ModConfigSpec.ConfigValue<String> PREVIEW_MODE = BUILDER
            .comment("预览显示时机：always / shift / off。")
            .define("previewMode", "always");

    public static final ModConfigSpec.IntValue PREVIEW_MAX_BLOCKS = BUILDER
            .comment("预览最多计算并渲染多少个方块。")
            .defineInRange("previewMaxBlocks", 512, 1, 4096);

    public static final ModConfigSpec.IntValue PREVIEW_ALPHA = BUILDER
            .comment("预览线框不透明度（0-255）。")
            .defineInRange("previewAlpha", 150, 0, 255);

    public static final ModConfigSpec.BooleanValue PREVIEW_SHOW_ORIGIN = BUILDER
            .comment("把准星所指的原方块一起高亮。")
            .define("previewShowOrigin", true);

    public static final ModConfigSpec.BooleanValue PREVIEW_MATCH_OKM_LIMITS = BUILDER
            .comment("预览沿用 OKM 的 maxBlocks / maxDistance / allowDiagonal。")
            .define("previewUseOkmLimits", true);

    public static final ModConfigSpec.ConfigValue<String> EXCLUDED_SHAPES = BUILDER
            .comment("不参与轮换的形状 ID，逗号分隔，例如 \"onekeyminer:amorphous\"。")
            .define("excludedShapes", "");

    public static final ModConfigSpec SPEC = BUILDER.build();

    private ShapeSwitchConfig() {
    }

    public static boolean enabled() {
        return bool(ENABLED, true);
    }

    public static boolean requireShift() {
        return bool(REQUIRE_SHIFT, true);
    }

    public static boolean invertScroll() {
        return bool(INVERT_SCROLL, false);
    }

    public static boolean showWheel() {
        return bool(SHOW_WHEEL, true);
    }

    public static int wheelHoldMillis() {
        return integer(WHEEL_HOLD_MS, 1200);
    }

    public static int wheelOffsetY() {
        return integer(HUD_OFFSET_Y, 0);
    }

    public static boolean showActionBar() {
        return bool(SHOW_ACTION_BAR, true);
    }

    public static int previewMaxBlocks() {
        return integer(PREVIEW_MAX_BLOCKS, 512);
    }

    public static int previewAlpha() {
        return integer(PREVIEW_ALPHA, 150);
    }

    public static boolean previewShowOrigin() {
        return bool(PREVIEW_SHOW_ORIGIN, true);
    }

    public static boolean useOkmLimits() {
        return bool(PREVIEW_MATCH_OKM_LIMITS, true);
    }

    public static boolean previewModeShift() {
        return "shift".equals(previewMode());
    }

    public static boolean previewEnabled() {
        String mode = previewMode();
        return "always".equals(mode) || "shift".equals(mode);
    }

    public static String previewMode() {
        String raw;
        try {
            raw = PREVIEW_MODE.get();
        } catch (RuntimeException e) {
            return "always";
        }
        if (raw == null) {
            return "always";
        }
        String mode = raw.trim().toLowerCase(Locale.ROOT);
        return switch (mode) {
            case "shift", "off", "always" -> mode;
            default -> "always";
        };
    }

    public static Set<String> excludedShapeIds() {
        String raw;
        try {
            raw = EXCLUDED_SHAPES.get();
        } catch (RuntimeException e) {
            return Set.of();
        }
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        Set<String> ids = new LinkedHashSet<>();
        for (String part : raw.split(",")) {
            String id = part.trim();
            if (!id.isEmpty()) {
                ids.add(id);
            }
        }
        return ids;
    }

    private static boolean bool(ModConfigSpec.BooleanValue value, boolean fallback) {
        try {
            Boolean result = value.get();
            return result == null ? fallback : result;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static int integer(ModConfigSpec.IntValue value, int fallback) {
        try {
            Integer result = value.get();
            return result == null ? fallback : result;
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
