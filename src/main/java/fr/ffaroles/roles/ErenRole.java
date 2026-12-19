package fr.ffaroles.roles;

import fr.ffaroles.AuraSpec;
import fr.ffaroles.FFARolesPlugin;
import fr.ffaroles.Role;
import fr.ffaroles.fx.Tornado;
import fr.ffaroles.fx.Fx;
import fr.ffaroles.fx.Orb;
import fr.ffaroles.fx.Rig;
import fr.ffaroles.fx.Shapes;
import fr.ffaroles.util.Announce;
import fr.ffaroles.util.Targets;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

/** Eren : poing de Titan geant, regeneration a la vapeur, transformation en Titan d'attaque. */
public final class ErenRole extends Role {

    private static final BlockData SKIN = Material.WHITE_TERRACOTTA.createBlockData();
    private static final BlockData MUSCLE = Material.RED_TERRACOTTA.createBlockData();
    private static final BlockData STEAM = Material.WHITE_STAINED_GLASS.createBlockData();
    private static final BlockData HAIR = Material.BLACK_CONCRETE.createBlockData();
    private static final BlockData TEETH = Material.WHITE_CONCRETE.createBlockData();
    private static final BlockData EYES = Material.LIME_CONCRETE.createBlockData();
    private static final float S = 2.4f;

    public ErenRole(FFARolesPlugin plugin) {
        super(plugin, "eren", "Eren", "Attack on Titan", NamedTextColor.DARK_GREEN, Material.BLAZE_POWDER,
                "Poing de Titan", 7, "Régénération", 14, "Titan d'attaque", "");
        describe("Un poing de Titan géant s'abat devant toi : dégâts de zone et ennemis projetés.",
                "Vapeur de régénération : tu récupères 3 cœurs et gagnes Résistance et Régénération.",
                "Transformation en Titan d'attaque pendant 15 secondes : force, résistance et piétinement qui blesse tout autour.");
    }

