package fr.nocsy.mcpets.data.config;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.command.CommandSender;

import fr.nocsy.mcpets.utils.ToastUtils;
import fr.nocsy.mcpets.utils.Utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;

import java.time.Duration;
import java.util.Locale;

public enum Language {

    PREFIX("§8[§6Dogeheim Pet§8] » "),

    INVENTORY_PETS_MENU("§0☀ §4Pets §0☀"),
    INVENTORY_PETS_MENU_INTERACTIONS("§0☀ §4Pet §0☀"),

    INVENTORY_MOUNTS_MENU("§0☀ §4Mounts §0☀"),
    INVENTORY_MOUNTS_MENU_INTERACTIONS("§0☀ §4Mount §0☀"),

    MOUNT_ITEM_NAME("§6Mount"),
    MOUNT_ITEM_DESCRIPTION("§7Click to mount your pet"),

    RENAME_ITEM_NAME("§6Rename"),
    RENAME_ITEM_DESCRIPTION("§7Click to rename your pet"),

    BACK_TO_PETMENU_ITEM_NAME("§cBack to menu"),
    BACK_TO_PETMENU_ITEM_DESCRIPTION("§7Click to get back to the menu"),

    INVENTORY_ITEM_NAME("§6Inventory"),
    INVENTORY_ITEM_DESCRIPTION("§7Click to open the pet's inventory"),

    SKINS_ITEM_NAME("§6Skins"),
    SKINS_ITEM_DESCRIPTION("§7Click to change your pet's skin"),

    EQUIPMENT_ITEM_NAME("§6Equipment"),
    EQUIPMENT_DESCRIPTION("§7Click to open your pet's equipment"),

    EQUIPMENT_RUNE_SLOT_NAME("§dĐá Phép §7(Rune)"),
    EQUIPMENT_RUNE_SLOT_DESCRIPTION("§7Kéo và thả Đá Phép vào đây để trang bị."),

    EQUIPMENT_ARMOR_SLOT_NAME("§aGiáp Thú Cưng §7(Armor)"),
    EQUIPMENT_ARMOR_SLOT_DESCRIPTION("§7Kéo và thả Giáp Thú Cưng vào đây để trang bị."),

    EQUIPMENT_BAG_SLOT_NAME("§6Túi Thú Cưng §7(Bag)"),
    EQUIPMENT_BAG_SLOT_DESCRIPTION("§7Kéo và thả Túi Thú Cưng vào đây để trang bị."),

    NEXT_PAGE_ITEM_NAME("§6Next page §7(§e%currentPage%§8/§7%maxPage%)"),
    NEXT_PAGE_ITEM_DESCRIPTION("§eClick§7 to go forward"),

    PREVIOUS_PAGE_ITEM_NAME("§6Previous page §7(§e%currentPage%§8/§7%maxPage%)"),
    PREVIOUS_PAGE_ITEM_DESCRIPTION("§eClick§7 to go backward"),

    NICKNAME("§9Nickname : §7%nickname%"),
    NICKNAME_ITEM_LORE("§cClick here to revoke your pet"),

