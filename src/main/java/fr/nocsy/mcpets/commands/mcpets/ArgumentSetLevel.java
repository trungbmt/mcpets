package fr.nocsy.mcpets.commands.mcpets;

import fr.nocsy.mcpets.PPermission;
import fr.nocsy.mcpets.commands.AArgument;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.FormatArg;
import fr.nocsy.mcpets.data.config.GlobalConfig;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.livingpets.PetStats;
import fr.nocsy.mcpets.data.sql.Databases;
import fr.nocsy.mcpets.data.sql.PlayerData;
import fr.nocsy.mcpets.data.sql.PlayerDataNoDatabase;
import fr.nocsy.mcpets.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class ArgumentSetLevel extends AArgument {

    public ArgumentSetLevel(CommandSender sender, String[] args) {
        super("setlevel", new int[]{3, 4}, sender, args, "/mcpets setlevel <player> <petId> <level>");
    }

    @Override
    public boolean additionalConditions() {
        return sender.hasPermission(PPermission.ADMIN.getPermission());
    }

    @Override
    public void commandEffect() {
        String playerName;
        String petId;
        int level;

        if (args.length == 3) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(Utils.toComponentWithPrefix("§cUsage từ console: /mcpets setlevel <player> <petId> <level>"));
                return;
            }
            playerName = sender.getName();
            petId = args[1];
            try {
                level = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                sender.sendMessage(Utils.toComponentWithPrefix("§cCấp độ phải là một số nguyên: " + args[2]));
                return;
            }
        } else if (args.length == 4) {
            playerName = args[1];
            petId = args[2];
            try {
                level = Integer.parseInt(args[3]);
            } catch (NumberFormatException e) {
                sender.sendMessage(Utils.toComponentWithPrefix("§cCấp độ phải là một số nguyên: " + args[3]));
                return;
            }
        } else {
            sender.sendMessage(Utils.toComponentWithPrefix("§cUsage: /mcpets setlevel <player> <petId> <level>"));
            return;
        }

        if (level < 1) {
            sender.sendMessage(Utils.toComponentWithPrefix("§cCấp độ tối thiểu là 1."));
            return;
        }

        Pet template = Pet.getFromId(petId);
        if (template == null) {
            Language.PET_DOESNT_EXIST.sendMessage(sender);
            return;
        }

        Player target = Bukkit.getPlayer(playerName);
        UUID targetUUID = null;
        String displayName = playerName;

        if (target != null) {
            targetUUID = target.getUniqueId();
            displayName = target.getName();
        } else {
            OfflinePlayer offlineTarget = Bukkit.getOfflinePlayer(playerName);
            if (offlineTarget != null && (offlineTarget.hasPlayedBefore() || offlineTarget.isOnline())) {
                targetUUID = offlineTarget.getUniqueId();
                if (offlineTarget.getName() != null) displayName = offlineTarget.getName();
            }
        }

        if (targetUUID == null) {
            Language.PLAYER_NOT_CONNECTED.sendMessageFormatted(sender, new FormatArg("%player%", playerName));
            return;
        }

        PetStats stats = PetStats.get(template.getId(), targetUUID);
        if (stats == null) {
            if (GlobalConfig.getInstance().isDatabaseSupport()) {
                Databases.loadData(targetUUID);
            } else {
                PlayerDataNoDatabase.get(targetUUID).reload();
            }
            stats = PetStats.get(template.getId(), targetUUID);
        }

        if (stats == null) {
            Pet pet = template.copy();
            pet.setOwner(targetUUID);
            stats = new PetStats(pet, 0, pet.getPhase(1).getMinHealth(), 1);
            PetStats.register(stats);
        }

        int maxLevel = template.getMaxLevel();
        if (level > maxLevel) {
            level = maxLevel;
        }

        stats.setLevel(level);

        // Ensure pet is unlocked for player
        PlayerData pd = PlayerData.get(targetUUID);
        if (pd != null) {
            pd.unlockPet(template.getId());
            pd.save();
        }
        Utils.givePermission(targetUUID, template.getPermission());

        // Visual refresh if currently active
        java.util.List<Pet> activeList = Pet.getActivePetsForOwner(targetUUID);
        if (activeList != null && !activeList.isEmpty()) {
            for (Pet activePet : new java.util.ArrayList<>(activeList)) {
                if (activePet != null && activePet.getId().equalsIgnoreCase(template.getId()) && activePet.isStillHere() && activePet.getActiveMob() != null) {
                    org.bukkit.Location loc = activePet.getActiveMob().getEntity().getBukkitEntity().getLocation().clone();
                    activePet.setRecurrent_spawn(false);
                    activePet.despawn(fr.nocsy.mcpets.data.PetDespawnReason.RELOAD);
                    activePet.setRecurrent_spawn(false);
                    activePet.spawn(loc, false);
                }
            }
        }

        String petDisplayName = template.getIcon() != null && template.getIcon().hasItemMeta() && template.getIcon().getItemMeta().hasDisplayName()
                ? template.getIcon().getItemMeta().getDisplayName()
                : template.getId();

        sender.sendMessage(Utils.toComponentWithPrefix("§aĐã đặt cấp độ thú cưng " + petDisplayName + " §acủa §e" + displayName + " §athành §6Lv." + level));
        if (target != null && target.isOnline() && !target.equals(sender)) {
            target.sendMessage(Utils.toComponentWithPrefix("§aThú cưng " + petDisplayName + " §acủa bạn đã được đặt thành §6Lv." + level));
        }
    }
}
