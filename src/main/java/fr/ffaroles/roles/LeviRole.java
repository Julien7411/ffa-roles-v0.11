package fr.ffaroles.roles;

import fr.ffaroles.AuraSpec;
import fr.ffaroles.FFARolesPlugin;
import fr.ffaroles.Role;
import fr.ffaroles.fx.Tornado;
import fr.ffaroles.fx.Fx;
import fr.ffaroles.fx.Shapes;
import fr.ffaroles.util.Announce;
import fr.ffaroles.util.Targets;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.concurrent.ThreadLocalRandom;

/** Livai : grappin de l'equipement tridimensionnel, tourbillon de lames, frenesie de coups. */
public final class LeviRole extends Role {

    private static final BlockData BLADE = Material.LIGHT_GRAY_CONCRETE.createBlockData();
    private static final BlockData WHITE = Material.WHITE_CONCRETE.createBlockData();
    private static final BlockData WIRE = Material.GRAY_CONCRETE.createBlockData();
    private static final BlockData HOOK = Material.IRON_BLOCK.createBlockData();

    public LeviRole(FFARolesPlugin plugin) {
        super(plugin, "levi", "Livaï", "Attack on Titan", NamedTextColor.GREEN, Material.SHEARS,
                "Grappin", 6, "Tourbillon", 9, "Frénésie",
                "Agilité : aucun dégât de chute");
        describe("Lance ton grappin sur un bloc ou un ennemi (30 blocs) et te propulse jusqu'à lui.",
                "Tourbillon de lames autour de toi : blesse et projette les ennemis proches, avec un bonus de vitesse.",
                "Enchaîne 7 coups éclairs en te téléportant autour de l'ennemi le plus proche.");
    }