    SUMMONED("§7A pet has been summoned !"),
    REVOKED("§7Your pet was revoked."),
    REVOKED_FOR_NEW_ONE("§7Your previous pet was revoked to summon the new one."),
    REVOKED_UNKNOWN("§cThe pet could not be spawned due to one of the following reasons :" +
            "\n§7- The provided §cMythicMob in the pet config doesn't exist§7 (try to spawn it through /mm m spawn)§7." +
            "\n§7- The world is on §cpeaceful or easy mode§7." +
            "\n§7- A region §cprevents the mob from spawning§7 (the anchor is an aggressive mob most likely)." +
            "\n§7- You have a §cspawn protector plugin§7, try to spawn the mob in another world or far from spawn." +
            "\n§7- There exist other pets with the §csame id§7. Make sure you have unique ids."),
    MYTHICMOB_NULL("§cThis pet could not be summoned. The associated mythicMob entity or file is null or was removed."),
    NO_MOB_MATCH("§cThis pet could not be summoned. The associated mythicmob isn't registered in MythicMobs."),
    NOT_ALLOWED("§cYou're not allowed to summon this pet."),
    OWNER_NOT_FOUND("§cThis pet could not be summoned. The summoner couldn't be found."),
    REVOKED_BEFORE_CHANGES("§cYour pet was revoked before the modifications could take place."),
    NOT_MOUNTABLE("§cThis pet has no mounting point."),
    ALREADY_MOUNTING("§cYou are already riding something. Please dismount before you attempt again."),
    NOT_MOUNTABLE_HERE("§cYou can't ride a pet in this area."),
    CANT_MOUNT_PET_YET("§cYou do not have the permission to ride that pet."),
    CANT_FOLLOW_HERE("§cYour pet can't follow you in this area."),
    TYPE_NAME_IN_CHAT("§aWrite down in the chat the name of your pet."),
    IF_WISH_TO_REMOVE_NAME("§aIf you wish to remove it, write §c%tag%§a in the chat."),
    NICKNAME_CHANGED_SUCCESSFULY("§aNickname successfully changed !"),
    NICKNAME_NOT_CHANGED("§cNickname could not be changed due to it being an empty string. Please try again."),
    TAG_TO_REMOVE_NAME("None"),
    ALREADY_INSIDE_VEHICULE("§7You're already mounting something. Please dismount your current mount to use this feature."),
    PET_DOESNT_EXIST("§cThis pet doesn't exist. Please check the id."),
    PLAYER_NOT_CONNECTED("§cThe player §6%player%§c isn't connected."),
    BLACKLISTED_WORD("§cRename operation has been cancelled. The word %word% is not allowed in a pet name."),
    NO_ACTIVE_PET("§cYou have no active pet."),
    SPECIFY_PET("§cYou have multiple active pets. Please specify which one: §e%pets%"),
    SIGNAL_STICK_GIVEN("§aYou've received an order stick. Right click to cast an order, left click to switch orders."),
    SIGNAL_STICK_SIGNAL("§6Active order : §e%signal%"),
    LOOP_SPAWN("§cYour pet was revoked because it seems to struggle with numerous teleportations."),
    REQUIRES_ITEM_IN_HAND("§cYou must holding an item in your hand it update it in the config."),
    ITEM_UPDATED("§aItem updated successful with the key : §e%key%"),
    ITEM_DOESNT_EXIST("§aThe item with the key §e%key%§c doesn't exist. If you want to add it you can use the §eadd§c argument instead."),
    KEY_DOESNT_EXIST("§cThe specified key is not registered."),
    KEY_REMOVED("§aThe key item was removed succesfully."),
    KEY_ALREADY_EXISTS("§cThis key is already registered. Use it to replace the current item."),
    KEY_ADDED("§aKey added successfully with the corresponding item."),
    KEY_LIST("§aAvailable keys :"),

    RELOAD_SUCCESS("§aReloaded successfully."),
    HOW_MANY_PETS_LOADED("§a%numberofpets% were registered successfully"),

    REQUIRES_MODELENGINE("§cThis plugin requires ModelEngine R4.0.6 or BetterModel v2.0.1. It seems that this requirement is not satisfied."),

    USAGE("§cThis command doesn't exist. \n§7Check out the wiki: §nhttps://mcpets.gitbook.io/mcpets/tutorials/plugin-features/commands"),
    NO_PERM("§cYou're not allowed to use this command."),
    BLACKLISTED_WORLD("§cMCPets is disabled in this world."),

    CATEGORY_MENU_TITLE("§0☀ §4Pets §8- Pick a category §0☀"),
    CATEGORY_DOESNT_EXIST("§cThis category does not exist."),

    PET_INVENTORY_TITLE("&f:offset_-64: :pets_gui3:"),
    PET_EQUIPMENT_TITLE("&f:offset_-64: :pets_gui_inventory:"),

    PET_INVENTORY_COULDNOT_OPEN("§cThis inventory can not be opened as it may not exist."),

    PET_SKINS_TITLE("§0☀ §4%pet% §8- §0Skins §0☀§"),

    SKIN_COULD_NOT_APPLY("§cThe skin could not be applied to the pet."),
    SKIN_APPLIED("§aSkin changed successfully !"),

    GLOBAL_RESPAWN_TIMER_RUNNING("§cThis pet could not be spawned. You need to wait %timeLeft%s/%cooldown%s."),
    RESPAWN_TIMER_RUNNING("§cThis pet could not be spawned. It's still recovering from its wounds. You need to wait %timeLeft%s/%cooldown%s."),
    REVOKE_TIMER_RUNNING("§cThis pet could not be spawned. It's still recovering from its wounds. You need to wait %timeLeft%s/%cooldown%s."),

