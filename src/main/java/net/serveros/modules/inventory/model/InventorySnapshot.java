package net.serveros.modules.inventory.model;

import net.serveros.core.util.ValidationUtils;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Immutable cached domain record representing a player's inventory snapshot at a specific point in time.
 * Note: Offline snapshots are cached inspection data, not authoritative live player data.
 */
public record InventorySnapshot(
        UUID targetUuid,
        String targetName,
        long snapshotTimestamp,
        int snapshotVersion,
        byte[] mainInventoryBytes,
        byte[] armorBytes,
        byte[] offhandBytes,
        byte[] enderChestBytes,
        double health,
        int foodLevel,
        int level,
        float exp
) {
    public InventorySnapshot {
        Objects.requireNonNull(targetUuid, "targetUuid cannot be null");
        targetName = (targetName == null || targetName.isBlank()) ? "Unknown" : targetName;
        mainInventoryBytes = (mainInventoryBytes != null) ? mainInventoryBytes : new byte[0];
        armorBytes = (armorBytes != null) ? armorBytes : new byte[0];
        offhandBytes = (offhandBytes != null) ? offhandBytes : new byte[0];
        enderChestBytes = (enderChestBytes != null) ? enderChestBytes : new byte[0];
    }

    public static InventorySnapshot fromPlayer(org.bukkit.entity.Player player, int version) {
        Objects.requireNonNull(player, "player cannot be null");

        ItemStack[] mainItems = new ItemStack[36];
        for (int i = 0; i < 36; i++) {
            mainItems[i] = player.getInventory().getItem(i);
        }

        ItemStack[] armorItems = new ItemStack[]{
                player.getInventory().getHelmet(),
                player.getInventory().getChestplate(),
                player.getInventory().getLeggings(),
                player.getInventory().getBoots()
        };

        ItemStack[] offhandItems = new ItemStack[]{player.getInventory().getItemInOffHand()};

        ItemStack[] enderItems = new ItemStack[27];
        for (int i = 0; i < 27; i++) {
            enderItems[i] = player.getEnderChest().getItem(i);
        }

        byte[] mainBytes = ItemStack.serializeItemsAsBytes(mainItems);
        byte[] armBytes = ItemStack.serializeItemsAsBytes(armorItems);
        byte[] offBytes = ItemStack.serializeItemsAsBytes(offhandItems);
        byte[] endBytes = ItemStack.serializeItemsAsBytes(enderItems);

        return new InventorySnapshot(
                player.getUniqueId(),
                player.getName(),
                System.currentTimeMillis(),
                version,
                mainBytes,
                armBytes,
                offBytes,
                endBytes,
                player.getHealth(),
                player.getFoodLevel(),
                player.getLevel(),
                player.getExp()
        );
    }

    public ItemStack[] getMainItems() {
        if (mainInventoryBytes.length == 0) return new ItemStack[36];
        try {
            ItemStack[] items = ItemStack.deserializeItemsFromBytes(mainInventoryBytes);
            if (items.length == 36) return items;
            ItemStack[] fixed = new ItemStack[36];
            System.arraycopy(items, 0, fixed, 0, Math.min(items.length, 36));
            return fixed;
        } catch (Exception e) {
            return new ItemStack[36];
        }
    }

    public ItemStack[] getArmorItems() {
        if (armorBytes.length == 0) return new ItemStack[4];
        try {
            ItemStack[] items = ItemStack.deserializeItemsFromBytes(armorBytes);
            if (items.length == 4) return items;
            ItemStack[] fixed = new ItemStack[4];
            System.arraycopy(items, 0, fixed, 0, Math.min(items.length, 4));
            return fixed;
        } catch (Exception e) {
            return new ItemStack[4];
        }
    }

    public ItemStack getOffhandItem() {
        if (offhandBytes.length == 0) return null;
        try {
            ItemStack[] items = ItemStack.deserializeItemsFromBytes(offhandBytes);
            return (items.length > 0) ? items[0] : null;
        } catch (Exception e) {
            return null;
        }
    }

    public ItemStack[] getEnderChestItems() {
        if (enderChestBytes.length == 0) return new ItemStack[27];
        try {
            ItemStack[] items = ItemStack.deserializeItemsFromBytes(enderChestBytes);
            if (items.length == 27) return items;
            ItemStack[] fixed = new ItemStack[27];
            System.arraycopy(items, 0, fixed, 0, Math.min(items.length, 27));
            return fixed;
        } catch (Exception e) {
            return new ItemStack[27];
        }
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("targetUuid", targetUuid.toString());
        map.put("targetName", targetName);
        map.put("snapshotTimestamp", snapshotTimestamp);
        map.put("snapshotVersion", snapshotVersion);
        map.put("mainInventoryBase64", Base64.getEncoder().encodeToString(mainInventoryBytes));
        map.put("armorBase64", Base64.getEncoder().encodeToString(armorBytes));
        map.put("offhandBase64", Base64.getEncoder().encodeToString(offhandBytes));
        map.put("enderChestBase64", Base64.getEncoder().encodeToString(enderChestBytes));
        map.put("health", health);
        map.put("foodLevel", foodLevel);
        map.put("level", level);
        map.put("exp", (double) exp);
        return map;
    }

    public static InventorySnapshot deserialize(Map<String, Object> map) {
        if (map == null) return null;

        try {
            String uuidStr = String.valueOf(map.get("targetUuid"));
            UUID targetUuid = ValidationUtils.parseUUID(uuidStr);
            if (targetUuid == null) return null;

            String targetName = map.containsKey("targetName") ? String.valueOf(map.get("targetName")) : "Unknown";
            long timestamp = map.containsKey("snapshotTimestamp") ? ((Number) map.get("snapshotTimestamp")).longValue() : System.currentTimeMillis();
            int version = map.containsKey("snapshotVersion") ? ((Number) map.get("snapshotVersion")).intValue() : 1;

            byte[] mainBytes = map.containsKey("mainInventoryBase64") ? Base64.getDecoder().decode(String.valueOf(map.get("mainInventoryBase64"))) : new byte[0];
            byte[] armBytes = map.containsKey("armorBase64") ? Base64.getDecoder().decode(String.valueOf(map.get("armorBase64"))) : new byte[0];
            byte[] offBytes = map.containsKey("offhandBase64") ? Base64.getDecoder().decode(String.valueOf(map.get("offhandBase64"))) : new byte[0];
            byte[] endBytes = map.containsKey("enderChestBase64") ? Base64.getDecoder().decode(String.valueOf(map.get("enderChestBase64"))) : new byte[0];

            double health = map.containsKey("health") ? ((Number) map.get("health")).doubleValue() : 20.0;
            int foodLevel = map.containsKey("foodLevel") ? ((Number) map.get("foodLevel")).intValue() : 20;
            int level = map.containsKey("level") ? ((Number) map.get("level")).intValue() : 0;
            float exp = map.containsKey("exp") ? ((Number) map.get("exp")).floatValue() : 0.0f;

            return new InventorySnapshot(
                    targetUuid,
                    targetName,
                    timestamp,
                    version,
                    mainBytes,
                    armBytes,
                    offBytes,
                    endBytes,
                    health,
                    foodLevel,
                    level,
                    exp
            );
        } catch (Exception e) {
            return null;
        }
    }
}
