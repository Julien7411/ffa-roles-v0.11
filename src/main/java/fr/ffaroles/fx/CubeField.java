package fr.ffaroles.fx;

import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Champ de gros cubes qui flottent et tournent autour d'un point (comme le Vide Illimite de Gojo). */
public final class CubeField {

    private record Cube(BlockDisplay display, Vector3f offset, float size, float rx, float ry, double drift) { }

    private final List<Cube> cubes = new ArrayList<>();

    public CubeField(Location center, double radius, int count, List<BlockData> materials,
                     float minSize, float maxSize, long seed) {
        Random random = new Random(seed);
        for (int i = 0; i < count; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double b = (random.nextDouble() - 0.35) * Math.PI;
            double r = radius * (0.35 + random.nextDouble() * 0.65);
            Vector3f offset = new Vector3f((float) (Math.cos(a) * Math.cos(b) * r),
                    (float) (Math.sin(b) * r * 0.8 + 1.0), (float) (Math.sin(a) * Math.cos(b) * r));
            float size = minSize + random.nextFloat() * (maxSize - minSize);
            BlockData data = materials.get(random.nextInt(materials.size()));
            Location at = center.clone().add(offset.x, offset.y, offset.z);
            cubes.add(new Cube(Fx.block(at, data, new Vector3f(size), new Quaternionf()), offset, size,
                    0.02f + random.nextFloat() * 0.05f, 0.02f + random.nextFloat() * 0.05f, random.nextDouble() * 6.0));
        }
    }

    public void update(Location center, int t) {
        for (Cube cube : cubes) {
            Location at = center.clone().add(cube.offset().x, cube.offset().y + Math.sin(t * 0.05 + cube.drift()) * 0.7, cube.offset().z);
            cube.display().teleport(at);
            Fx.spin(cube.display(), new Vector3f(cube.size()), new Quaternionf().rotateXYZ(t * cube.rx(), t * cube.ry(), 0f), 2);
        }
    }

    public void remove() {
        for (Cube cube : cubes) {
            Fx.remove(cube.display());
        }
        cubes.clear();
    }
}
