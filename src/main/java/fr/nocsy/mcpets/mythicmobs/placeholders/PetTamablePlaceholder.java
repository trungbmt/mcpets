package fr.nocsy.mcpets.mythicmobs.placeholders;

import javax.annotation.Nullable;
import fr.nocsy.mcpets.data.Pet;
import io.lumine.mythic.core.utils.annotations.MythicPlaceholder;
import io.lumine.mythic.core.skills.placeholders.PlaceholderContext;
import io.lumine.mythic.core.skills.placeholders.types.GenericPlaceholderTypes.StringPlaceholder;

@MythicPlaceholder(placeholder = "pet.istamable", version = "5.9")
public class PetTamablePlaceholder extends PetPlaceholder<String> implements StringPlaceholder {

    public PetTamablePlaceholder(GenericPlaceholderArguments context) {
        super(context);
    }

    @Nullable
    @Override
    public String applyWithMetaKeywords(PlaceholderContext context) {
        Pet pet = getPet(context);
        if (pet == null) {
            Object obj = getActivePetReflectively(context);
            if (obj instanceof Pet p) {
                pet = p;
            }
        }

        if (pet != null) {
            if (pet.getOwner() == null && pet.getTamingProgress() < 1.0) {
                return "true";
            }
            return "false";
        }

        org.bukkit.entity.Entity ent = getBukkitEntity(context);
        if (ent != null && ent.getScoreboardTags().contains("tamable")) {
            return "true";
        }

        return "false";
    }
}
