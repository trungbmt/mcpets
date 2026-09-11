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

public class ArgumentLock extends AArgument {

    public ArgumentLock(CommandSender sender, String[] args) {
        super("lock", new int[]{3}, sender, args, "/mcpets lock <player> <petId>");
    }

    @Override
    public boolean additionalConditions() {
        return sender.hasPermission(PPermission.ADMIN.getPermission());
    }

    @Override
    public void commandEffect() {
        String playerName = args[1];
        String petId = args[2];

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            Language.PLAYER_NOT_CONNECTED.sendMessageFormatted(sender, new FormatArg("%player%", playerName));
            return;
        }

        Pet pet = Pet.getFromId(petId);
        if (pet == null) {
            Language.PET_DOESNT_EXIST.sendMessage(sender);
            return;
        }

        PlayerData pd = PlayerData.get(target.getUniqueId());
        if (pd != null) {
            pd.lockPet(pet.getId());
            pd.save();
        }
        Utils.removePermissionAsync(target.getUniqueId(), pet.getPermission());

        String petName = pet.getIcon() != null && pet.getIcon().hasItemMeta() && pet.getIcon().getItemMeta().hasDisplayName()
                ? pet.getIcon().getItemMeta().getDisplayName()
                : pet.getId();

        sender.sendMessage(Utils.toComponentWithPrefix("§cĐã khóa/thu hồi thú cưng " + petName + " §ccủa §e" + target.getName()));
        target.sendMessage(Utils.toComponentWithPrefix("§cThú cưng " + petName + " §ccủa bạn đã bị khóa."));
    }
}
