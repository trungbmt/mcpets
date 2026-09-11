package fr.nocsy.mcpets.mythicmobs.placeholders;

import javax.annotation.Nullable;

import fr.nocsy.mcpets.data.Pet;

import io.lumine.mythic.api.skills.SkillCaster;
import io.lumine.mythic.api.skills.SkillMetadata;
import io.lumine.mythic.core.utils.annotations.MythicPlaceholder;
import io.lumine.mythic.core.skills.placeholders.PlaceholderContext;
import io.lumine.mythic.core.skills.placeholders.types.GenericPlaceholderTypes.IntegerPlaceholder;

@MythicPlaceholder(placeholder = "pet.max.hp", version = "5.9")
public class PetMaxHealthPlaceholder extends PetPlaceholder<Integer> implements IntegerPlaceholder {

    public PetMaxHealthPlaceholder(GenericPlaceholderArguments context) {
        super(context);
    }

    @Nullable
    @Override
    public Integer applyWithMetaKeywords(PlaceholderContext context) {
        Pet pet = getPet(context);

        if (pet != null && pet.getPetStats() != null) {
            return (int) pet.getPetStats().getMaxHealth();
        }

        org.bukkit.entity.Entity entity = getBukkitEntity(context);
        if (entity instanceof org.bukkit.entity.LivingEntity living) {
            return (int) living.getMaxHealth();
        }

        return 0;
    }

}
