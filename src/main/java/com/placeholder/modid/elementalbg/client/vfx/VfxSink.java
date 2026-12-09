package com.placeholder.modid.elementalbg.client.vfx;

/**
 * Drawing target of the VFX painter. Everything is in world coordinates; the implementation
 * subtracts its own origin (camera or entity position). Colors are packed ARGB where the alpha
 * byte is the intensity: additive quads are premultiplied by it, alpha quads blend with it.
 *
 * Pure Java on purpose (no Minecraft classes), so the painter can also be rendered by the
 * offline preview tool.
 */
public interface VfxSink {

    /** Camera-facing square sprite of half-size {@code size}, rotated by {@code rotation} radians. */
    void sprite(int sprite, double x, double y, double z, float size, float rotation, int argb, boolean additive);

    /**
     * Square sprite on a fixed plane spanned by the unit axes u and v (half-size {@code size}).
     * Rotation is baked into u / v by the caller.
     */
    void plane(int sprite, double x, double y, double z, float ux, float uy, float uz, float vx, float vy, float vz,
               float size, int argb, boolean additive);

    /**
     * Camera-facing ribbon from A to B (width = full width). The sprite is stretched along A-B with
     * texture u from {@code u0} to {@code u1}; colors fade from {@code argbA} to {@code argbB}.
     */
    void beam(int sprite, double ax, double ay, double az, double bx, double by, double bz, float widthA, float widthB,
              int argbA, int argbB, boolean additive);

    /** Arbitrary quad (corners in order), used for 3D chunks. Uses the full sprite cell. */
    void quad(int sprite, double x0, double y0, double z0, double x1, double y1, double z1,
              double x2, double y2, double z2, double x3, double y3, double z3, int argb, boolean additive);

    /** Camera position (for distance-based level of detail). */
    double camX();

    double camY();

    double camZ();
}
