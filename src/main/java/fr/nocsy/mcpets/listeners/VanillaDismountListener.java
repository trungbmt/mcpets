package fr.nocsy.mcpets.listeners;

import fr.nocsy.mcpets.MCPets;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;

import java.util.UUID;

public class VanillaDismountListener implements Listener {

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onDismount(EntityDismountEvent e) {
		var entity = e.getEntity();
		if (!(entity instanceof final Player player))
			return;

		UUID petUUID = e.getDismounted().getUniqueId();
		MCPets.getModeler().handleVanillaDismount(petUUID, entity);

		// Post-dismount safety: rescue player if dismount dropped them 1 block into the ground
		Bukkit.getScheduler().runTask(MCPets.getInstance(), () -> {
			if (!player.isOnline() || player.isDead())
				return;

			Location loc = player.getLocation();
			Block feet = loc.getBlock();
			if (!feet.isPassable()) {
				for (int yOffset = 1; yOffset <= 3; yOffset++) {
					Location candidate = loc.clone().add(0, yOffset, 0);
					Block candFeet = candidate.getBlock();
					Block candHead = candidate.clone().add(0, 1, 0).getBlock();
					if (candFeet.isPassable() && candHead.isPassable()) {
						Location safe = loc.clone();
						safe.setY(candFeet.getY());
						player.teleport(safe);
						break;
					}
				}
			}
		});
	}
}
