package fr.nocsy.mcpets.utils;

import java.time.Duration;
import java.util.Arrays;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.title.Title;
import net.kyori.adventure.text.Component;

public enum PetAnnouncement {

    TITLE("title"),
    CHAT("chat"),
    ACTIONBAR("actionbar"),
    TOAST("toast"),
    TOAST_TASK("toast_task"),
    TOAST_GOAL("toast_goal"),
    TOAST_CHALLENGE("toast_challenge");

    private final String announcementType;

    PetAnnouncement(String announcementType) {
        this.announcementType = announcementType;
    }

    public void announce(Player p, String message) {
        announce(p, message, Material.BONE);
    }

    public void announce(Player p, String message, Material icon) {
        if (p == null || !p.isOnline() || message == null || message.isEmpty()) return;

        switch(announcementType) {
            case "title": {
                Title.Times times = Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(2000), Duration.ofMillis(500));
                String[] cut = message.split("\n", 2);
                if (cut.length == 2) {
                    Component title = Utils.toComponent(cut[0]);
                    Component subtitle = Utils.toComponent(cut[1]);
                    p.showTitle(Title.title(title, subtitle, times));
                } else {
                    p.showTitle(Title.title(Utils.toComponent(message), Component.empty(), times));
                }
                break;
            }
            case "chat":
                p.sendMessage(Utils.toComponentWithPrefix(message));
                break;
            case "actionbar":
                p.sendActionBar(Utils.toComponent(message));
                break;
            case "toast":
            case "toast_goal":
                sendToastMessage(p, message, icon, ToastUtils.FrameType.GOAL);
                break;
            case "toast_task":
                sendToastMessage(p, message, icon, ToastUtils.FrameType.TASK);
                break;
            case "toast_challenge":
                sendToastMessage(p, message, icon, ToastUtils.FrameType.CHALLENGE);
                break;
            default:
                p.sendMessage(Utils.toComponentWithPrefix(message));
        }
    }

    private void sendToastMessage(Player p, String message, Material icon, ToastUtils.FrameType frameType) {
        String cleanMessage = message.replace("\\n", " ").replace("\n", " ").trim();
        ToastUtils.sendToast(p, cleanMessage, "", icon, frameType);
    }

    /**
     * Get the announcement corresponding to the string name
     * Default is CHAT
     */
    public static PetAnnouncement get(String name) {
        if (name == null) return PetAnnouncement.CHAT;
        return Arrays.stream(PetAnnouncement.values())
                .filter(petAnnouncement -> petAnnouncement.name().equalsIgnoreCase(name)
                        || petAnnouncement.announcementType.equalsIgnoreCase(name))
                .findFirst().orElse(PetAnnouncement.CHAT);
    }

}
