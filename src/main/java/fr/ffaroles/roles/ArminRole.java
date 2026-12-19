package fr.ffaroles.roles;

import fr.ffaroles.AuraSpec;
import fr.ffaroles.FFARolesPlugin;
import fr.ffaroles.Role;
import fr.ffaroles.fx.Tornado;
import fr.ffaroles.fx.Fx;
import fr.ffaroles.fx.Orb;
import fr.ffaroles.fx.Projectiles;
import fr.ffaroles.fx.Ring;
import fr.ffaroles.fx.Shapes;
import fr.ffaroles.util.Announce;
import fr.ffaroles.util.Targets;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Armin : fumigene, plan strategique, transformation en Titan Colossal. */
public final class ArminRole extends Role {

    private static final BlockData GLASS = Material.WHITE_STAINED_GLASS.createBlockData();
    private static final BlockData CORE = Material.LIGHT_GRAY_STAINED_GLASS.createBlockData();
    private static final BlockData YELLOW = Material.YELLOW_CONCRETE.createBlockData();
    private static final BlockData WHITE = Material.WHITE_CONCRETE.createBlockData();
    private static final BlockData MUSCLE = Material.RED_TERRACOTTA.createBlockData();
    private static final BlockData RED = Material.RED_CONCRETE.createBlockData();
    private static final BlockData BLACK = Material.BLACK_CONCRETE.createBlockData();
    private static final Particle.DustOptions GOLD = Fx.dust(255, 215, 60, 1.4f);
    private static final Vector U = new Vector(1, 0, 0);
    private static final Vector V = new Vector(0, 0, 1);

    public ArminRole(FFARolesPlugin plugin) {
        super(plugin, "armin", "Armin", "Attack on Titan", NamedTextColor.YELLOW, Material.BOOK,
                "Fumigène", 8, "Plan stratégique", 12, "Titan Colossal", "");
        describe("Lance un fumigène : un grand nuage 3D aveugle et ralentit les ennemis pendant 5 s, et te donne de la vitesse.",
                "Analyse les ennemis à 14 blocs : ils sont révélés, affaiblis et ralentis, et tu gagnes de la vitesse.",
                "Transformation en Titan Colossal : une explosion de vapeur géante blesse, enflamme et projette tout dans 13 blocs.");
    }

