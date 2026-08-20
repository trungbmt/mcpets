package fr.nocsy.mcpets.compat;

import io.lumine.mythic.lib.api.item.NBTItem;
import org.bukkit.inventory.ItemStack;

public class MMOItemsStatExtractor {

    public static boolean isMMOItem(ItemStack item) {
        if (item == null || item.getType().isAir()) return false;
        try {
            NBTItem nbt = NBTItem.get(item);
            return nbt.hasType();
        } catch (Throwable ignored) {}
        return false;
    }

    public static String getType(ItemStack item) {
        if (item == null || item.getType().isAir()) return null;
        try {
            NBTItem nbt = NBTItem.get(item);
            if (nbt.hasType()) {
                return nbt.getType();
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static double getStat(ItemStack item, String statName) {
        if (item == null || item.getType().isAir()) return 0.0;
        try {
            NBTItem nbt = NBTItem.get(item);

            try {
                double val = nbt.getStat(statName);
                if (val > 0) return val;
                val = nbt.getStat(statName.toUpperCase());
                if (val > 0) return val;
                val = nbt.getStat(statName.toLowerCase().replace("_", "-"));
                if (val > 0) return val;
            } catch (Throwable ignored) {}

            String statUpper = statName.toUpperCase();
            String statLower = statName.toLowerCase();
            String statHyphen = statName.toLowerCase().replace("_", "-");

            for (String key : new String[]{
                "MMOITEMS_" + statUpper,
                statUpper,
                statHyphen,
                statLower,
                "MMOITEMS_" + statHyphen,
                "MMOITEMS_CUSTOM_" + statUpper,
                "MMOITEMS_" + statUpper.replace("_", "")
            }) {
                if (nbt.hasTag(key)) {
                    try {
                        double d = nbt.getDouble(key);
                        if (d > 0) return d;
                    } catch (Throwable ignored) {}
                    try {
                        int i = nbt.getInteger(key);
                        if (i > 0) return (double) i;
                    } catch (Throwable ignored) {}
                    try {
                        String s = nbt.getString(key);
                        if (s != null && !s.isEmpty()) {
                            return Double.parseDouble(s);
                        }
                    } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable ignored) {}
        return 0.0;
    }

    public static double getAttackDamage(ItemStack item) {
        return getStat(item, "ATTACK_DAMAGE");
    }

    public static double getMaxHealth(ItemStack item) {
        return getStat(item, "MAX_HEALTH");
    }

    public static double getHealthRegeneration(ItemStack item) {
        return getStat(item, "HEALTH_REGENERATION");
    }

    public static double getMovementSpeed(ItemStack item) {
        return getStat(item, "MOVEMENT_SPEED");
    }

    public static double getCriticalStrikeChance(ItemStack item) {
        return getStat(item, "CRITICAL_STRIKE_CHANCE");
    }

    public static double getCriticalStrikePower(ItemStack item) {
        return getStat(item, "CRITICAL_STRIKE_POWER");
    }

    public static double getDefense(ItemStack item) {
        return getStat(item, "DEFENSE");
    }

    public static double getRequiredLevel(ItemStack item) {
        return getStat(item, "REQUIRED_LEVEL");
    }

    public static double getPetInventorySlot(ItemStack item) {
        return getStat(item, "PET_INVENTORY_SLOT");
    }
}
