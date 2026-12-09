package com.placeholder.modid.elementalbg.domain;

import com.placeholder.modid.elementalbg.gate.GateStyle;
import com.placeholder.modid.elementalbg.spell.ElementNature;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * 0.26.0: client particles of a Domain (called from the entity's client tick, so this class must not touch client-only
 * types). Forming: motes stream from the wall to the caster. Open: a few of the element's particles drift on the wall
 * and inside (at most 4 a tick per Domain).
 */
final class DomainFx {
    private DomainFx() {
    }

    static void tick(DomainEntity d) {
        Level level = d.level();
        RandomSource r = level.random;
        ElementNature n = d.nature();
        float age = d.getAge(0.0F);
        double R = d.radius();
        if (age < DomainEntity.FORM) {
            for (int i = 0; i < 4; i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double b = Math.acos(r.nextDouble());
                double x = Math.cos(a) * Math.sin(b) * R;
                double z = Math.sin(a) * Math.sin(b) * R;
                double y = Math.cos(b) * R;
                level.addParticle(GateStyle.particle(n, r), d.getX() + x, d.getY() + y, d.getZ() + z,
                        -x * 0.06D, -y * 0.06D, -z * 0.06D);
            }
            return;
        }
        if (d.ticksLeft() <= 0) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rr = Math.sqrt(r.nextDouble()) * R;
            double x = d.getX() + Math.cos(a) * rr;
            double z = d.getZ() + Math.sin(a) * rr;
            double y = d.getY() + r.nextDouble() * Math.max(1.0D, Math.sqrt(Math.max(0.0D, R * R - rr * rr)));
            level.addParticle(GateStyle.particle(n, r), x, y, z, 0.0D, GateStyle.falls(n) ? -0.08D : 0.02D, 0.0D);
        }
    }
}