    // ---------- Grappin : fil 3D et propulsion ----------
    @Override
    public boolean ability1(Player p) {
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        RayTraceResult hit = w.rayTrace(eye, eye.getDirection(), 32.0, FluidCollisionMode.NEVER, true, 0.4,
                e -> e instanceof LivingEntity && e != p);
        if (hit == null || hit.getHitPosition() == null) {
            p.sendActionBar(Component.text("Rien à accrocher à portée", NamedTextColor.RED));
            return false;
        }
        Location anchor = hit.getHitPosition().toLocation(w);
        LivingEntity victim = hit.getHitEntity() instanceof LivingEntity living ? living : null;

        BlockDisplay hook = Fx.block(anchor, HOOK, new Vector3f(0.45f), new Quaternionf());
        BlockDisplay wire = Fx.block(eye, WIRE, new Vector3f(0.06f, 0.06f, 1f), new Quaternionf());
        w.playSound(eye, Sound.ENTITY_FISHING_BOBBER_THROW, 1f, 0.6f);

        new BukkitRunnable() {
            int t = 0;

            private void end() {
                Fx.remove(hook);
                Fx.remove(wire);
                cancel();
            }

            @Override
            public void run() {
                t++;
                if (!p.isOnline() || p.isDead() || t > 16) {
                    end();
                    return;
                }
                Location hand = p.getLocation().add(0, 1.2, 0);
                Location target = victim != null && victim.isValid()
                        ? victim.getBoundingBox().getCenter().toLocation(w) : anchor;
                Vector toTarget = target.toVector().subtract(hand.toVector());
                double dist = toTarget.length();
                if (dist > 0.1) {
                    Location mid = hand.clone().add(toTarget.clone().multiply(0.5));
                    mid.setDirection(toTarget);
                    wire.teleport(mid);
                    Fx.spin(wire, new Vector3f(0.06f, 0.06f, (float) dist), new Quaternionf(), 1);
                    hook.teleport(target);
                }
                if (dist < 2.6) {
                    if (victim != null && victim.isValid()) {
                        Targets.hurt(p, victim, 4.0);
                        Location s = target.clone();
                        s.setDirection(toTarget);
                        Shapes.cross(plugin, s, WHITE, 3.5f, 2.0f, 4);
                    }
                    Shapes.shockwave(plugin, target, 1.8, 6, BLADE, 0.2f, 5);
                    end();
                    return;
                }
                p.setVelocity(toTarget.clone().normalize().multiply(1.55));
                p.setFallDistance(0f);
                Fx.p(hand, Particle.CRIT, 1, 0.05, null);
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    // ---------- Tourbillon : deux grandes lames qui tournent ----------
    @Override
    public boolean ability2(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 1, false, false));
        World w = p.getWorld();
        w.playSound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f, 0.5f);
        Location start = p.getLocation().add(0, 1.0, 0);
        BlockDisplay bladeA = Fx.block(start, BLADE, new Vector3f(0.12f, 0.12f, 7f), new Quaternionf());
        BlockDisplay bladeB = Fx.block(start, BLADE, new Vector3f(0.12f, 0.12f, 7f), new Quaternionf());
        Tornado whirl = new Tornado(p.getLocation(), BLADE, WHITE, 7, 4, 3.2, 3.4, 3.4, 0.22f);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 9 || !p.isOnline() || p.isDead()) {
                    Fx.remove(bladeA);
                    Fx.remove(bladeB);
                    whirl.remove();
                    cancel();
                    return;
                }
                Location c = p.getLocation().add(0, 1.0, 0);
                float a = t * 0.9f;
                whirl.update(p.getLocation(), a);
                bladeA.teleport(c);
                bladeB.teleport(c);
                Fx.spin(bladeA, new Vector3f(0.12f, 0.12f, 7f), new Quaternionf().rotateY(a), 1);
                Fx.spin(bladeB, new Vector3f(0.12f, 0.12f, 7f), new Quaternionf().rotateY(a + (float) Math.PI / 2), 1);
                Fx.p(c, Particle.SWEEP_ATTACK, 2, 1.5, null);
                if (t == 1) {
                    Shapes.discRing(plugin, c, new Vector(0, 1, 0), 3.5, 14, BLADE, 0.25f, 6);
                }
                if (t == 3 || t == 6 || t == 9) {
                    for (LivingEntity e : Targets.near(p, c, 3.6)) {
                        Vector push = e.getLocation().toVector().subtract(p.getLocation().toVector());
                        if (push.lengthSquared() < 0.01) {
                            push = new Vector(0, 1, 0);
                        }
                        push.normalize().multiply(0.7);
                        push.setY(0.3);
                        e.setVelocity(push);
                        Targets.hurt(p, e, 2.5);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    // ---------- Frenesie : 7 coups eclairs autour de la cible ----------
    @Override
    public void ultimate(Player p) {
        Announce.ultimate(p, getName(), NamedTextColor.GREEN, "FRÉNÉSIE", "Le soldat le plus fort de l'humanité");
        World w = p.getWorld();
        LivingEntity target = Targets.nearest(p, p.getLocation(), 22);
        if (target == null) {
            Location c = p.getLocation().add(0, 1, 0);
            Shapes.shockwave(plugin, c, 8.0, 14, BLADE, 0.5f, 10);
            w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1.4f);
            for (LivingEntity e : Targets.near(p, c, 8)) {
                Targets.hurt(p, e, 8.0);
            }
            return;
        }
        new BukkitRunnable() {
            int hits = 0;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead() || !target.isValid() || target.isDead() || hits >= 7) {
                    cancel();
                    return;
                }
                hits++;
                ThreadLocalRandom r = ThreadLocalRandom.current();
                Location tc = target.getLocation().add(0, 1, 0);
                double a = r.nextDouble(Math.PI * 2);
                Location pos = tc.clone().add(Math.cos(a) * 2.6, -0.8, Math.sin(a) * 2.6);
                if (pos.getBlock().isPassable() && pos.clone().add(0, 1, 0).getBlock().isPassable()) {
                    pos.setDirection(tc.toVector().subtract(pos.toVector()));
                    p.teleport(pos);
                }
                Location s = tc.clone();
                s.setDirection(new Vector(r.nextDouble(-1, 1), r.nextDouble(-0.6, 0.6), r.nextDouble(-1, 1)).add(new Vector(0, 0.05, 0.3)));
                Shapes.cross(plugin, s, WHITE, 4.5f, 2.2f, 4);
                Fx.p(tc, Particle.CRIT, 12, 0.4, null);
                w.playSound(tc, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.8f + (float) r.nextDouble(0.6));
                Targets.hurt(p, target, 3.5);
                if (hits == 7) {
                    Shapes.shockwave(plugin, tc, 5.0, 12, BLADE, 0.4f, 8);
                    Vector push = tc.toVector().subtract(p.getLocation().toVector());
                    if (push.lengthSquared() > 0.01) {
                        push.normalize().multiply(1.0);
                        push.setY(0.5);
                        target.setVelocity(push);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 3L);
    }

    // ---------- Passif : aucun degat de chute ----------
    @Override
    public void onDamaged(Player victim, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            event.setCancelled(true);
        }
    }

    // ---------- Effets 3D permanents et sur coups ----------
    private static final java.util.List<AuraSpec> AURAS = java.util.List.of(
            new AuraSpec(Material.LIGHT_GRAY_CONCRETE, new Vector3f(0.05f, 0.8f, 0.05f), 4, 1.3, 0.28, 1.0),
            new AuraSpec(Material.GREEN_CONCRETE, new Vector3f(0.2f, 0.06f, 0.2f), 6, 0.9, -0.22, 0.5));

    @Override
    public java.util.List<AuraSpec> auras() {
        return AURAS;
    }

    @Override
    public void onHit(Player attacker, LivingEntity victim) {
        Location c = victim.getBoundingBox().getCenter().toLocation(victim.getWorld());
        Location s = c.clone();
        s.setDirection(attacker.getEyeLocation().getDirection());
        Shapes.cross(plugin, s, WHITE, 2.6f, 1.6f, 4);
        Fx.p(c, Particle.CRIT, 8, 0.3, null);
    }

    @Override
    public void onKill(Player killer, Player victim) {
        super.onKill(killer, victim);
        Location c = victim.getLocation().add(0, 1, 0);
        Shapes.shockwave(plugin, c, 4.5, 12, BLADE, 0.4f, 8);
        for (int i = 0; i < 3; i++) {
            Location s = c.clone();
            s.setDirection(new Vector(Math.cos(i * 2.1), 0.2 * i - 0.2, Math.sin(i * 2.1)));
            Shapes.cross(plugin, s, WHITE, 5.0f, 2.6f, 5);
        }
    }
}
