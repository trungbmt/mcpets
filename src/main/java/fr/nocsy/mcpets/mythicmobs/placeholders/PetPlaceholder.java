package fr.nocsy.mcpets.mythicmobs.placeholders;

import fr.nocsy.mcpets.data.Pet;
import io.lumine.mythic.api.adapters.AbstractEntity;
import io.lumine.mythic.api.skills.SkillCaster;
import io.lumine.mythic.core.skills.placeholders.PlaceholderContext;
import io.lumine.mythic.core.skills.placeholders.PlaceholderMeta;
import io.lumine.mythic.core.skills.placeholders.types.GenericPlaceholder;
import org.bukkit.entity.Entity;

public abstract class PetPlaceholder<T> extends GenericPlaceholder<T> {

    public PetPlaceholder(GenericPlaceholderArguments context) {
        super(context);
    }

    public static Entity getBukkitEntity(PlaceholderContext context) {
        if (context == null) return null;

        // 1. Direct entity on context
        if (context.entity() != null && context.entity().getBukkitEntity() != null) {
            return (Entity) context.entity().getBukkitEntity();
        }

        // 2. From PlaceholderMeta (Caster or Trigger)
        PlaceholderMeta meta = context.meta();
        if (meta != null) {
            try {
                SkillCaster caster = meta.getCaster();
                if (caster != null && caster.getEntity() != null && caster.getEntity().getBukkitEntity() != null) {
                    return (Entity) caster.getEntity().getBukkitEntity();
                }
            } catch (Throwable ignored) {}

            try {
                AbstractEntity trigger = meta.getTrigger();
                if (trigger != null && trigger.getBukkitEntity() != null) {
                    return (Entity) trigger.getBukkitEntity();
                }
            } catch (Throwable ignored) {}
        }

        // 3. Fallback to skillMetadata() if available
        try {
            if (context.getSkillMetadata().isPresent()) {
                SkillCaster caster = context.getSkillMetadata().get().getCaster();
                if (caster != null && caster.getEntity() != null && caster.getEntity().getBukkitEntity() != null) {
                    return (Entity) caster.getEntity().getBukkitEntity();
                }
            }
        } catch (Throwable ignored) {}

        return null;
    }

    protected Pet getPet(PlaceholderContext context) {
        Entity entity = getBukkitEntity(context);
        if (entity == null) return null;

        return Pet.getFromEntity(entity);
    }

    protected Object getActivePetReflectively(PlaceholderContext context) {
        Entity entity = getBukkitEntity(context);
        if (entity == null) return null;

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
