package fr.ffaroles.roles;

import fr.ffaroles.AuraSpec;
import fr.ffaroles.FFARolesPlugin;
import fr.ffaroles.Role;
import fr.ffaroles.fx.Tornado;
import fr.ffaroles.fx.Fx;
import fr.ffaroles.fx.Ring;
import fr.ffaroles.fx.Shapes;
import fr.ffaroles.util.Announce;
import fr.ffaroles.util.Targets;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Mikasa : dash eclair avec echarpe, esquive-contre, danse des lames. */
public final class MikasaRole extends Role {

    private static final BlockData RED = Material.RED_CONCRETE.createBlockData();
    private static final BlockData WHITE = Material.WHITE_CONCRETE.createBlockData();
    private static final Vector U = new Vector(1, 0, 0);
    private static final Vector V = new Vector(0, 0, 1);

    private final Map<UUID, Long> counter = new HashMap<>();

    public MikasaRole(FFARolesPlugin plugin) {
        super(plugin, "mikasa", "Mikasa", "Attack on Titan", NamedTextColor.RED, Material.RED_DYE,
                "Dash éclair", 5, "Esquive-contre", 10, "Danse des lames", "");
        describe("Dash fulgurant vers l'avant : tu blesses tous les ennemis traversés et laisses une traînée d'écharpe.",
                "Pendant 1,5 s, le prochain coup reçu est annulé : tu te téléportes derrière l'attaquant et le frappes.",
                "Tornade de lames pendant 2,5 s : vitesse, coups de zone en série qui soulèvent les ennemis, puis grande frappe finale.");
    }

