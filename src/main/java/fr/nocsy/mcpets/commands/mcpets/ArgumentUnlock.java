package fr.nocsy.mcpets.commands.mcpets;

import fr.nocsy.mcpets.PPermission;
import fr.nocsy.mcpets.commands.AArgument;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.FormatArg;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.sql.PlayerData;
import fr.nocsy.mcpets.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import org.bukkit.OfflinePlayer;
import java.util.UUID;

public class ArgumentUnlock extends AArgument {

    public ArgumentUnlock(CommandSender sender, String[] args) {
        super("unlock", new int[]{3}, sender, args, "/mcpets unlock <player> <petId>");
    }

    @Override
    public boolean additionalConditions() {
        return sender.hasPermission(PPermission.ADMIN.getPermission());
    }

    @Override
    public void commandEffect() {
        String playerName = args[1];
        String petId = args[2];

        Pet pet = Pet.getFromId(petId);
        if (pet == null) {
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

        PlayerData pd = PlayerData.get(targetUUID);
        if (pd != null) {
            pd.unlockPet(pet.getId());
            pd.save();
        }
        Utils.givePermission(targetUUID, pet.getPermission());

        String petName = pet.getIcon() != null && pet.getIcon().hasItemMeta() && pet.getIcon().getItemMeta().hasDisplayName()
                ? pet.getIcon().getItemMeta().getDisplayName()
                : pet.getId();

        sender.sendMessage(Utils.toComponentWithPrefix("§aĐã mở khóa thú cưng " + petName + " §acho §e" + displayName));
        if (target != null && target.isOnline()) {
            target.sendMessage(Utils.toComponentWithPrefix("§aBạn đã được mở khóa thú cưng " + petName + "§a!"));
        }
    }
}
