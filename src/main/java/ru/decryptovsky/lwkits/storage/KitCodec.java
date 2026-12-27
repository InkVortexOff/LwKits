package ru.decryptovsky.lwkits.storage;

import org.bukkit.inventory.ItemStack;
import ru.decryptovsky.lwkits.kit.Kit;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class KitCodec {

    private KitCodec() {
    }

    public static List<Object> encodeYaml(Kit kit) {
        List<Object> encoded = new ArrayList<>(Kit.LAYOUT_SIZE);

        for (int slot = 0; slot < Kit.LAYOUT_SIZE; slot++) {
            ItemStack stack = kit.item(slot);
            encoded.add(stack == null ? null : Base64.getEncoder().encodeToString(stack.serializeAsBytes()));
        }

        return encoded;
    }

    public static void decodeYaml(Kit kit, List<?> raw) {
        if (raw == null) {
            return;
        }

        for (int slot = 0; slot < Kit.LAYOUT_SIZE && slot < raw.size(); slot++) {
            Object value = raw.get(slot);

            if (value instanceof String encoded && !encoded.isBlank()) {
                try {
                    kit.item(slot, ItemStack.deserializeBytes(Base64.getDecoder().decode(encoded)));
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static String encodeText(Kit kit) {
        StringBuilder builder = new StringBuilder();

        for (int slot = 0; slot < Kit.LAYOUT_SIZE; slot++) {
            ItemStack stack = kit.item(slot);

            if (stack == null) {
                continue;
            }

            if (builder.length() > 0) {
                builder.append('\n');
            }

            builder.append(slot).append(':')
                    .append(Base64.getEncoder().encodeToString(stack.serializeAsBytes()));
        }

        return builder.toString();
    }

    public static void decodeText(Kit kit, String text) {
        if (text == null || text.isBlank()) {
            return;
        }

        for (String line : text.split("\n")) {
            int colon = line.indexOf(':');

            if (colon <= 0) {
                continue;
            }

            try {
                int slot = Integer.parseInt(line.substring(0, colon));
                ItemStack stack = ItemStack.deserializeBytes(Base64.getDecoder().decode(line.substring(colon + 1)));
                kit.item(slot, stack);
            } catch (Exception ignored) {
            }
        }
    }
}