    PLAYER_OR_PET_DOESNT_EXIST("§cThis pet doesn't exist, or this player has never played on your server."),
    STATS_CLEARED("§aAll stats have been cleared successfully !"),
    STATS_CLEARED_FOR_PET_FOR_PLAYER("§aAll stats have been cleared successfully for the pet %petId% for the player %player%."),
    STATS_CLEARED_FOR_PET("§aAll stats have been cleared successfully for the pet %petId%"),

    PET_TAMING_PROGRESS("§7Taming progress §a%progress%% §7- %progressbar%"),
    PET_TAMING_SUCCESS("§aChúc mừng! Bạn đã thuần phục thành công %petName%§a!"),
    PET_TAMING_EGG_SUCCESS("§aBạn đã sở hữu %petName%§a! Thuần phục thành công nhận được §e1x Trứng Thú Cưng §ađể giao dịch!"),
    PET_TAMING_EGG_FAILED("§cBạn đã sở hữu %petName%§c! Thú hoang dã rời đi và không để lại trứng."),
    PET_COULD_NOT_EVOLVE("§7Your pet could not evolve because §cyou already own the evolution§7."),
    PETFOOD_DOESNT_EXIST("§cThis pet food doesn't exist."),
    PETUNLOCK_NOPERM("§cYou are not allowed to use this item to unlock the pet."),
    PETUNLOCKED("§aYou've unlocked the pet %petName%, congratulations !"),
    PETUNLOCKED_ALREADY("§cYou already own the pet §6%petName%§c."),

    PET_ALREADY_TAMED("§cThis pet is already tamed."),
    PET_DOESNT_EAT("§cThis pet can not eat that food."),
    PET_FOOD_ON_COOLDOWN("§cThe pet won't eat this food for another %timeleft% seconds"),

    INVALID_EQUIPMENT_TYPE("§cÔ này chỉ nhận trang bị MMOItem loại %type%!"),
    INVALID_EQUIPMENT_LEVEL("§cLinh thú của bạn cần đạt Cấp %level% để trang bị vật phẩm này!"),
    PET_REQUIRED_PLAYER_LEVEL("§cCấp độ người chơi quá thấp! Yêu cầu Cấp %req_level% để nâng cấp Linh Thú lên %next_level%!"),
    PET_BAG_HAS_ITEMS("§cRương linh thú vẫn còn vật phẩm bên trong! Vui lòng lấy hết tất cả vật phẩm ra khỏi rương trước khi tháo hoặc thay đổi Túi Linh Thú (Bag)."),
    PET_BAG_REQUIRED_FOR_INVENTORY("§cBạn cần trang bị Túi Linh Thú (Bag) cho linh thú trước khi mở rương!"),

    PET_STATUS_ALIVE("§aAvailable"),
    PET_STATUS_REVOKED("§cUnavailable §7(%timeleft%s left)"),
    PET_STATUS_DEAD("§cDead §7(%timeleft%s left)"),

    PET_STATS("§6✦ Thông Tin Thú Cưng ✦" +
            "\n§7Trạng thái: %status%" +
            "\n§6Cấp độ: §eLv.%level%/%max_level% §7- §6%levelname%" +
            "\n§eĐánh giá phẩm chất: %overall_rating%" +
            "\n " +
            "\n§7• Máu: §f%health%§7/§a%maxhealth% §c❤ %health_rating%§r§7§o(Cơ bản: %base_maxhealth%)" +
            "\n§7• Hồi máu: §a%regeneration% §7❤/s %regeneration_rating%§r§7§o(Cơ bản: %base_regeneration%)" +
            "\n§7• Tăng sát thương: §c%damagemodifier%% %damage_rating%§r§7§o(Cơ bản: %base_damagemodifier%%)" +
            "\n§7• Kháng sát thương: §b%resistancemodifier%% %resistance_rating%§r§7§o(Cơ bản: %base_resistancemodifier%%)" +
            "\n§7• Sức mạnh: §e%power%% %power_rating%§r§7§o(Cơ bản: %base_power%%)" +
            "\n " +
            "\n§7Kinh nghiệm: §a%experience%/%threshold% xp" +
            "\n%progressbar%"),

    PET_STATS_EVOLUTION_ALREADY_OWNED("§cEvolution already owned."),
    PET_STATS_MAX_LEVEL("§7Maximum level reached."),
    MAX_ACTIVE_PETS_REACHED("§cYou have reached the maximum number of active pets!"),
    PET_REPLACED_BY_NEW("§e%oldpet% has been replaced by %newpet%!"),
    DEBUGGER_JOINING("§aDebugger is enabled. You are now listening to it."),
    DEBUGGER_LEAVE("§aDebugger is §7disabled§a. You will not be listening to it anymore.");

