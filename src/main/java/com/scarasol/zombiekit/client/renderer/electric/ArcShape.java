package com.scarasol.zombiekit.client.renderer.electric;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

final class ArcShape {
    record Stroke(Vec3[] points, double width, double start, boolean branch) {}
    final List<Stroke> strokes = new ArrayList<>();

    ArcShape(long seed, double length) {
        RandomSource random = RandomSource.create(seed);
        int segments = Mth.clamp(Mth.ceil(length / 0.85), 2, 7);
        Vec3[] main = new Vec3[segments + 1];
        main[0] = Vec3.ZERO;
        main[segments] = new Vec3(1, 0, 0);
        double angle = random.nextDouble() * Math.PI * 2;
        double span = Math.min(0.40, length * 0.14);
        for (int i = 1; i < segments; i++) {
            // 交替折向两侧，保留长直段；每个折点的位置和幅度略有不同。
            angle += Math.PI + (random.nextDouble() - 0.5) * 1.35;
            double offset = span * (0.55 + random.nextDouble() * 0.45);
            double advance = (i + (random.nextDouble() - 0.5) * 0.38) / segments;
            main[i] = new Vec3(advance, Math.cos(angle) * offset, Math.sin(angle) * offset);
        }
        strokes.add(new Stroke(main, 1, 0, false));
        if (segments >= 3 && random.nextFloat() < 0.65F) {
            Vec3 root = main[1 + random.nextInt(segments - 1)];
            double reach = Math.min(length * 0.19, 0.69);
            double heading = Math.atan2(root.z, root.y);
            Vec3 elbow = root.add(reach * 0.32 / length, reach * 0.54 * Math.cos(heading), reach * 0.54 * Math.sin(heading));
            heading += 0.78;
            Vec3 tip = elbow.add(reach * 0.48 / length, reach * 0.46 * Math.cos(heading), reach * 0.46 * Math.sin(heading));
            strokes.add(new Stroke(new Vec3[]{root, elbow, tip}, 0.42, root.x, true));
        }
    }
}
