package fr.nocsy.mcpets.utils;

import com.google.gson.JsonObject;
import fr.nocsy.mcpets.MCPets;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.UUID;

public class ToastUtils {

    public enum FrameType {
        TASK("task"),
        GOAL("goal"),
        CHALLENGE("challenge");

        private final String name;

        FrameType(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public static FrameType fromString(String str) {
            if (str == null) return GOAL;
            for (FrameType type : values()) {
                if (type.name().equalsIgnoreCase(str) || type.getName().equalsIgnoreCase(str)) {
                    return type;
                }
            }
            return GOAL;
        }
    }

    public static void sendToast(Player player, String title, String description, Material icon, FrameType frame) {
        if (player == null || !player.isOnline()) return;

        Material itemMat = (icon != null && icon != Material.AIR) ? icon : Material.BONE;
        FrameType frameType = (frame != null) ? frame : FrameType.GOAL;

        String keyStr = "toast_" + UUID.randomUUID().toString().replace("-", "").toLowerCase(Locale.ROOT);
        NamespacedKey key = new NamespacedKey(MCPets.getInstance(), keyStr);

        try {
            JsonObject json = new JsonObject();

            JsonObject display = new JsonObject();
            JsonObject iconObj = new JsonObject();
            String itemKey = itemMat.getKey().toString();
            iconObj.addProperty("id", itemKey);
            iconObj.addProperty("item", itemKey);
            display.add("icon", iconObj);

            display.add("title", GsonComponentSerializer.gson().serializeToTree(Utils.toComponent(title != null ? title : "")));
            display.add("description", GsonComponentSerializer.gson().serializeToTree(Utils.toComponent(description != null ? description : "")));
            display.addProperty("frame", frameType.getName());
            display.addProperty("show_toast", true);
            display.addProperty("announce_to_chat", false);
            display.addProperty("hidden", true);
            display.addProperty("background", "minecraft:textures/gui/advancements/backgrounds/adventure.png");

            json.add("display", display);

            JsonObject criteria = new JsonObject();
            JsonObject trigger = new JsonObject();
            trigger.addProperty("trigger", "minecraft:impossible");
            criteria.add("trigger", trigger);

            json.add("criteria", criteria);

            Advancement adv = Bukkit.getUnsafe().loadAdvancement(key, json.toString());
            if (adv != null) {
                AdvancementProgress progress = player.getAdvancementProgress(adv);
                for (String c : progress.getRemainingCriteria()) {
                    progress.awardCriteria(c);
                }

                Bukkit.getScheduler().runTaskLater(MCPets.getInstance(), () -> {
                    try {
                        if (player.isOnline()) {
                            AdvancementProgress p = player.getAdvancementProgress(adv);
                            for (String c : p.getAwardedCriteria()) {
                                p.revokeCriteria(c);
                            }
                        }
                    } catch (Throwable ignored) {}
                    try {
                        Bukkit.getUnsafe().removeAdvancement(key);
                    } catch (Throwable ignored) {}
                }, 20L);
            }
        } catch (Throwable t) {
            MCPets.getLog().warning("[MCPets] Failed to send toast advancement to " + player.getName() + ": " + t.getMessage());
        }
    }
}
