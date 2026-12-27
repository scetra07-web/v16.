package de.carve;

import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

/** Dragon wings, antlers, flame halo, plane mount and floating coins. */
final class Cosmetics {
    private static void tri(Vec3 a, Vec3 b, Vec3 c, int color) { CarveVisuals.quad(a, b, c, a, color); }

    private static int argb(int alpha, int rgb) { return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF); }

    private static int theme(double offset, int alpha) { return Settings.wave(offset, alpha); }

    /** Glowing edge: wide soft line under a thin bright one. */
    private static void edge(Vec3 a, Vec3 b, double offset) {
        Gizmos.line(a, b, theme(offset, 60), 8.0f);
        Gizmos.line(a, b, theme(offset, 255), 3.0f);
        Gizmos.line(a, b, 0xC0FFFFFF, 1.0f);
    }

    static void render(Minecraft mc, float partial, long now) {
        if (mc.player == null) return;
        boolean visible = !mc.options.getCameraType().isFirstPerson() && !mc.player.isInvisible();
        if (!visible) return;
        double time = now / 1000.0;
        Vec3 pos = mc.player.getPosition(partial);
        double head = mc.player.isCrouching() ? 1.5 : 1.85;
        double yaw = Math.toRadians(mc.player.getPreciseBodyRotation(partial));
        Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw)), side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        double viewYaw = Math.toRadians(mc.player.getViewYRot(partial));
        Vec3 look = new Vec3(Math.cos(viewYaw), 0, Math.sin(viewYaw));

        if (Settings.on("Wings") && Settings.opt("Wings", "Style") == 1) wings(pos, head, back, side, time);
        if (Settings.on("Devil Horns") && Settings.opt("Devil Horns", "Style") == 2) antlers(pos, head, look);
        if (Settings.on("Halo") && Settings.opt("Halo", "Style") == 2) flame(pos, head, time);
        if (Settings.on("Plane Mount")) plane(pos, back, side);
        if (Settings.on("Coins")) {
            // to the right on your screen, also when the camera looks back at you
            double mirror = mc.options.getCameraType().isMirrored() ? -1 : 1;
            coins(pos, time, new Vec3(-Math.cos(viewYaw) * mirror, 0, -Math.sin(viewYaw) * mirror));
        }
    }

    /** Filled bat-like wings: an arm bone, four finger bones and a scalloped membrane between them. */
    private static void wings(Vec3 pos, double head, Vec3 back, Vec3 side, double time) {
        double size = Settings.opt("Wings", "Size");
        double flap = 0.28 + Math.sin(time * 3.2) * 0.22;
        // {sideways, up}: finger tips from the top one to the one next to the body
        double[][] tips = {{1.45, 0.42}, {1.28, -0.08}, {0.92, -0.38}, {0.50, -0.50}, {0.10, -0.42}};
        for (int dir = -1; dir <= 1; dir += 2) {
            final int d = dir;
            Vec3 root = pos.add(back.scale(0.18)).add(side.scale(d * 0.08)).add(0, head - 0.62, 0);
            java.util.function.BiFunction<Double, Double, Vec3> at = (x, y) -> root.add(side.scale(d * x * size))
                    .add(back.scale(x * size * flap)).add(0, y * size, 0);
            Vec3 elbow = at.apply(0.55, 0.48);
            Vec3 last = at.apply(tips[0][0], tips[0][1]);
            edge(root, elbow, 0);
            edge(elbow, last, 0.4);
            for (int i = 1; i < tips.length; i++) {
                Vec3 tip = at.apply(tips[i][0], tips[i][1]);
                // the membrane sags inwards between two tips
                Vec3 sag = at.apply((tips[i - 1][0] + tips[i][0]) * 0.46, (tips[i - 1][1] + tips[i][1]) * 0.5 + 0.11);
                tri(elbow, last, sag, theme(i * 0.5, 120));
                tri(elbow, sag, tip, theme(i * 0.5 + 0.3, 100));
                edge(last, sag, i * 0.5);
                edge(sag, tip, i * 0.5);
                if (i < tips.length - 1) Gizmos.line(elbow, tip, theme(i * 0.5, 200), 2.0f);
                last = tip;
            }
            tri(elbow, last, root, theme(2.5, 110));
            edge(last, root, 2.5);
        }
    }

    /** Dark branched horns. */
    private static void antlers(Vec3 pos, double head, Vec3 side) {
        double[][] main = {{0.20, 0.00}, {0.33, 0.10}, {0.40, 0.24}, {0.37, 0.38}, {0.29, 0.47}};
        for (int d = -1; d <= 1; d += 2) {
            Vec3 last = null;
            for (int i = 0; i < main.length; i++) {
                Vec3 p = pos.add(side.scale(d * main[i][0])).add(0, head + main[i][1], 0);
                if (last != null) {
                    Gizmos.line(last, p, theme(i * 0.3, 90), 14f - i * 2f);
                    Gizmos.line(last, p, 0xFF15101C, 9f - i * 1.5f);
                }
                if (i > 0 && i < main.length - 1) {
                    Vec3 spur = p.add(side.scale(d * 0.09)).add(0, 0.05, 0);
                    Gizmos.line(p, spur, 0xFF15101C, 4.0f);
                }
                last = p;
            }
        }
    }

    /** A ring above the head with a tall flickering flame. */
    private static void flame(Vec3 pos, double head, double time) {
        Vec3 c = pos.add(0, head + 0.2, 0);
        CarveVisuals.glowRing(c, 0.27 * Settings.opt("Halo", "Size"), 0, 255);
        for (int layer = 0; layer < 3; layer++) {
            double radius = 0.17 - layer * 0.05, tall = (0.75 - layer * 0.17) * Settings.opt("Halo", "Height");
            int color = argb(70 + layer * 70, layer == 0 ? 0xFF7A18 : layer == 1 ? 0xFFC23C : 0xFFF4C2);
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8, b = a + Math.PI / 8;
                double sway = Math.sin(time * 7 + layer) * 0.035;
                Vec3 p = c.add(Math.cos(a) * radius, 0.02, Math.sin(a) * radius);
                Vec3 q = c.add(Math.cos(b) * radius, 0.02, Math.sin(b) * radius);
                Vec3 tip = c.add(sway, tall * (0.9 + 0.1 * Math.sin(time * 11 + i)), sway * 0.6);
                tri(p, q, tip, color);
            }
        }
    }

    private static void plane(Vec3 pos, Vec3 back, Vec3 side) {
        Vec3 forward = back.scale(-1), c = pos.add(0, 0.55, 0);
        int parts = 12;
        // {along the body, radius}
        double[][] hull = {{-1.35, 0.05}, {-1.0, 0.17}, {-0.4, 0.26}, {0.6, 0.26}, {1.0, 0.19}, {1.25, 0.03}};
        for (int s = 1; s < hull.length; s++) {
            for (int i = 0; i < parts; i++) {
                double a = i * Math.PI * 2 / parts, b = (i + 1) * Math.PI * 2 / parts;
                int gray = (int) (185 + 60 * Math.sin((a + b) / 2));
                CarveVisuals.quad(ring(c, forward, side, hull[s - 1], a), ring(c, forward, side, hull[s - 1], b),
                        ring(c, forward, side, hull[s], b), ring(c, forward, side, hull[s], a),
                        0xFF000000 | gray << 16 | gray << 8 | gray);
            }
        }
        for (int d = -1; d <= 1; d += 2) {
            Vec3 w = side.scale(d);
            CarveVisuals.quad(c.add(forward.scale(0.35)).add(w.scale(0.2)), c.add(forward.scale(-0.3)).add(w.scale(1.5)),
                    c.add(forward.scale(-0.55)).add(w.scale(1.5)), c.add(forward.scale(-0.3)).add(w.scale(0.2)), 0xFFC9CDD4);
            CarveVisuals.quad(c.add(forward.scale(-0.9)).add(w.scale(0.1)), c.add(forward.scale(-1.2)).add(w.scale(0.65)),
                    c.add(forward.scale(-1.35)).add(w.scale(0.65)), c.add(forward.scale(-1.2)).add(w.scale(0.1)), 0xFFB4B9C2);
            Vec3 engine = c.add(w.scale(0.65)).add(forward.scale(-0.1)).add(0, -0.14, 0);
            Gizmos.line(engine, engine.add(forward.scale(0.3)), 0xFF6B7078, 14.0f);
            Gizmos.line(engine, engine.add(forward.scale(-0.3)), theme(d, 150), 6.0f);
        }
        CarveVisuals.quad(c.add(forward.scale(-0.85)).add(0, 0.1, 0), c.add(forward.scale(-1.25)).add(0, 0.7, 0),
                c.add(forward.scale(-1.42)).add(0, 0.7, 0), c.add(forward.scale(-1.3)).add(0, 0.1, 0), theme(1, 255));
    }

    private static Vec3 ring(Vec3 c, Vec3 forward, Vec3 side, double[] part, double a) {
        return c.add(forward.scale(part[0])).add(side.scale(Math.cos(a) * part[1])).add(0, Math.sin(a) * part[1], 0);
    }

    /** Three spinning coins with the currency signs of Bitcoin, Solana and Litecoin. */
    private static void coins(Vec3 pos, double time, Vec3 screenRight) {
        int[] tones = {0xF7931A, 0x15161C, 0x345D9D};
        for (int k = 0; k < 3; k++) {
            double a = time * 0.8 + k * Math.PI * 2 / 3;
            Vec3 c = pos.add(Math.cos(a) * 1.35, 1.1 + Math.sin(time * 2 + k) * 0.15, Math.sin(a) * 1.35);
            // swings instead of turning fully, so the sign stays readable
            double swing = Math.atan2(screenRight.z(), screenRight.x()) + Math.sin(time * 1.7 + k) * 0.8;
            Vec3 across = new Vec3(Math.cos(swing), 0, Math.sin(swing)), up = new Vec3(0, 1, 0);
            for (int i = 0; i < 24; i++) {
                double p = i * Math.PI / 12, q = p + Math.PI / 12;
                Vec3 m = c.add(across.scale(Math.cos(p) * 0.23)).add(up.scale(Math.sin(p) * 0.23));
                Vec3 n = c.add(across.scale(Math.cos(q) * 0.23)).add(up.scale(Math.sin(q) * 0.23));
                tri(c, m, n, argb(245, tones[k]));
                Gizmos.line(m, n, 0xFFFFE7B0, 2.0f);
            }
            // a little in front of the coin, so the sign never flickers into it
            c = c.add(new Vec3(-screenRight.z(), 0, screenRight.x()).scale(0.02));
            if (k == 0) {
                // the sign: a B with two ticks above and below
                sign(c, across, -0.07, -0.11, -0.07, 0.11, 0.03, 0.11, 0.07, 0.07, 0.03, 0.01, -0.07, 0.01);
                sign(c, across, 0.03, 0.01, 0.08, -0.05, 0.04, -0.11, -0.07, -0.11);
                for (double x : new double[]{-0.04, 0.02}) {
                    sign(c, across, x, 0.11, x, 0.15);
                    sign(c, across, x, -0.11, x, -0.15);
                }
                sign(c, across, -0.10, 0.11, -0.07, 0.11);
                sign(c, across, -0.10, -0.11, -0.07, -0.11);
            } else if (k == 1) {
                // two rings, the sign for SOL
                circle(c, across, 0.13);
                circle(c, across, 0.055);
            } else {
                // an L with a stroke through it
                sign(c, across, -0.02, 0.14, -0.07, -0.11, 0.09, -0.11);
                sign(c, across, -0.11, -0.03, 0.04, 0.04);
            }
        }
    }

    /** A line through the given x, y pairs on the face of a coin. */
    private static void sign(Vec3 c, Vec3 across, double... xy) {
        for (int i = 2; i < xy.length; i += 2) {
            Gizmos.line(c.add(across.scale(xy[i - 2])).add(0, xy[i - 1], 0), c.add(across.scale(xy[i])).add(0, xy[i + 1], 0),
                    0xFFFFFFFF, 4.0f);
        }
    }

    private static void circle(Vec3 c, Vec3 across, double r) {
        for (int i = 0; i < 20; i++) {
            double p = i * Math.PI / 10, q = p + Math.PI / 10;
            sign(c, across, Math.cos(p) * r, Math.sin(p) * r, Math.cos(q) * r, Math.sin(q) * r);
        }
    }
}
