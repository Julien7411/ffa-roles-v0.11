package fr.ffaroles.fx;

import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Orbe a pointes (comme le Rouge / Bleu de Gojo) : coeur en diamant, coque, 3 pointes d'axe et 4 diagonales. */
public final class SpikeOrb {

    private record Part(BlockDisplay display, Vector3f size, Quaternionf base) { }

    private final List<Part> parts = new ArrayList<>();
    private int tick = 0;

    public SpikeOrb(Location at, BlockData core, BlockData spike, BlockData shell, float size) {
        add(at, core, new Vector3f(0.55f * size), new Quaternionf().rotateY((float) Math.PI / 4).rotateX((float) Math.PI / 4));
        add(at, shell, new Vector3f(0.95f * size), new Quaternionf());
        float length = 1.9f * size;
        float w = 0.17f * size;
        float half = (float) Math.PI / 2;
        float diag = (float) Math.PI / 4;
        add(at, spike, new Vector3f(w, w, length), new Quaternionf());
        add(at, spike, new Vector3f(w, w, length), new Quaternionf().rotateY(half));
        add(at, spike, new Vector3f(w, w, length), new Quaternionf().rotateX(half));
        Vector3f d = new Vector3f(w * 0.8f, w * 0.8f, length * 0.8f);
        add(at, spike, d, new Quaternionf().rotateY(diag));
        add(at, spike, d, new Quaternionf().rotateY(-diag));
        add(at, spike, d, new Quaternionf().rotateX(diag));
        add(at, spike, d, new Quaternionf().rotateX(-diag));
    }

    private void add(Location at, BlockData data, Vector3f size, Quaternionf base) {
        parts.add(new Part(Fx.block(at, data, size, base), size, base));
    }

    /** Deplace l'orbe en la faisant tourner toute seule. scale : 1 = taille normale. */
    public void update(Location at, float scale) {
        tick++;
        update(at, scale, new Quaternionf().rotateXYZ(tick * 0.12f, tick * 0.17f, tick * 0.05f));
    }

    public void update(Location at, float scale, Quaternionf spin) {
        for (Part part : parts) {
            part.display().teleport(at);
            Quaternionf q = new Quaternionf(spin).mul(part.base());
            Fx.spin(part.display(), new Vector3f(part.size()).mul(scale), q, 1);
        }
    }

    public void remove() {
        for (Part part : parts) {
            Fx.remove(part.display());
        }
        parts.clear();
    }

    /** Orbe a pointes qui grossit en tournant puis disparait (explosion). */
    public static void burst(JavaPlugin plugin, Location at, BlockData core, BlockData spike, BlockData shell,
                             float size, float toScale, int ticks) {
        SpikeOrb orb = new SpikeOrb(at, core, spike, shell, size);
        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > ticks) {
                    orb.remove();
                    cancel();
                    return;
                }
                orb.update(at, 1f + (toScale - 1f) * t / ticks);
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }
}
