package fr.nocsy.mcpets.mythicmobs.placeholders;

import fr.nocsy.mcpets.data.Pet;

import io.lumine.mythic.api.skills.SkillCaster;
import io.lumine.mythic.core.skills.placeholders.PlaceholderContext;
import io.lumine.mythic.core.skills.placeholders.types.GenericPlaceholder;

public abstract class PetPlaceholder<T> extends GenericPlaceholder<T> {

    public PetPlaceholder(GenericPlaceholderArguments context) {
        super(context);
    }

    protected Pet getPet(PlaceholderContext context) {
        SkillCaster caster = context.skillMetadata().getCaster();

        if (caster == null || caster.getEntity() == null) {
            return null;
        }

        return Pet.getFromEntity(caster.getEntity().getBukkitEntity());
    }

    protected Object getActivePetReflectively(PlaceholderContext context) {
        SkillCaster caster = context.skillMetadata().getCaster();
        if (caster == null || caster.getEntity() == null) return null;
        org.bukkit.entity.Entity entity = caster.getEntity().getBukkitEntity();

        try {
            org.bukkit.plugin.Plugin activePlugin = org.bukkit.Bukkit.getPluginManager().getPlugin("MCPets");
            if (activePlugin != null) {
                ClassLoader loader = activePlugin.getClass().getClassLoader();
                Class<?> petClass = Class.forName("fr.nocsy.mcpets.data.Pet", true, loader);
                java.lang.reflect.Method getFromEntityMethod = petClass.getMethod("getFromEntity", org.bukkit.entity.Entity.class);
                return getFromEntityMethod.invoke(null, entity);
            }
        } catch (Throwable ignored) {}
        return null;
    }

}