    // ---------- Dash eclair ----------
    @Override
    public boolean ability1(Player p) {
        World w = p.getWorld();
        w.playSound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f, 0.6f);
        Vector dir = p.getLocation().getDirection().clone();
        dir.setY(Math.max(-0.2, Math.min(dir.getY(), 0.3)));
        dir.normalize();
        Vector velocity = dir.clone().multiply(2.2);
        velocity.setY(velocity.getY() + 0.1);
        Set<UUID> hit = new HashSet<>();

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 6 || !p.isOnline() || p.isDead()) {
                    if (p.isOnline()) {
                        Location end = p.getLocation().add(0, 1, 0);
                        end.setDirection(dir);
                        Shapes.cross(plugin, end, WHITE, 4f, 2f, 4);
                    }
                    cancel();
                    return;
                }
                p.setVelocity(velocity);
                p.setFallDistance(0f);
                Location body = p.getLocation().add(0, 1.0, 0);
                Location trail = body.clone().subtract(dir.clone().multiply(1.0));
                trail.setDirection(dir);
                BlockDisplay scarf = Fx.block(trail, RED, new Vector3f(0.9f, 0.05f, 2.6f), new Quaternionf().rotateZ(t * 0.5f));
                Fx.removeLater(plugin, scarf, 8);
                Fx.p(body, Particle.SWEEP_ATTACK, 1, 0.4, null);
                for (LivingEntity e : Targets.near(p, body, 2.2)) {
                    if (hit.add(e.getUniqueId())) {
                        Targets.hurt(p, e, 4.0);
                        Vector push = dir.clone().multiply(0.8);
                        push.setY(0.35);
                        e.setVelocity(push);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    // ---------- Esquive-contre ----------
    @Override
    public boolean ability2(Player p) {
        counter.put(p.getUniqueId(), System.currentTimeMillis() + 1500L);
        p.getWorld().playSound(p.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_1, 1f, 1.6f);
        Shapes.discRing(plugin, p.getLocation().add(0, 1, 0), new Vector(0, 1, 0), 2.4, 12, RED, 0.2f, 6);
        return true;
    }

    @Override
    public void onDamaged(Player victim, EntityDamageEvent event) {
        Long until = counter.get(victim.getUniqueId());
        if (until == null || until < System.currentTimeMillis()) {
            return;
        }
        if (!(event instanceof EntityDamageByEntityEvent byEntity)) {
            return;
        }
        LivingEntity attacker = null;
        if (byEntity.getDamager() instanceof LivingEntity living) {
            attacker = living;
        } else if (byEntity.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof LivingEntity shooter) {
            attacker = shooter;
        }
        if (attacker == null || attacker == victim) {
            return;
        }
        counter.remove(victim.getUniqueId());
        event.setCancelled(true);
        LivingEntity target = attacker;
        Bukkit.getScheduler().runTask(plugin, () -> counterStrike(victim, target));
    }

    private void counterStrike(Player p, LivingEntity target) {
        if (!p.isOnline() || p.isDead() || !target.isValid() || target.isDead()) {
            return;
        }
        Vector facing = target.getLocation().getDirection().setY(0);
        if (facing.lengthSquared() < 1e-4) {
            facing = new Vector(0, 0, 1);
        }
        facing.normalize();
        Location dest = target.getLocation().clone().subtract(facing.multiply(1.6));
        if (!dest.getBlock().isPassable() || !dest.clone().add(0, 1, 0).getBlock().isPassable()) {
            dest = target.getLocation().clone();
        }
        Vector look = target.getLocation().toVector().subtract(dest.toVector());
        if (look.lengthSquared() > 1e-4) {
            dest.setDirection(look);
        }
        Shapes.discRing(plugin, p.getLocation().add(0, 1, 0), new Vector(0, 1, 0), 2.4, 12, RED, 0.2f, 6);
        p.teleport(dest);
        Location c = target.getBoundingBox().getCenter().toLocation(target.getWorld());
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < 2; i++) {
            Location s = c.clone();
            s.setDirection(new Vector(r.nextDouble(-1, 1), r.nextDouble(-0.5, 0.5), r.nextDouble(-1, 1)).add(new Vector(0, 0.05, 0.3)));
            Shapes.cross(plugin, s, i == 0 ? WHITE : RED, 4.5f, 2.4f, 5);
        }
        p.getWorld().playSound(c, Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.2f, 0.8f);
        Targets.hurt(p, target, 8.0);
        target.setVelocity(new Vector(0, 0.4, 0));
    }

    // ---------- Danse des lames ----------
    @Override
    public void ultimate(Player p) {
        Announce.ultimate(p, getName(), NamedTextColor.RED, "DANSE DES LAMES", "Mikasa Ackerman");
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 2, false, true));
        World w = p.getWorld();
        Ring blades = new Ring(p.getLocation(), WHITE, new Vector3f(0.07f, 1.6f, 0.07f), 6);
        Ring scarf = new Ring(p.getLocation(), RED, new Vector3f(0.25f, 0.08f, 0.25f), 10);
        Tornado whirl = new Tornado(p.getLocation(), RED, WHITE, 8, 4, 3.6, 3.0, 3.0, 0.22f);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (!p.isOnline() || p.isDead() || t > 50) {
                    blades.remove();
                    scarf.remove();
                    whirl.remove();
                    if (p.isOnline() && !p.isDead()) {
                        Location c = p.getLocation().add(0, 1, 0);
                        w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1.3f);
                        Shapes.shockwave(plugin, c, 7.0, 16, RED, 0.5f, 10);
                        for (LivingEntity e : Targets.near(p, c, 6.5)) {
                            Vector push = e.getLocation().toVector().subtract(p.getLocation().toVector());
                            if (push.lengthSquared() < 0.01) {
                                push = new Vector(0, 1, 0);
                            }
                            push.normalize().multiply(1.3);
                            push.setY(0.6);
                            e.setVelocity(push);
                            Targets.hurt(p, e, 8.0);
                        }
                    }
                    cancel();
                    return;
                }
                Location c = p.getLocation().add(0, 1, 0);
                blades.update(c, 2.6, t * 0.9, U, V);
                scarf.update(c.clone().add(0, 0.5, 0), 1.6, -t * 0.5, U, V);
                whirl.update(p.getLocation(), t * 0.7);
                if (t % 10 == 0) {
                    w.playSound(c, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.7f);
                }
                if (t % 5 == 0) {
                    ThreadLocalRandom r = ThreadLocalRandom.current();
                    for (LivingEntity e : Targets.near(p, c, 5.0)) {
                        Targets.hurt(p, e, 2.0);
                        e.setVelocity(new Vector(0, 0.35, 0));
                        Location s = e.getBoundingBox().getCenter().toLocation(w);
                        s.setDirection(new Vector(r.nextDouble(-1, 1), r.nextDouble(-0.5, 0.5), r.nextDouble(-1, 1)).add(new Vector(0, 0.05, 0.3)));
                        Shapes.cross(plugin, s, WHITE, 3.5f, 2.0f, 4);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Effets 3D permanents et sur coups ----------
    private static final java.util.List<AuraSpec> AURAS = java.util.List.of(
            new AuraSpec(Material.RED_CONCRETE, new Vector3f(0.22f, 0.1f, 0.22f), 8, 1.0, 0.25, 1.4),
            new AuraSpec(Material.WHITE_CONCRETE, new Vector3f(0.05f, 0.9f, 0.05f), 2, 1.3, -0.3, 1.0));

    @Override
    public java.util.List<AuraSpec> auras() {
        return AURAS;
    }

    @Override
    public void onHit(Player attacker, LivingEntity victim) {
        Location c = victim.getBoundingBox().getCenter().toLocation(victim.getWorld());
        Location s = c.clone();
        s.setDirection(attacker.getEyeLocation().getDirection());
        Shapes.cross(plugin, s, RED, 2.8f, 1.6f, 4);
        Fx.p(c, Particle.CRIT, 8, 0.3, null);
    }

    @Override
    public void onKill(Player killer, Player victim) {
        super.onKill(killer, victim);
        Location c = victim.getLocation().add(0, 1, 0);
        Shapes.shockwave(plugin, c, 4.5, 12, RED, 0.45f, 8);
        for (int i = 0; i < 3; i++) {
            Location s = c.clone();
            s.setDirection(new Vector(Math.cos(i * 2.1), 0.25 * i - 0.25, Math.sin(i * 2.1)));
            Shapes.cross(plugin, s, i == 1 ? RED : WHITE, 5.0f, 2.6f, 5);
        }
    }
}
