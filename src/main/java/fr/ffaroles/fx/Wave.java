package fr.ffaroles.fx;

import fr.ffaroles.util.Targets;
import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** Vague tranchante : un croissant 3D de lames qui avance et blesse tout ce qu'il traverse. */
public final class Wave {

    private Wave() { }

    public static void launch(JavaPlugin plugin, Player owner, Location start, Vector direction, double speed, int ticks,
                              double radius, BlockData main, BlockData edge, double damage, Consumer<Location> onEnd) {
        Vector d = direction.clone().normalize();
        Vector right = d.clone().crossProduct(new Vector(0, 1, 0));
        if (right.lengthSquared() < 1e-4) {
            right = new Vector(1, 0, 0);
        }
        right.normalize();
        Vector rightVec = right;
        int segments = 7;
        List<BlockDisplay> bodies = new ArrayList<>();
        List<BlockDisplay> edges = new ArrayList<>();
        for (int i = 0; i < segments; i++) {
            bodies.add(Fx.block(start, main, new Vector3f(0.14f, 1.3f, 1.7f), new Quaternionf()));
            edges.add(Fx.block(start, edge, new Vector3f(0.05f, 1.5f, 1.9f), new Quaternionf()));
        }
        Location center = start.clone();
        Set<UUID> hit = new HashSet<>();

        new BukkitRunnable() {
            int t = 0;

            private void end() {
                for (BlockDisplay display : bodies) {
                    Fx.remove(display);
                }
                for (BlockDisplay display : edges) {
                    Fx.remove(display);
                }
                cancel();
                if (onEnd != null) {
                    onEnd.accept(center.clone());
                }
            }

            @Override
            public void run() {
                t++;
                center.add(d.clone().multiply(speed));
                if (t > ticks || !center.getBlock().isPassable()) {
                    end();
                    return;
                }
                for (int i = 0; i < segments; i++) {
                    double a = (i - (segments - 1) / 2.0) * 0.3;
                    Vector offset = rightVec.clone().multiply(Math.sin(a) * radius)
                            .add(d.clone().multiply(-(1.0 - Math.cos(a)) * radius * 0.8));
                    Vector tangent = rightVec.clone().multiply(Math.cos(a)).add(d.clone().multiply(Math.sin(a) * 0.8));
                    Location l = center.clone().add(offset);
                    l.setDirection(tangent);
                    bodies.get(i).teleport(l);
                    Location le = l.clone().add(d.clone().multiply(0.12));
                    le.setDirection(tangent);
                    edges.get(i).teleport(le);
                }
                for (LivingEntity e : Targets.near(owner, center, radius * 0.9)) {
                    if (hit.add(e.getUniqueId())) {
                        Targets.hurt(owner, e, damage);
                        Vector push = d.clone().multiply(0.9);
                        push.setY(0.35);
                        e.setVelocity(push);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }
}
