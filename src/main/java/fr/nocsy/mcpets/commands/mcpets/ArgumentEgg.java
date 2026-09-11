package fr.nocsy.mcpets.commands.mcpets;

import fr.nocsy.mcpets.PPermission;
import fr.nocsy.mcpets.commands.AArgument;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.FormatArg;
import fr.nocsy.mcpets.data.config.Language;
import fr.nocsy.mcpets.data.livingpets.PetEggManager;
import fr.nocsy.mcpets.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;

public class ArgumentEgg extends AArgument {

    public ArgumentEgg(CommandSender sender, String[] args) {
        super("egg", new int[]{2, 3, 4}, sender, args, "/mcpets egg <petId> [player] [amount]");
    }

    @Override
    public boolean additionalConditions() {
        return sender.hasPermission(PPermission.ADMIN.getPermission());
    }

    @Override
    public void commandEffect() {
        String petId = args[1];
        Pet pet = Pet.getFromId(petId);
        if (pet == null) {
            Language.PET_DOESNT_EXIST.sendMessage(sender);
            return;
        }

        Player target = (sender instanceof Player) ? (Player) sender : null;
        if (args.length >= 3) {
            target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                Language.PLAYER_NOT_CONNECTED.sendMessageFormatted(sender, new FormatArg("%player%", args[2]));
                return;
            }
        }

        if (target == null) {
            sender.sendMessage("§cYou must specify a player when running from console: /mcpets egg <petId> <player>");
            return;
        }

        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Integer.parseInt(args[3]));
            } catch (NumberFormatException ignored) {}
        }

        ItemStack egg = PetEggManager.getEggItem(petId);
        if (egg == null) {
            sender.sendMessage("§cFailed to create pet egg for " + petId);
            return;
        }
        egg.setAmount(amount);

        final Player finalTarget = target;
        HashMap<Integer, ItemStack> leftover = finalTarget.getInventory().addItem(egg);
        if (!leftover.isEmpty()) {
            leftover.values().forEach(item -> finalTarget.getWorld().dropItemNaturally(finalTarget.getLocation(), item));
        }

        String petName = pet.getIcon() != null && pet.getIcon().hasItemMeta() && pet.getIcon().getItemMeta().hasDisplayName()
                ? pet.getIcon().getItemMeta().getDisplayName()
                : pet.getId();

        sender.sendMessage(Utils.toComponentWithPrefix("§aGave " + amount + "x Pet Egg (" + petName + "§a) to §e" + finalTarget.getName()));
        if (sender != finalTarget) {
            finalTarget.sendMessage(Utils.toComponentWithPrefix("§aBạn nhận được " + amount + "x Trứng Thú Cưng (" + petName + "§a)!"));
        }
    }
}
