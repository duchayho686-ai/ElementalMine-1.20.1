package com.placeholder.modid.elementalbg.client.fx;

import com.placeholder.modid.elementalbg.entity.SpellProjectileEntity;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import software.bernie.geckolib.animatable.GeoReplacedEntity;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Client-only GeckoLib stand-in that gives BEAST_CHARGE projectiles (Dragon Rampage, Phoenix Descent) an
 * animated 3D body. The projectile entity itself stays a plain server entity: GeckoLib's "replaced entity"
 * mechanism keeps one animation state per entity id inside this singleton, so nothing GeckoLib-related is
 * stored on the entity or sent over the network.
 */
@OnlyIn(Dist.CLIENT)
public final class BeastAnimatable implements GeoReplacedEntity {
    static final RawAnimation DRAGON_FLY = RawAnimation.begin().thenLoop("animation.ebg_dragon.fly");
    static final RawAnimation PHOENIX_FLY = RawAnimation.begin().thenLoop("animation.ebg_phoenix.fly");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public EntityType<?> getReplacingEntityType() {
        return ElementalBGRegistries.SPELL_PROJECTILE.get();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "fly", 0, state -> {
            boolean phoenix = state.getData(DataTickets.ENTITY) instanceof SpellProjectileEntity p
                    && BeastModel.isPhoenix(p);
            return state.setAndContinue(phoenix ? PHOENIX_FLY : DRAGON_FLY);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