    private String message;

    Language(String message) {
        this.message = message;
    }

    public void reload() {
        if (LanguageConfig.getInstance().getMap().containsKey(name().toLowerCase())) {
            message = LanguageConfig.getInstance().getMap().get(name().toLowerCase());
        }
    }

    public String getMessage() {
        String m = message;

        m = Utils.applyPlaceholders(null, m);
        return m;
    }

    public String getMessagePAPI() {
        String m = message;

        m = Utils.applyPlaceholders(null, m);
        return m;
    }

    public Component getComponent() {
        return Utils.toComponent(getMessage());
    }

    public Component getComponentWithPrefix() {
        return Utils.toComponentWithPrefix(getMessage());
    }

    public void sendMessage(Player p) {
        if (message.isEmpty()) return;
        dispatchMessage(p, getMessage());
    }

    public void sendMessage(CommandSender sender) {
        if (message.isEmpty()) return;
        dispatchMessage(sender, getMessage());
    }

    public void sendMessageFormatted(CommandSender sender, FormatArg... args) {
        if (message.isEmpty()) return;
        dispatchMessage(sender, getMessageFormatted(args));
    }

    private void dispatchMessage(CommandSender sender, String rawText) {
        if (sender == null || rawText == null || rawText.isEmpty()) return;

        rawText = rawText.replace("\\n", "\n");

        if (!(sender instanceof Player)) {
            String cleaned = stripPrefixTags(rawText);
            sender.sendMessage(Utils.toComponentWithPrefix(cleaned));
            return;
        }

        Player p = (Player) sender;
        String trimmed = rawText.trim();
        String upper = trimmed.toUpperCase(Locale.ROOT);

        if (upper.startsWith("[TOAST]") || upper.startsWith("[TOAST_GOAL]")) {
            String content = stripTag(trimmed, upper.startsWith("[TOAST]") ? "[TOAST]" : "[TOAST_GOAL]");
            sendToast(p, content, ToastUtils.FrameType.GOAL, Material.BONE);
        } else if (upper.startsWith("[TOAST_TASK]")) {
            String content = stripTag(trimmed, "[TOAST_TASK]");
            sendToast(p, content, ToastUtils.FrameType.TASK, Material.BONE);
        } else if (upper.startsWith("[TOAST_CHALLENGE]")) {
            String content = stripTag(trimmed, "[TOAST_CHALLENGE]");
            sendToast(p, content, ToastUtils.FrameType.CHALLENGE, Material.BONE);
        } else if (upper.startsWith("[ACTIONBAR]")) {
            String content = stripTag(trimmed, "[ACTIONBAR]");
            p.sendActionBar(Utils.toComponent(content.replace("\n", " ")));
        } else if (upper.startsWith("[TITLE]")) {
            String content = stripTag(trimmed, "[TITLE]");
            sendTitle(p, content);
        } else if (upper.startsWith("[CHAT]")) {
            String content = stripTag(trimmed, "[CHAT]");
            p.sendMessage(Utils.toComponentWithPrefix(content));
        } else {
            p.sendMessage(Utils.toComponentWithPrefix(rawText));
        }
    }

    private static String stripTag(String text, String tag) {
        return text.substring(tag.length()).trim();
    }

    private static String stripPrefixTags(String text) {
        return text.replaceFirst("^\\[(TOAST|TOAST_TASK|TOAST_GOAL|TOAST_CHALLENGE|ACTIONBAR|TITLE|CHAT)\\]\\s*", "");
    }

    private static void sendToast(Player p, String content, ToastUtils.FrameType frame, Material icon) {
        String cleanMessage = content.replace("\\n", " ").replace("\n", " ").trim();
        ToastUtils.sendToast(p, cleanMessage, "", icon, frame);
    }

    private static void sendTitle(Player p, String content) {
        Title.Times times = Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(2000), Duration.ofMillis(500));
        String[] cut = content.split("\n", 2);
        if (cut.length == 2) {
            p.showTitle(Title.title(Utils.toComponent(cut[0]), Utils.toComponent(cut[1]), times));
        } else {
            p.showTitle(Title.title(Utils.toComponent(content), Component.empty(), times));
        }
    }

    public String getMessageFormatted(FormatArg... args) {
        String toSend = getMessage();
        for (FormatArg arg : args) {
            toSend = arg.applyToString(toSend);
        }

        return toSend;
    }

    public Component getComponentFormatted(FormatArg... args) {
        return Utils.toComponent(getMessageFormatted(args));
    }

}
