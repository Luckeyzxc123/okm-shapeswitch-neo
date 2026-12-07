package dev.okmplus.shapeswitch.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.network.chat.Component;

/** OKM 注册表里的可切换形状。 */
public final class ShapeCatalog {

    public record Entry(String id, String translationKey) {

        public Component displayName() {
            return Component.translatableWithFallback(translationKey, humanize(id));
        }
    }

    private static List<Entry> cached = List.of();
    private static String cachedSignature = "";

    private ShapeCatalog() {
    }

    public static List<Entry> entries() {
        if (!OkmBridge.available()) {
            return List.of();
        }
        List<?> shapes = OkmBridge.registeredShapes();
        if (shapes.isEmpty()) {
            return List.of();
        }

        Set<String> excluded = ShapeSwitchConfig.excludedShapeIds();
        String signature = shapes.size() + "|" + excluded;
        if (signature.equals(cachedSignature)) {
            return cached;
        }

        List<Entry> out = new ArrayList<>(shapes.size());
        for (Object shape : shapes) {
            if (shape == null) {
                continue;
            }
            String id = OkmBridge.shapeId(shape);
            if (id.isBlank() || excluded.contains(id)) {
                continue;
            }
            String key = OkmBridge.shapeTranslationKey(shape);
            if (key.isBlank()) {
                key = "shape." + id.replace(':', '.');
            }
            out.add(new Entry(id, key));
        }

        List<Entry> result = List.copyOf(out);
        cachedSignature = signature;
        cached = result;
        return result;
    }

    public static String selectedShapeId() {
        return OkmBridge.selectedShape();
    }

    /** 当前形状在列表里的下标，找不到返回 -1。 */
    public static int indexOfSelected(List<Entry> entries) {
        if (entries.isEmpty()) {
            return -1;
        }
        String selected = selectedShapeId();
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).id().equals(selected)) {
                return i;
            }
        }
        return -1;
    }

    /** onekeyminer:small_tunnel -> Small Tunnel */
    public static String humanize(String id) {
        int colon = id.indexOf(':');
        String path = colon >= 0 ? id.substring(colon + 1) : id;
        String[] parts = path.split("[_\\-]+");
        StringBuilder sb = new StringBuilder(path.length());
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1));
            }
        }
        return sb.isEmpty() ? id : sb.toString();
    }
}