    // ---------- Poing de Titan : un poing 3D geant qui s'abat ----------
    @Override
    public boolean ability1(Player p) {
        Location start = p.getLocation().clone();
        Vector fwd = Targets.flatForward(p);
        World w = p.getWorld();
        w.playSound(start, Sound.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 0.5f);

        Rig fist = new Rig();
        fist.add(start, SKIN, new Vector3f(2.2f, 1.3f, 2.2f), new Vector(0, 0, 0));
        for (int i = 0; i < 4; i++) {
            fist.add(start, SKIN, new Vector3f(0.5f, 0.55f, 1.2f), new Vector(-0.8 + i * 0.53, 0.05, 1.55));
        }
        fist.add(start, SKIN, new Vector3f(0.6f, 0.6f, 1.1f), new Vector(-1.3, 0.3, 0.4));
        fist.add(start, MUSCLE, new Vector3f(1.5f, 1.5f, 3.2f), new Vector(0, 0.2, -2.6));

        Location impact = start.clone().add(fwd.clone().multiply(5.5));
        impact.setY(Targets.groundY(impact));

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                double k = Math.min(1.0, t / 6.0);
                Location pos = start.clone().add(fwd.clone().multiply(2.0 + 3.5 * k));
                pos.setY(start.getY() + 7.0 * (1.0 - k) + 0.8);
                pos.setYaw(start.getYaw());
                fist.move(pos);
                if (t == 6) {
                    w.playSound(impact, Sound.ENTITY_GENERIC_EXPLODE, 1.5f, 0.6f);
                    Location c = impact.clone().add(0, 1, 0);
                    Shapes.shockwave(plugin, impact.clone().add(0, 0.6, 0), 6.0, 14, SKIN, 0.6f, 8);
                    Orb.explode(plugin, c, TEETH, STEAM, 1.0f, 5f, 6);
                    Fx.p(c, Particle.CLOUD, 40, 2.0, null);
                    for (LivingEntity e : Targets.near(p, impact, 5.2)) {
                        Vector push = e.getLocation().toVector().subtract(impact.toVector());
                        if (push.lengthSquared() < 0.01) {
                            push = fwd.clone();
                        }
                        push.normalize().multiply(1.4);
                        push.setY(0.7);
                        e.setVelocity(push);
                        Targets.hurt(p, e, 8.0);
                    }
                }
                if (t >= 12 || !p.isOnline()) {
                    fist.remove();
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
        return true;
    }

    // ---------- Regeneration : vapeur ----------
    @Override
    public boolean ability2(Player p) {
        AttributeInstance max = p.getAttribute(Attribute.MAX_HEALTH);
        double maxHealth = max != null ? max.getValue() : 20.0;
        p.setHealth(Math.min(maxHealth, p.getHealth() + 6.0));
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 80, 1, false, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 60, 1, false, true));
        Location l = p.getLocation();
        p.getWorld().playSound(l, Sound.ENTITY_BLAZE_SHOOT, 1.2f, 0.5f);
        Shapes.pillar(plugin, l, STEAM, 2.0f, 5f, 5, 16);
        Shapes.shockwave(plugin, l.clone().add(0, 1, 0), 3.5, 10, STEAM, 0.3f, 8);
        Fx.p(l.clone().add(0, 1, 0), Particle.CLOUD, 40, 0.8, null);
        return true;
    }

    private static void part(Rig rig, Location base, BlockData data, float sx, float sy, float sz,
                             double ox, double oy, double oz) {
        rig.add(base, data, new Vector3f(sx * S, sy * S, sz * S), new Vector(ox * S, oy * S, oz * S));
    }

    // ---------- Titan d'attaque : un Titan geant autour du joueur ----------
    @Override
    public void ultimate(Player p) {
        Announce.ultimate(p, getName(), NamedTextColor.DARK_GREEN, "TITAN D'ATTAQUE", "Eren se transforme");
        World w = p.getWorld();
        Location l = p.getLocation().clone();
        w.strikeLightningEffect(l);
        w.playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.5f);
        w.playSound(l, Sound.ENTITY_ENDER_DRAGON_GROWL, 1.5f, 0.5f);
        Shapes.shockwave(plugin, l.clone().add(0, 1, 0), 8.0, 14, STEAM, 0.7f, 12);
        Orb.explode(plugin, l.clone().add(0, 1.5, 0), TEETH, STEAM, 1.5f, 6f, 10);

        p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 300, 0, false, false));
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 300, 1, false, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 300, 1, false, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 300, 0, false, true));

        Rig titan = new Rig();
        part(titan, l, MUSCLE, 0.7f, 1.6f, 0.8f, 0.45, 0.8, 0);
        part(titan, l, MUSCLE, 0.7f, 1.6f, 0.8f, -0.45, 0.8, 0);
        part(titan, l, MUSCLE, 1.7f, 1.8f, 0.9f, 0, 2.5, 0);
        part(titan, l, MUSCLE, 0.6f, 1.7f, 0.6f, 1.25, 2.5, 0);
        part(titan, l, MUSCLE, 0.6f, 1.7f, 0.6f, -1.25, 2.5, 0);
        part(titan, l, SKIN, 0.7f, 0.5f, 0.7f, 1.25, 1.5, 0);
        part(titan, l, SKIN, 0.7f, 0.5f, 0.7f, -1.25, 1.5, 0);
        part(titan, l, SKIN, 0.95f, 1.0f, 0.95f, 0, 3.9, 0);
        part(titan, l, HAIR, 1.05f, 0.3f, 1.05f, 0, 4.5, 0);
        part(titan, l, HAIR, 1.0f, 1.0f, 0.25f, 0, 3.95, -0.6);
        part(titan, l, EYES, 0.16f, 0.16f, 0.06f, 0.22, 4.0, 0.5);
        part(titan, l, EYES, 0.16f, 0.16f, 0.06f, -0.22, 4.0, 0.5);
        part(titan, l, TEETH, 0.6f, 0.14f, 0.08f, 0, 3.55, 0.5);
        titan.move(l);
        Tornado steam = new Tornado(l, STEAM, TEETH, 6, 4, 9.0, 3.2, 5.0, 0.8f);

        new BukkitRunnable() {
            int t = 0;

            @Override
            public void run() {
                t++;
                if (t > 300 || !p.isOnline() || p.isDead()) {
                    titan.remove();
                    steam.remove();
                    if (p.isOnline()) {
                        p.removePotionEffect(PotionEffectType.INVISIBILITY);
                        Shapes.shockwave(plugin, p.getLocation().add(0, 1, 0), 6.0, 12, STEAM, 0.6f, 10);
                    }
                    cancel();
                    return;
                }
                Location loc = p.getLocation();
                titan.move(loc);
                steam.update(loc, t * 0.2);
                Fx.p(loc.clone().add(0, 9.5, 0), Particle.CLOUD, 3, 0.8, null);
                if (t % 12 == 0) {
                    Shapes.discRing(plugin, loc.clone().add(0, 0.3, 0), new Vector(0, 1, 0), 4.5, 12, SKIN, 0.4f, 6);
                    for (LivingEntity e : Targets.near(p, loc, 5.0)) {
                        Vector push = e.getLocation().toVector().subtract(loc.toVector());
                        if (push.lengthSquared() < 0.01) {
                            push = new Vector(0, 1, 0);
                        }
                        push.normalize().multiply(0.9);
                        push.setY(0.4);
                        e.setVelocity(push);
                        Targets.hurt(p, e, 4.0);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // ---------- Effets 3D permanents et sur coups ----------
    private static final java.util.List<AuraSpec> AURAS = java.util.List.of(
            new AuraSpec(Material.WHITE_STAINED_GLASS, new Vector3f(0.3f), 6, 1.1, 0.2, 0.4),
            new AuraSpec(Material.LIME_CONCRETE, new Vector3f(0.14f), 3, 0.8, -0.3, 1.6));

    @Override
    public java.util.List<AuraSpec> auras() {
        return AURAS;
    }

    @Override
    public void onHit(Player attacker, LivingEntity victim) {
        Location c = victim.getBoundingBox().getCenter().toLocation(victim.getWorld());
        Shapes.shockwave(plugin, c, 1.6, 6, SKIN, 0.25f, 5);
        Fx.p(c, Particle.CLOUD, 8, 0.4, null);
    }

    @Override
    public void onKill(Player killer, Player victim) {
        super.onKill(killer, victim);
        Location l = victim.getLocation();
        Shapes.pillar(plugin, l, STEAM, 2.2f, 6f, 5, 16);
        Shapes.shockwave(plugin, l.clone().add(0, 1, 0), 5.0, 12, SKIN, 0.5f, 8);
    }
}