    // ---------- Fumigene : nuage 3D ----------
    @Override
    public boolean ability1(Player p) {
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().clone();
        Location start = eye.clone().add(dir.clone().multiply(1.2));
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_SNOWBALL_THROW, 1f, 0.6f);
        Projectiles.launch(plugin, p, start, dir, 1.2, 25, 0.8,
                Material.GRAY_CONCRETE.createBlockData(), new Vector3f(0.3f), true,
                loc -> Fx.p(loc, Particle.LARGE_SMOKE, 2, 0.1, null),
                (loc, hit) -> cloud(p, loc));
        return true;
    }

    private void cloud(Player owner, Location at) {
        World w = at.getWorld();
        w.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.6f);
        Location a = at.clone().add(0, 1.5, 0);
        Location b = at.clone().add(2.2, 1.0, 1.2);
        Location c = at.clone().add(-2.2, 1.0, -1.5);
        Orb o1 = new Orb(a, CORE, GLASS, 6f);
        Orb o2 = new Orb(b, CORE, GLASS, 4.5f);
        Orb o3 = new Orb(c, CORE, GLASS, 4.5f);
        Tornado smoke = new Tornado(at, GLASS, CORE, 8, 5, 5.5, 1.6, 4.8, 0.9f);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 100) {
                    o1.remove();
                    o2.remove();
                    o3.remove();
                    smoke.remove();
                    cancel();
                    return;
                }
                float pulse = 1f + 0.06f * (float) Math.sin(t * 0.2);
                o1.update(a, pulse);
                o2.update(b, pulse);
                o3.update(c, pulse);
                smoke.update(at, t * 0.15);
                if (t % 10 == 0) {
                    Fx.p(a, Particle.CLOUD, 15, 2.5, null);
                    for (LivingEntity e : Targets.near(owner, at, 5.5)) {
                        e.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 40, 0, false, false));
                        e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 1, false, false));
                    }
                    if (owner.isOnline() && owner.getLocation().distanceSquared(at) <= 5.5 * 5.5) {
                        owner.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 0, false, false));
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Plan strategique ----------
    @Override
    public boolean ability2(Player p) {
        List<LivingEntity> near = Targets.near(p, p.getLocation(), 14);
        if (near.isEmpty()) {
            p.sendActionBar(Component.text("Aucun ennemi à portée", NamedTextColor.RED));
            return false;
        }
        List<LivingEntity> targets = new ArrayList<>(near.subList(0, Math.min(8, near.size())));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 1, false, true));
        World w = p.getWorld();
        w.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.2f, 1.2f);
        Location base = p.getLocation().add(0, 0.2, 0);
        Shapes.discRing(plugin, base, new Vector(0, 1, 0), 14.0, 28, YELLOW, 0.3f, 10);
        Shapes.discRing(plugin, base.clone().add(0, 1.2, 0), new Vector(0, 1, 0), 9.0, 20, WHITE, 0.25f, 8);

        List<Ring> markers = new ArrayList<>();
        for (LivingEntity e : targets) {
            e.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 100, 0, false, false));
            e.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 0, false, false));
            e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 0, false, false));
            Fx.line(p.getEyeLocation(), e.getBoundingBox().getCenter().toLocation(w), 0.5, Particle.DUST, GOLD);
            markers.add(new Ring(e.getLocation(), YELLOW, new Vector3f(0.2f), 4));
        }

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 100) {
                    for (Ring ring : markers) {
                        ring.remove();
                    }
                    cancel();
                    return;
                }
                for (int i = 0; i < targets.size(); i++) {
                    LivingEntity e = targets.get(i);
                    if (e.isValid() && !e.isDead()) {
                        markers.get(i).update(e.getLocation().add(0, e.getHeight() + 0.6, 0), 0.7, t * 0.3, U, V);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    private void part(List<BlockDisplay> parts, Location c, double ox, double oy, double oz, BlockData data, Vector3f size) {
        Vector off = new Vector(ox, oy, oz).rotateAroundY(-Math.toRadians(c.getYaw()));
        Location l = c.clone().add(off);
        BlockDisplay d = Fx.block(l, data, new Vector3f(0.05f), new Quaternionf());
        Fx.animate(plugin, d, size, new Quaternionf(), 16);
        parts.add(d);
    }

    // ---------- Titan Colossal ----------
    @Override
    public void ultimate(Player p) {
        Announce.ultimate(p, getName(), NamedTextColor.YELLOW, "TITAN COLOSSAL", "Armin Arlert");
        Location c = p.getLocation().clone();
        World w = c.getWorld();
        w.strikeLightningEffect(c);
        w.playSound(c, Sound.ENTITY_ENDER_DRAGON_GROWL, 2f, 0.5f);
        w.playSound(c, Sound.ENTITY_WARDEN_EMERGE, 2f, 0.6f);

        List<BlockDisplay> parts = new ArrayList<>();
        part(parts, c, 2.4, 4.5, 0, MUSCLE, new Vector3f(3f, 9f, 3f));
        part(parts, c, -2.4, 4.5, 0, MUSCLE, new Vector3f(3f, 9f, 3f));
        part(parts, c, 0, 14, 0, MUSCLE, new Vector3f(9f, 10f, 5f));
        part(parts, c, 6.2, 14, 0, MUSCLE, new Vector3f(2.5f, 10f, 2.5f));
        part(parts, c, -6.2, 14, 0, MUSCLE, new Vector3f(2.5f, 10f, 2.5f));
        part(parts, c, 0, 19.5, 0, RED, new Vector3f(13f, 3f, 5f));
        part(parts, c, 0, 21.5, 0, MUSCLE, new Vector3f(3f, 2f, 3f));
        part(parts, c, 0, 25, 0, RED, new Vector3f(5.5f, 6f, 5f));
        part(parts, c, 0, 23.2, 2.6, WHITE, new Vector3f(4.6f, 1f, 0.3f));
        part(parts, c, 1.4, 25.6, 2.6, BLACK, new Vector3f(1.2f, 1.2f, 0.3f));
        part(parts, c, -1.4, 25.6, 2.6, BLACK, new Vector3f(1.2f, 1.2f, 0.3f));
        part(parts, c, 0, 24.5, 2.6, BLACK, new Vector3f(0.8f, 1.6f, 0.3f));

        new BukkitRunnable() {
            int t = 0;
            Tornado steam = null;

            @Override
            public void run() {
                t++;
                if (t > 100 || !p.isOnline()) {
                    for (BlockDisplay d : parts) {
                        Fx.remove(d);
                    }
                    if (steam != null) {
                        steam.remove();
                    }
                    Shapes.shockwave(plugin, c.clone().add(0, 1, 0), 8.0, 14, GLASS, 0.6f, 10);
                    cancel();
                    return;
                }
                if (t < 30 && t % 5 == 0) {
                    Fx.p(c.clone().add(0, 14, 0), Particle.CLOUD, 30, 5.0, null);
                }
                if (t == 30) {
                    steam = new Tornado(c, GLASS, CORE, 12, 6, 26.0, 7.0, 13.0, 1.2f);
                    Location top = c.clone().add(0, 12, 0);
                    Orb.explode(plugin, top, WHITE, GLASS, 3f, 9f, 10);
                    Shapes.shockwave(plugin, c.clone().add(0, 1, 0), 16.0, 20, Material.ORANGE_CONCRETE.createBlockData(), 0.7f, 12);
                    Shapes.shockwave(plugin, c.clone().add(0, 1, 0), 10.0, 16, WHITE, 0.6f, 9);
                    Fx.sphere(c.clone().add(0, 8, 0), 12.0, 120, Particle.CLOUD, null);
                    w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.5f);
                    w.playSound(c, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 2f, 0.7f);
                    for (LivingEntity e : Targets.near(p, c, 13)) {
                        Vector push = e.getLocation().toVector().subtract(c.toVector());
                        if (push.lengthSquared() < 0.01) {
                            push = new Vector(0, 1, 0);
                        }
                        push.normalize().multiply(2.0);
                        push.setY(0.8);
                        e.setVelocity(push);
                        Targets.hurt(p, e, 14.0);
                        e.setFireTicks(80);
                    }
                }
                if (steam != null) {
                    steam.update(c, t * 0.2);
                }
                if (t > 30 && t % 10 == 0 && t <= 90) {
                    Fx.p(c.clone().add(0, 3, 0), Particle.CLOUD, 25, 4.0, null);
                    for (LivingEntity e : Targets.near(p, c, 9)) {
                        Targets.hurt(p, e, 2.0);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Effets 3D permanents et sur coups ----------
    private static final java.util.List<AuraSpec> AURAS = java.util.List.of(
            new AuraSpec(Material.YELLOW_CONCRETE, new Vector3f(0.2f), 5, 1.2, 0.2, 1.4),
            new AuraSpec(Material.WHITE_STAINED_GLASS, new Vector3f(0.3f), 6, 0.9, -0.22, 0.5));

    @Override
    public java.util.List<AuraSpec> auras() {
        return AURAS;
    }

    @Override
    public void onHit(Player attacker, LivingEntity victim) {
        Location c = victim.getBoundingBox().getCenter().toLocation(victim.getWorld());
        Shapes.discRing(plugin, c, new Vector(0, 1, 0), 1.7, 8, YELLOW, 0.2f, 5);
        Fx.p(c, Particle.CLOUD, 6, 0.4, null);
    }

    @Override
    public void onKill(Player killer, Player victim) {
        super.onKill(killer, victim);
        Location c = victim.getLocation().add(0, 1, 0);
        Orb.explode(plugin, c, WHITE, GLASS, 1.0f, 5f, 8);
        Shapes.shockwave(plugin, c, 4.5, 12, YELLOW, 0.4f, 8);
    }
}
