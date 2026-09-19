package fr.nocsy.mcpets.data.livingpets;

import fr.nocsy.mcpets.compat.MMOItemsStatExtractor;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.utils.BukkitSerialization;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PetEquipment {

    private static final Map<UUID, Map<String, PetEquipment>> petEquipmentMap = new ConcurrentHashMap<>();

    @Getter
    private final UUID owner;
    @Getter
    private final String petId;

    @Getter
    @Setter
    private ItemStack runeItem;

    @Getter
    @Setter
    private ItemStack charmItem;

    @Getter
    @Setter
    private ItemStack pendantItem;

    public ItemStack getArmorItem() {
        return charmItem;
    }

    public void setArmorItem(ItemStack armorItem) {
        this.charmItem = armorItem;
    }

    public ItemStack getBagItem() {
        return pendantItem;
    }

    public void setBagItem(ItemStack bagItem) {
        this.pendantItem = bagItem;
    }

    public int getBonusInventorySlots() {
        if (pendantItem == null || pendantItem.getType().isAir()) return 0;
        int slots = (int) MMOItemsStatExtractor.getPetInventorySlot(pendantItem);
        if (slots <= 0) return 0;
        while (slots % 9 != 0 && slots < 54) {
            slots++;
        }
        return Math.min(54, Math.max(9, slots));
    }

    public PetEquipment(UUID owner, String petId) {
        this.owner = owner;
        this.petId = petId;
    }

    public static PetEquipment get(UUID owner, String petId) {
        if (owner == null || petId == null) return null;
        Map<String, PetEquipment> ownerEquip = petEquipmentMap.computeIfAbsent(owner, k -> new ConcurrentHashMap<>());
        for (Map.Entry<String, PetEquipment> entry : ownerEquip.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(petId)) {
                return entry.getValue();
            }
        }
        PetEquipment equip = new PetEquipment(owner, petId);
        ownerEquip.put(petId, equip);
        return equip;
    }

    public static Map<UUID, Map<String, PetEquipment>> getPetEquipmentMap() {
        return petEquipmentMap;
    }

    public String serialize() {
        String r = (runeItem != null && runeItem.getType() != Material.AIR) ? BukkitSerialization.toBase64(runeItem) : "AIR";
        String c = (charmItem != null && charmItem.getType() != Material.AIR) ? BukkitSerialization.toBase64(charmItem) : "AIR";
        String p = (pendantItem != null && pendantItem.getType() != Material.AIR) ? BukkitSerialization.toBase64(pendantItem) : "AIR";
        return petId + ";" + r.replace("\n", "").replace("\r", "") + ";" + c.replace("\n", "").replace("\r", "") + ";" + p.replace("\n", "").replace("\r", "");
    }

    public static void unserialize(String seria, UUID owner) {
        if (seria == null || seria.isEmpty() || owner == null) return;
        String[] parts = seria.split(";");
        if (parts.length < 4) return;
        String petId = parts[0];
        PetEquipment equip = get(owner, petId);
        if (equip == null) return;
        try {
            if (!parts[1].equals("AIR")) equip.setRuneItem(BukkitSerialization.itemFromBase64(parts[1]));
            if (!parts[2].equals("AIR")) equip.setCharmItem(BukkitSerialization.itemFromBase64(parts[2]));
            if (!parts[3].equals("AIR")) equip.setPendantItem(BukkitSerialization.itemFromBase64(parts[3]));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public double getTotalBonusHealth() {
        return MMOItemsStatExtractor.getMaxHealth(runeItem) +
               MMOItemsStatExtractor.getMaxHealth(charmItem) +
               MMOItemsStatExtractor.getMaxHealth(pendantItem);
    }

    public double getTotalBonusDamage() {
        return MMOItemsStatExtractor.getAttackDamage(runeItem) +
               MMOItemsStatExtractor.getAttackDamage(charmItem) +
               MMOItemsStatExtractor.getAttackDamage(pendantItem);
    }

    public double getTotalBonusSpeed() {
        return MMOItemsStatExtractor.getMovementSpeed(runeItem) +
               MMOItemsStatExtractor.getMovementSpeed(charmItem) +
               MMOItemsStatExtractor.getMovementSpeed(pendantItem);
    }

    public double getTotalBonusRegen() {
        return MMOItemsStatExtractor.getHealthRegeneration(runeItem) +
               MMOItemsStatExtractor.getHealthRegeneration(charmItem) +
               MMOItemsStatExtractor.getHealthRegeneration(pendantItem);
    }

    public double getTotalBonusCritChance() {
        return MMOItemsStatExtractor.getCriticalStrikeChance(runeItem) +
               MMOItemsStatExtractor.getCriticalStrikeChance(charmItem) +
               MMOItemsStatExtractor.getCriticalStrikeChance(pendantItem);
    }

    public double getTotalBonusCritDamage() {
        return MMOItemsStatExtractor.getCriticalStrikePower(runeItem) +
               MMOItemsStatExtractor.getCriticalStrikePower(charmItem) +
               MMOItemsStatExtractor.getCriticalStrikePower(pendantItem);
    }

    public double getTotalBonusDefense() {
        return MMOItemsStatExtractor.getDefense(runeItem) +
               MMOItemsStatExtractor.getDefense(charmItem) +
               MMOItemsStatExtractor.getDefense(pendantItem);
    }

    public void applyStatsToPet(Pet pet) {
        if (pet == null || !pet.isStillHere()) return;

        double bonusHealth = getTotalBonusHealth();
        double bonusDamage = getTotalBonusDamage();
        double bonusSpeed = getTotalBonusSpeed();
        double bonusCritChance = getTotalBonusCritChance();
        double bonusCritDamage = getTotalBonusCritDamage();

        if (bonusSpeed > 1.0) {
            bonusSpeed = bonusSpeed / 100.0;
        }

        if (pet.getPetStats() != null) {
            pet.getPetStats().refreshMaxHealth();
        }

        if (pet.getActiveMob() != null) {
            try {
                pet.getActiveMob().getVariables().putDouble("bonus_damage", bonusDamage);
                pet.getActiveMob().getVariables().putDouble("equipment_damage", bonusDamage);
                pet.getActiveMob().getVariables().putDouble("equipment_health", bonusHealth);
                pet.getActiveMob().getVariables().putDouble("equipment_speed", bonusSpeed);
                pet.getActiveMob().getVariables().putDouble("equipment_crit_chance", bonusCritChance);
                pet.getActiveMob().getVariables().putDouble("equipment_crit_damage", bonusCritDamage);
            } catch (Throwable ignored) {}

            org.bukkit.entity.Entity ent = pet.getActiveMob().getEntity().getBukkitEntity();
            if (ent instanceof org.bukkit.entity.LivingEntity living) {
                double maxHp = (pet.getPetStats() != null) ? pet.getPetStats().getMaxHealth() : (100.0 + bonusHealth);
                org.bukkit.attribute.AttributeInstance hpAttr = null;
                try {
                    hpAttr = living.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
                } catch (Throwable ignored) {}
                if (hpAttr == null) {
                    try {
                        hpAttr = living.getAttribute(org.bukkit.attribute.Attribute.valueOf("MAX_HEALTH"));
                    } catch (Throwable ignored) {}
                }
                if (hpAttr != null) {
                    hpAttr.setBaseValue(maxHp);
                }
                double curHp = (pet.getPetStats() != null) ? pet.getPetStats().getCurrentHealth() : maxHp;
                double clamped = Math.min(Math.max(1.0, curHp), maxHp);
                living.setHealth(clamped);

                try {
                    if (pet.getActiveMob().getEntity() != null) {
                        pet.getActiveMob().getEntity().setMaxHealth(maxHp);
                        pet.getActiveMob().getEntity().setHealth(clamped);
                    }
                } catch (Throwable ignored) {}

                org.bukkit.attribute.AttributeInstance speedAttr = living.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = 0.23;
                    speedAttr.setBaseValue(baseSpeed + bonusSpeed);
                }

                org.bukkit.attribute.AttributeInstance dmgAttr = living.getAttribute(org.bukkit.attribute.Attribute.GENERIC_ATTACK_DAMAGE);
                if (dmgAttr != null) {
                    dmgAttr.setBaseValue(3.0 + bonusDamage);
                }
            }
        }
    }
}
