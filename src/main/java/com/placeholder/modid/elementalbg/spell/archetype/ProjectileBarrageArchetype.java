package com.placeholder.modid.elementalbg.spell.archetype;

import com.placeholder.modid.elementalbg.entity.SpellProjectileEntity;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.spell.SpellContext;
import net.minecraft.world.phys.Vec3;

/**
 * PROJECTILE_BARRAGE: ORB (splash on impact), PIERCING_BOLT, BARRAGE (one wide volley entity),
 * HOMING_SWARM (one steering entity). Always exactly one server entity per cast.
 */
public class ProjectileBarrageArchetype implements ArchetypeExecutor {

    @Override
    public void execute(SpellContext ctx) {
        Vec3 look = ctx.look();
        Vec3 start = ctx.eye().add(look.scale(0.8D)).add(0.0D, -0.15D, 0.0D);
        SpellProjectileEntity projectile = new SpellProjectileEntity(ElementalBGRegistries.SPELL_PROJECTILE.get(), ctx.level());
        projectile.configure(ctx.caster(), ctx.spell(), ctx.damageMultiplier(), start, look);
        ctx.level().addFreshEntity(projectile);
    }
}
