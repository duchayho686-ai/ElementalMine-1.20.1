package com.placeholder.modid.elementalbg.client.staff;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Bảng tra lượng giác tính sẵn 1 lần lúc nạp class; khi render chỉ đọc mảng, không gọi Math.sin/cos. */
@OnlyIn(Dist.CLIENT)
public final class FxMath {
    public static final int SEGMENTS = 32;
    public static final float[] COS = new float[SEGMENTS + 1];
    public static final float[] SIN = new float[SEGMENTS + 1];

    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            double a = (Math.PI * 2.0 * i) / SEGMENTS;
            COS[i] = (float) Math.cos(a);
            SIN[i] = (float) Math.sin(a);
        }
    }

    private FxMath() {}
}
