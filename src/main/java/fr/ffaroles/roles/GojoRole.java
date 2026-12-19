package fr.ffaroles.roles;

import fr.ffaroles.AuraSpec;
import fr.ffaroles.FFARolesPlugin;
import fr.ffaroles.Role;
import fr.ffaroles.fx.CubeField;
import fr.ffaroles.fx.Fx;
import fr.ffaroles.fx.Orb;
import fr.ffaroles.fx.Projectiles;
import fr.ffaroles.fx.Shapes;
import fr.ffaroles.fx.SpikeOrb;
import fr.ffaroles.fx.Tornado;
import fr.ffaroles.util.Announce;
import fr.ffaroles.util.Targets;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Gojo : Rouge, Bleu et Violet en orbes a pointes, tornades de cristal et champ de cubes geants. */
public final class GojoRole extends Role {

    private static final Particle.DustOptions RED = Fx.dust(255, 50, 50, 1.4f);
    private static final Particle.DustOptions BLUE = Fx.dust(70, 130, 255, 1.4f);
    private static final Particle.DustOptions VIOLET = Fx.dust(180, 70, 255, 1.8f);

    private static final BlockData RED_CORE = Material.RED_CONCRETE.createBlockData();
    private static final BlockData RED_SPIKE = Material.WHITE_CONCRETE.createBlockData();
    private static final BlockData RED_SHELL = Material.RED_STAINED_GLASS.createBlockData();
    private static final BlockData BLUE_CORE = Material.BLUE_CONCRETE.createBlockData();
    private static final BlockData BLUE_SPIKE = Material.LIGHT_BLUE_CONCRETE.createBlockData();
    private static final BlockData BLUE_SHELL = Material.LIGHT_BLUE_STAINED_GLASS.createBlockData();
    private static final BlockData PURPLE_CORE = Material.PURPLE_CONCRETE.createBlockData();
    private static final BlockData PURPLE_SPIKE = Material.MAGENTA_CONCRETE.createBlockData();
    private static final BlockData PURPLE_SHELL = Material.PURPLE_STAINED_GLASS.createBlockData();
    private static final BlockData ICE = Material.LIGHT_BLUE_STAINED_GLASS.createBlockData();
    private static final BlockData SMOKE_GLASS = Material.GRAY_STAINED_GLASS.createBlockData();

    public GojoRole(FFARolesPlugin plugin) {
        super(plugin, "gojo", "Gojo", "Jujutsu Kaisen", NamedTextColor.AQUA, Material.ENDER_EYE,
                "Rouge", 8, "Bleu", 12, "Violet",
                "Infini : degats de projectiles reduits de moitie");
        describe("Lance une orbe rouge à pointes : elle explose au contact en onde de choc et repousse tout le monde.",
                "Crée un trou noir à pointes à l'endroit visé : une tornade de cristal attire et blesse les ennemis, puis implose.",
                "Un champ de cubes géants t'entoure, Rouge et Bleu fusionnent en une orbe violette géante qui traverse tout et fait jaillir une tour de cristal.");
    }

