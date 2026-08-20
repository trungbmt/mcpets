package fr.nocsy.mcpets.mythicmobs.placeholders;

import javax.annotation.Nullable;
import fr.nocsy.mcpets.data.Pet;
import fr.nocsy.mcpets.data.livingpets.PetEquipment;
import io.lumine.mythic.core.utils.annotations.MythicPlaceholder;
import io.lumine.mythic.core.skills.placeholders.PlaceholderContext;
import io.lumine.mythic.core.skills.placeholders.types.GenericPlaceholderTypes.DoublePlaceholder;

@MythicPlaceholder(placeholder = "pet.equipment_health", version = "5.9")
public class PetEquipmentHealthPlaceholder extends PetPlaceholder<Double> implements DoublePlaceholder {

    public PetEquipmentHealthPlaceholder(GenericPlaceholderArguments context) {
        super(context);
    }

    @Nullable
    @Override
    public Double applyWithMetaKeywords(PlaceholderContext context) {
        Pet pet = getPet(context);

        if (pet == null || pet.getOwner() == null) {
            return 0D;
        }

        PetEquipment equip = PetEquipment.get(pet.getOwner(), pet.getId());
        return equip.getTotalBonusHealth();
    }
}
