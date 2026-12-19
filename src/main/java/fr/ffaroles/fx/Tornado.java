package fr.ffaroles.fx;

import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Tornade 3D de cubes qui tournent (tour de cristal, entonnoir, tourbillon de lames, nuage de vapeur...). */
public final class Tornado {

    private final List<BlockDisplay> cubes = new ArrayList<>();
    private final int layers;
    private final int perLayer;
    private final double height;
    private final double rBottom;
    private final double rTop;
    private final float cube;

    /** rBottom / rTop : rayon en bas et en haut (entonnoir si differents). */
    public Tornado(Location base, BlockData a, BlockData b, int layers, int perLayer, double height,
                   double rBottom, double rTop, float cube) {
        this.layers = layers;
        this.perLayer = perLayer;
        this.height = height;
        this.rBottom = rBottom;
        this.rTop = rTop;
        this.cube = cube;
        for (int i = 0; i < layers * perLayer; i++) {
            cubes.add(Fx.block(base, i % 2 == 0 ? a : b, new Vector3f(cube), new Quaternionf()));
        }
    }

    /** base : pied de la tornade, phase : angle de rotation (en radians). */
    public void update(Location base, double phase) {
        int index = 0;
        for (int l = 0; l < layers; l++) {
            double frac = layers == 1 ? 0.0 : (double) l / (layers - 1);
            double radius = rBottom + (rTop - rBottom) * frac;
            double h = height * frac;
            for (int k = 0; k < perLayer; k++) {
                double a = phase + frac * 3.0 + 2.0 * Math.PI * k / perLayer + l * 0.35;
                Location p = base.clone().add(Math.cos(a) * radius, h, Math.sin(a) * radius);
                BlockDisplay display = cubes.get(index++);
                display.teleport(p);
                float size = cube * (0.7f + 0.6f * (float) frac);
                Fx.spin(display, new Vector3f(size), new Quaternionf().rotateXYZ((float) a, (float) (a * 0.7), 0f), 1);
            }
        }
    }

    public void remove() {
        for (BlockDisplay display : cubes) {
            Fx.remove(display);
        }
        cubes.clear();
    }
}
