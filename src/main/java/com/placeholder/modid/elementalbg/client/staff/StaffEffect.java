package com.placeholder.modid.elementalbg.client.staff;

import com.placeholder.modid.elementalbg.staff.StaffElement;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * Một hiệu ứng đang chạy phía client. Mọi hình học phức tạp (hệ trục vuông góc, đường gấp khúc của sét)
 * được tính sẵn trong constructor; mỗi frame chỉ nội suy theo tiến độ.
 */
@OnlyIn(Dist.CLIENT)
public class StaffEffect {
    private static final int LIGHTNING_SUBDIVISIONS = 6;

    public final StaffElement element;
    public final Vec3 origin;
    /** Hướng chính (đã chuẩn hóa) và 2 trục vuông góc u, v để dựng vòng tròn. */
    public final float dirX, dirY, dirZ;
    public final float uX, uY, uZ, vX, vY, vZ;
    public final Vec3[] points;
    public final int maxAge;
    public int age;

    /** Sét: đỉnh quad tính sẵn (tọa độ thế giới), mỗi đoạn 2 quad chéo = 8 đỉnh * 3 float. */
    public final float[] boltGlow;
    public final float[] boltCore;

    public StaffEffect(StaffElement element, Vec3 origin, Vec3 direction, Vec3[] points) {
        this.element = element;
        this.origin = origin;
        this.points = points;
        Vec3 d = direction.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : direction.normalize();
        this.dirX = (float) d.x;
        this.dirY = (float) d.y;
        this.dirZ = (float) d.z;
        Vec3 helper = Math.abs(d.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 u = d.cross(helper).normalize();
        Vec3 v = d.cross(u).normalize();
        this.uX = (float) u.x;
        this.uY = (float) u.y;
        this.uZ = (float) u.z;
        this.vX = (float) v.x;
        this.vY = (float) v.y;
        this.vZ = (float) v.z;
        this.maxAge = switch (element) {
            case FIRE -> 14;
            case ICE -> 22;
            case LIGHTNING -> 10;
            case EARTH -> 18;
        };
        if (element == StaffElement.LIGHTNING && points.length > 0) {
            List<Vec3> path = buildBoltPath(origin, points, RandomSource.create());
            this.boltGlow = buildBoltQuads(path, 0.16f);
            this.boltCore = buildBoltQuads(path, 0.045f);
        } else {
            this.boltGlow = new float[0];
            this.boltCore = new float[0];
        }
    }

    public boolean isExpired() {
        return age >= maxAge;
    }

    private static List<Vec3> buildBoltPath(Vec3 start, Vec3[] nodes, RandomSource random) {
        List<Vec3> path = new ArrayList<>();
        path.add(start);
        Vec3 from = start;
        for (Vec3 to : nodes) {
            double len = to.distanceTo(from);
            double jitter = Math.min(0.6, len * 0.08);
            for (int i = 1; i < LIGHTNING_SUBDIVISIONS; i++) {
                double t = (double) i / LIGHTNING_SUBDIVISIONS;
                Vec3 p = from.lerp(to, t).add(
                        (random.nextDouble() - 0.5) * 2 * jitter,
                        (random.nextDouble() - 0.5) * 2 * jitter,
                        (random.nextDouble() - 0.5) * 2 * jitter);
                path.add(p);
            }
            path.add(to);
            from = to;
        }
        return path;
    }

    private static float[] buildBoltQuads(List<Vec3> path, float halfWidth) {
        int segments = path.size() - 1;
        float[] out = new float[segments * 8 * 3];
        int k = 0;
        for (int i = 0; i < segments; i++) {
            Vec3 a = path.get(i);
            Vec3 b = path.get(i + 1);
            Vec3 s = b.subtract(a);
            if (s.lengthSqr() < 1.0E-8) {
                s = new Vec3(0, 1, 0);
            }
            s = s.normalize();
            Vec3 helper = Math.abs(s.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 p1 = s.cross(helper).normalize().scale(halfWidth);
            Vec3 p2 = s.cross(p1).normalize().scale(halfWidth);
            for (Vec3 p : new Vec3[]{p1, p2}) {
                k = put(out, k, a.subtract(p));
                k = put(out, k, a.add(p));
                k = put(out, k, b.add(p));
                k = put(out, k, b.subtract(p));
            }
        }
        return out;
    }

    private static int put(float[] arr, int k, Vec3 v) {
        arr[k] = (float) v.x;
        arr[k + 1] = (float) v.y;
        arr[k + 2] = (float) v.z;
        return k + 3;
    }
}
