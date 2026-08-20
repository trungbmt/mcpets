package fr.nocsy.mcpets.listeners.compat;

import java.util.List;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.config.GlobalConfig;

import net.Indyuce.mmocore.api.event.PlayerExperienceGainEvent;
import net.Indyuce.mmocore.experience.EXPSource;

public class MMOCoreListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMMOCoreExpGain(PlayerExperienceGainEvent event) {
        double ratio = GlobalConfig.getInstance().getMmocoreExpShare();
        if (ratio <= 0) return;

        // Share EXP for main class exp (!hasProfession) or SOURCE (monster kill / mob exp)
        if (event.hasProfession() && event.getSource() != EXPSource.SOURCE) return;

        double expGained = event.getExperience();
        if (expGained <= 0) return;

        Player player = event.getPlayer();
        if (player == null) return;

        List<Pet> activePets = Pet.getActivePets().get(player.getUniqueId());
        if (activePets == null || activePets.isEmpty()) return;

        double petShareExp = expGained * ratio;
        for (Pet pet : activePets) {
            if (pet != null && pet.isStillHere() && pet.getPetStats() != null) {
                pet.getPetStats().addExperience(petShareExp, false);
            }
        }
    }

}
