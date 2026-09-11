package fr.nocsy.mcpets.mythicmobs.mechanics;

import java.util.Optional;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;

import fr.nocsy.mcpets.MCPets;
import fr.nocsy.mcpets.data.Pet;

import io.lumine.mythic.api.skills.placeholders.PlaceholderString;
import io.lumine.mythic.core.mobs.ActiveMob;
import io.lumine.mythic.api.skills.SkillResult;
import io.lumine.mythic.api.skills.SkillMetadata;
import io.lumine.mythic.core.skills.SkillMechanic;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.api.config.MythicLineConfig;
import io.lumine.mythic.api.skills.ITargetedEntitySkill;
import io.lumine.mythic.core.utils.annotations.MythicMechanic;
import io.lumine.mythic.bukkit.events.MythicMechanicLoadEvent;

import io.lumine.mythic.api.skills.INoTargetSkill;

@MythicMechanic(
        name = "setLivingPet"
)
public class SetLivingPetMechanic extends SkillMechanic implements ITargetedEntitySkill, INoTargetSkill {

    private final PlaceholderString petId;
    private final boolean followOnTame;
    private final double tamingProgress;

    public SetLivingPetMechanic(MythicMechanicLoadEvent event) {
        super(event.getContainer().getManager(), event.getContainer().getFile(), event.getConfig().getLine(), event.getConfig());

        MythicLineConfig config = event.getConfig();

        petId = config.getPlaceholderString(new String[]{"id"}, "");
        followOnTame = config.getBoolean(new String[]{"followOnTame", "foT"}, true);
        tamingProgress = config.getDouble(new String[]{"tamingProgress", "tP"}, 0.0D);
    }

    @Override
    public SkillResult cast(SkillMetadata data) {
        return castAtEntity(data, data.getCaster() != null ? data.getCaster().getEntity() : null);
    }

    @Override
    public SkillResult castAtEntity(SkillMetadata data, AbstractEntity target) {
        AbstractEntity entity = target != null ? target : (data.getCaster() != null ? data.getCaster().getEntity() : null);

        Entity bukkitEnt = entity != null ? entity.getBukkitEntity() : null;
        if (bukkitEnt == null && data.getCaster() != null && data.getCaster().getEntity() != null) {
            entity = data.getCaster().getEntity();
            bukkitEnt = entity.getBukkitEntity();
        }
        if (bukkitEnt == null) {
            return SkillResult.CONDITION_FAILED;
        }

        String resolvedPetId = null;
        if (petId != null) {
            resolvedPetId = petId.get(data, target);
        }
        if (resolvedPetId != null) {
            resolvedPetId = resolvedPetId.replace("\"", "").replace("'", "").trim();
        }
        if ((resolvedPetId == null || resolvedPetId.trim().isEmpty() || resolvedPetId.startsWith("<skill.")) && data.getParameters() != null) {
            resolvedPetId = data.getParameters().get("pet");
            if (resolvedPetId == null) {
                resolvedPetId = data.getParameters().get("id");
            }
        }
        if (resolvedPetId != null) {
            resolvedPetId = resolvedPetId.replace("\"", "").replace("'", "").trim();
        }

        if (resolvedPetId == null || resolvedPetId.isEmpty()) {
            return SkillResult.CONDITION_FAILED;
        }

        Pet template = Pet.getFromId(resolvedPetId);
        if (template == null) {
            return SkillResult.CONDITION_FAILED;
        }

        Pet pet = template.copy();
        pet.setOwner(null);
        pet.setDefaultTamingValue(tamingProgress);
        pet.setFollowOwner(followOnTame);

        bukkitEnt.addScoreboardTag("tamable");
        bukkitEnt.setMetadata("AlmPet", new org.bukkit.metadata.FixedMetadataValue(MCPets.getInstance(), pet));

        final java.util.UUID entityUUID = bukkitEnt.getUniqueId();
        Runnable bindTask = () -> {
            Optional<ActiveMob> activeMob = MCPets.getMythicMobs().getMobManager().getActiveMob(entityUUID);
            if (activeMob.isPresent()) {
                ActiveMob mob = activeMob.get();
                pet.setActiveMob(mob);
                if (mob.getEntity() != null && mob.getEntity().getBukkitEntity() != null) {
                    mob.getEntity().getBukkitEntity().addScoreboardTag("tamable");
                }
            }
        };

        if (Bukkit.isPrimaryThread()) {
            bindTask.run();
        } else {
            Bukkit.getScheduler().runTask(MCPets.getInstance(), bindTask);
        }
        Bukkit.getScheduler().runTaskLater(MCPets.getInstance(), bindTask, 1L);

        return SkillResult.SUCCESS;
    }

}