    // ---------- Rouge : orbe a pointes qui explose ----------
    @Override
    public boolean ability1(Player p) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().clone();
        Location start = eye.clone().add(dir.clone().multiply(1.8));
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1f, 0.5f);
        SpikeOrb orb = new SpikeOrb(start, RED_CORE, RED_SPIKE, RED_SHELL, 1.6f);
        Projectiles.launch(plugin, p, start, dir, 1.4, 32, 1.6,
                Material.AIR.createBlockData(), new Vector3f(0.1f), false,
                loc -> {
                    orb.update(loc, 1f);
                    Fx.sphere(loc, 1.4, 14, Particle.DUST, RED);
                    Fx.p(loc, Particle.END_ROD, 1, 0.25, null);
                },
                (loc, hit) -> {
                    orb.remove();
                    explodeRed(p, loc);
                });
        return true;
    }

    private void explodeRed(Player owner, Location loc) {
        World w = loc.getWorld();
        w.playSound(loc, Sound.ENTITY_GENERIC_EXPLODE, 1.4f, 1.1f);
        SpikeOrb.burst(plugin, loc, RED_CORE, RED_SPIKE, RED_SHELL, 1.6f, 4.2f, 8);
        Shapes.shockwave(plugin, loc, 7.0, 14, RED_CORE, 0.6f, 9);
        Shapes.discRing(plugin, loc, new Vector(0, 1, 0), 9.0, 18, RED_SPIKE, 0.4f, 10);
        Fx.sphere(loc, 5.0, 100, Particle.DUST, RED);
        w.spawnParticle(Particle.EXPLOSION, loc, 1);
        for (LivingEntity target : Targets.near(owner, loc, 5.8)) {
            Vector push = target.getLocation().toVector().subtract(loc.toVector());
            if (push.lengthSquared() < 0.01) {
                push = new Vector(0, 1, 0);
            }
            push.normalize().multiply(1.9);
            push.setY(0.7);
            target.setVelocity(push);
            Targets.hurt(owner, target, 7.0);
        }
    }

    // ---------- Bleu : trou noir a pointes et tornade de cristal ----------
    @Override
    public boolean ability2(Player p) {
        Location center = Targets.aimPoint(p, 14).add(0, 1.6, 0);
        World w = center.getWorld();
        w.playSound(center, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.8f);
        SpikeOrb orb = new SpikeOrb(center, BLUE_CORE, BLUE_SPIKE, BLUE_SHELL, 2.4f);
        Location base = center.clone().add(0, -1.5, 0);
        Tornado funnel = new Tornado(base, ICE, SMOKE_GLASS, 9, 5, 7.0, 1.3, 6.0, 0.55f);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 70) {
                    orb.remove();
                    funnel.remove();
                    w.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.5f);
                    SpikeOrb.burst(plugin, center, BLUE_CORE, BLUE_SPIKE, BLUE_SHELL, 2.4f, 5f, 6);
                    Shapes.shockwave(plugin, center, 6.0, 12, BLUE_CORE, 0.5f, 8);
                    for (LivingEntity e : Targets.near(p, center, 7)) {
                        Vector push = e.getLocation().toVector().subtract(center.toVector());
                        if (push.lengthSquared() < 0.01) {
                            push = new Vector(0, 1, 0);
                        }
                        push.normalize().multiply(1.3);
                        push.setY(0.6);
                        e.setVelocity(push);
                        Targets.hurt(p, e, 4.0);
                    }
                    cancel();
                    return;
                }
                orb.update(center, 1f + 0.08f * (float) Math.sin(t * 0.4));
                funnel.update(base, -t * 0.3);
                Fx.p(center, Particle.SNOWFLAKE, 6, 3.0, null);

                for (LivingEntity target : Targets.near(p, center, 8)) {
                    Vector pull = center.toVector().subtract(target.getBoundingBox().getCenter());
                    double len = pull.length();
                    if (len > 0.3) {
                        target.setVelocity(target.getVelocity().multiply(0.4).add(pull.multiply(0.5 / len)));
                    }
                    if (t % 14 == 0) {
                        Targets.hurt(p, target, 2.0);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    // ---------- Violet : champ de cubes, fusion, orbe geante, tour de cristal ----------
    @Override
    public void ultimate(Player p) {
        Announce.ultimate(p, getName(), NamedTextColor.AQUA, "VIOLET", "Rouge et Bleu fusionnent");
        p.getWorld().playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1.5f, 0.8f);
        SpikeOrb red = new SpikeOrb(p.getEyeLocation(), RED_CORE, RED_SPIKE, RED_SHELL, 1.0f);
        SpikeOrb blue = new SpikeOrb(p.getEyeLocation(), BLUE_CORE, BLUE_SPIKE, BLUE_SHELL, 1.0f);
        CubeField field = new CubeField(p.getLocation().add(0, 1, 0), 10.0, 16,
                List.of(Material.BLACK_CONCRETE.createBlockData(), Material.PURPLE_CONCRETE.createBlockData(),
                        Material.WHITE_CONCRETE.createBlockData()), 1.0f, 3.2f, System.nanoTime());

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead()) {
                    red.remove();
                    blue.remove();
                    field.remove();
                    cancel();
                    return;
                }
                t++;
                Location eye = p.getEyeLocation();
                Vector fwd = eye.getDirection();
                Vector right = fwd.clone().crossProduct(new Vector(0, 1, 0));
                if (right.lengthSquared() < 0.001) {
                    right = new Vector(1, 0, 0);
                }
                right.normalize();
                Vector up = right.clone().crossProduct(fwd).normalize();

                Location front = eye.clone().add(fwd.clone().multiply(2.8));
                double radius = 2.2 * (1.0 - t / 24.0);
                double ang = t * 0.6;
                Vector off = right.clone().multiply(Math.cos(ang) * radius).add(up.clone().multiply(Math.sin(ang) * radius));
                Location redPos = front.clone().add(off);
                Location bluePos = front.clone().subtract(off);
                red.update(redPos, 1f + t * 0.03f);
                blue.update(bluePos, 1f + t * 0.03f);
                field.update(p.getLocation().add(0, 1, 0), t);
                Fx.p(redPos, Particle.DUST, 3, 0.1, RED);
                Fx.p(bluePos, Particle.DUST, 3, 0.1, BLUE);

                if (t >= 24) {
                    red.remove();
                    blue.remove();
                    field.remove();
                    cancel();
                    fireViolet(p);
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void fireViolet(Player p) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().clone();
        World w = eye.getWorld();
        w.playSound(eye, Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 0.6f);
        w.playSound(eye, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.2f, 1.4f);
        Set<UUID> hit = new HashSet<>();
        SpikeOrb head = new SpikeOrb(eye.clone().add(dir.clone().multiply(1.8)), PURPLE_CORE, PURPLE_SPIKE, PURPLE_SHELL, 4.5f);

        new BukkitRunnable() {
            double d = 1.8;
            Location last = eye.clone();

            @Override
            public void run() {
                for (int i = 0; i < 5; i++) {
                    Location l = eye.clone().add(dir.clone().multiply(d));
                    boolean blocked = !l.getBlock().isPassable();
                    if (blocked || d > 36) {
                        finish(blocked ? last : l);
                        return;
                    }
                    last = l;
                    Fx.sphere(l, 2.0, 14, Particle.DUST, VIOLET);
                    Fx.p(l, Particle.END_ROD, 2, 0.5, null);
                    if (((int) d) % 4 == 0) {
                        Shapes.discRing(plugin, l, dir, 3.6, 10, PURPLE_CORE, 0.45f, 7);
                    }
                    for (LivingEntity target : Targets.near(p, l, 2.6)) {
                        if (hit.add(target.getUniqueId())) {
                            Targets.hurt(p, target, 14.0);
                            Vector push = dir.clone().multiply(1.2);
                            push.setY(0.4);
                            target.setVelocity(push);
                        }
                    }
                    d += 1.0;
                }
                head.update(last, 1f);
            }

            private void finish(Location at) {
                cancel();
                head.remove();
                crystalTower(p, at);
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void crystalTower(Player p, Location at) {
        World w = at.getWorld();
        w.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 1.6f, 0.7f);
        SpikeOrb.burst(plugin, at, PURPLE_CORE, PURPLE_SPIKE, PURPLE_SHELL, 4.5f, 8f, 10);
        Shapes.shockwave(plugin, at, 9.0, 16, PURPLE_CORE, 0.7f, 10);
        Fx.sphere(at, 6.0, 120, Particle.DUST, VIOLET);
        Location base = at.clone().add(0, -1.0, 0);
        Tornado tower = new Tornado(base, ICE, SMOKE_GLASS, 12, 5, 28.0, 2.5, 6.5, 0.9f);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 70) {
                    tower.remove();
                    cancel();
                    return;
                }
                tower.update(base, t * 0.25);
                if (t % 10 == 0) {
                    Fx.p(at.clone().add(0, 4, 0), Particle.END_ROD, 12, 3.0, null);
                    for (LivingEntity e : Targets.near(p, at, 7)) {
                        Targets.hurt(p, e, 3.0);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Passif : Infini ----------
    @Override
    public void onDamaged(Player victim, EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.PROJECTILE) {
            event.setDamage(event.getDamage() * 0.5);
        }
    }

    // ---------- Effets 3D permanents et sur coups ----------
    private static final java.util.List<AuraSpec> AURAS = java.util.List.of(
            new AuraSpec(Material.LIGHT_BLUE_CONCRETE, new Vector3f(0.2f), 6, 1.25, 0.22, 1.1),
            new AuraSpec(Material.RED_CONCRETE, new Vector3f(0.28f), 3, 0.8, -0.35, 1.7),
            new AuraSpec(Material.PURPLE_CONCRETE, new Vector3f(0.28f), 3, 0.8, 0.35, 0.5));

    @Override
    public java.util.List<AuraSpec> auras() {
        return AURAS;
    }

    @Override
    public void onHit(Player attacker, LivingEntity victim) {
        Location c = victim.getBoundingBox().getCenter().toLocation(victim.getWorld());
        SpikeOrb.burst(plugin, c, BLUE_CORE, BLUE_SPIKE, BLUE_SHELL, 0.5f, 2.2f, 5);
        Shapes.discRing(plugin, c, new Vector(0, 1, 0), 1.8, 8, BLUE_CORE, 0.18f, 5);
    }

    @Override
    public void onKill(Player killer, Player victim) {
        super.onKill(killer, victim);
        Location c = victim.getLocation().add(0, 1, 0);
        SpikeOrb.burst(plugin, c, PURPLE_CORE, PURPLE_SPIKE, PURPLE_SHELL, 1.0f, 5.5f, 9);
        Shapes.shockwave(plugin, c, 4.5, 12, PURPLE_CORE, 0.4f, 8);
    }
}
