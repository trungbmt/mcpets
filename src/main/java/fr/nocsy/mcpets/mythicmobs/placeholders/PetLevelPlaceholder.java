package fr.nocsy.mcpets.mythicmobs.placeholders;

import javax.annotation.Nullable;

import fr.nocsy.mcpets.data.Pet;

import io.lumine.mythic.core.utils.annotations.MythicPlaceholder;
import io.lumine.mythic.core.skills.placeholders.PlaceholderContext;
import io.lumine.mythic.core.skills.placeholders.types.GenericPlaceholderTypes.IntegerPlaceholder;

@MythicPlaceholder(placeholder = "pet.level", version = "5.9")
public class PetLevelPlaceholder extends PetPlaceholder<Integer> implements IntegerPlaceholder {

    public PetLevelPlaceholder(GenericPlaceholderArguments context) {
        super(context);
    }

    @Nullable
    @Override
    public Integer applyWithMetaKeywords(PlaceholderContext context) {
        Pet pet = getPet(context);

        if (pet != null && pet.getPetStats() != null) {
            return pet.getPetStats().getLevel();
        }

        Object activePetObj = getActivePetReflectively(context);
        if (activePetObj != null) {
            try {
                java.lang.reflect.Method getPetStats = activePetObj.getClass().getMethod("getPetStats");
                Object statsObj = getPetStats.invoke(activePetObj);
                if (statsObj != null) {
                    java.lang.reflect.Method getLevel = statsObj.getClass().getMethod("getLevel");
                    Object lvlObj = getLevel.invoke(statsObj);
                    if (lvlObj instanceof Integer lvl) {
                        return lvl;
                    }
                }
            } catch (Throwable ignored) {}
        }

        return 1;
    }

}
