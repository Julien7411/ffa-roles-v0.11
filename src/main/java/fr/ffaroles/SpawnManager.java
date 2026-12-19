package fr.ffaroles;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

/** Spawn : emplacement du lobby (vrais blocs), zone protegee, point d'arrivee et garde-fou du vide. */
public final class SpawnManager {

    private final FFARolesPlugin plugin;
    private final LobbyBuilder builder;
    private Location spawn;
    private boolean air;
    private BukkitTask guardTask;

    public SpawnManager(FFARolesPlugin plugin) {
        this.plugin = plugin;
        this.builder = new LobbyBuilder(plugin);
    }

    // ---------- Config / acces ----------

    public void load() {
        FileConfiguration cfg = plugin.getConfig();
        air = cfg.getBoolean("spawn.air", false);
        String worldName = cfg.getString("spawn.world");
        if (worldName != null) {
            World world = Bukkit.getWorld(worldName);
            if (world != null) {
                spawn = new Location(world, cfg.getDouble("spawn.x"), cfg.getDouble("spawn.y"), cfg.getDouble("spawn.z"), 180f, 0f);
            }
        }
        if (hasSpawn() && air) {
            startGuard();
        }
    }

    public boolean hasSpawn() {
        return spawn != null && spawn.getWorld() != null;
    }

    /** Centre du lobby (le sol est un bloc en dessous). */
    public Location getSpawn() {
        return spawn == null ? null : spawn.clone();
    }

    /** Point ou les joueurs arrivent : sur la place d'entree, face au portail. */
    public Location spawnPoint() {
        Location l = spawn.clone().add(0, 0, LobbyBuilder.SPAWN_Z);
        l.setYaw(180f);
        l.setPitch(0f);
        return l;
    }

    public boolean isAir() {
        return air;
    }

    public boolean teleportOnJoin() {
        return plugin.getConfig().getBoolean("spawn.teleport-on-join", true);
    }

    public boolean isBuilding() {
        return builder.isRunning();
    }

    /** Definit le lobby ici et le construit en vrais blocs. inAir : ile flottante avec dessous en roche. */
    public void setSpawn(Location where, boolean inAir, Player admin) {
        if (builder.isRunning()) {
            admin.sendMessage(Component.text("Une construction est déjà en cours.", NamedTextColor.RED));
            return;
        }
        stopGuard();
        air = inAir;
        spawn = new Location(where.getWorld(), where.getBlockX() + 0.5, Math.floor(where.getY()), where.getBlockZ() + 0.5, 180f, 0f);
        FileConfiguration cfg = plugin.getConfig();
        cfg.set("spawn.world", spawn.getWorld().getName());
        cfg.set("spawn.x", spawn.getX());
        cfg.set("spawn.y", spawn.getY());
        cfg.set("spawn.z", spawn.getZ());
        cfg.set("spawn.air", air);
        plugin.saveConfig();
        builder.build(spawn, air, () -> {
            if (air) {
                startGuard();
            }
            plugin.getArenaManager().applyBorder();
            if (admin.isOnline()) {
                admin.teleport(spawnPoint());
                admin.sendMessage(Component.text("Spawn construit : te voilà sur la place d'arrivée.", NamedTextColor.GREEN));
            }
        });
    }

    public void teleport(Player player) {
        if (hasSpawn()) {
            player.teleport(spawnPoint());
        }
    }

    // ---------- Zone du lobby ----------

    /** Le point est-il dans la zone du lobby (boite autour du spawn) ? */
    public boolean inHub(Location l) {
        if (!hasSpawn() || l.getWorld() == null || !l.getWorld().equals(spawn.getWorld())) {
            return false;
        }
        double dx = l.getX() - spawn.getX();
        double dz = l.getZ() - spawn.getZ();
        double dy = l.getY() - spawn.getY();
        return Math.abs(dx) <= LobbyBuilder.HALF_X + 2 && dz >= -LobbyBuilder.NORTH - 2 && dz <= LobbyBuilder.SOUTH + 2
                && dy >= -30 && dy <= 40;
    }

    /** Meme test mais sans tenir compte de la hauteur. */
    public boolean inHubColumn(World world, double x, double z) {
        if (!hasSpawn() || !world.equals(spawn.getWorld())) {
            return false;
        }
        double dx = x - spawn.getX();
        double dz = z - spawn.getZ();
        return Math.abs(dx) <= LobbyBuilder.HALF_X + 2 && dz >= -LobbyBuilder.NORTH - 2 && dz <= LobbyBuilder.SOUTH + 2;
    }

    /** Zone protegee : pas de degats, pas de pouvoirs. */
    public boolean inSafeZone(Location l) {
        return inHub(l);
    }

    // ---------- Garde-fou du vide (lobby dans les airs) ----------

    private void startGuard() {
        stopGuard();
        guardTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!hasSpawn()) {
                    return;
                }
                World world = spawn.getWorld();
                for (Player player : world.getPlayers()) {
                    Location l = player.getLocation();
                    double dx = l.getX() - spawn.getX();
                    double dz = l.getZ() - spawn.getZ();
                    if (Math.sqrt(dx * dx + dz * dz) > 120) {
                        continue;
                    }
                    if (l.getY() < world.getMinHeight() + 3) {
                        player.setFallDistance(0f);
                        player.teleport(spawnPoint());
                        player.sendMessage(Component.text("Tu es tombé dans le vide : retour au spawn.", NamedTextColor.GRAY));
                        continue;
                    }
                    boolean hasSlow = player.hasPotionEffect(PotionEffectType.SLOW_FALLING);
                    if (hasSlow && player.isOnGround()) {
                        player.removePotionEffect(PotionEffectType.SLOW_FALLING);
                    } else if (!inHub(l) && l.getY() < spawn.getY() && l.getY() > spawn.getY() - 140
                            && player.getFallDistance() > 2f && !hasSlow) {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 600, 0, false, false));
                    }
                }
            }
        }.runTaskTimer(plugin, 10L, 10L);
    }

    private void stopGuard() {
        if (guardTask != null) {
            guardTask.cancel();
            guardTask = null;
        }
    }

    public void shutdown() {
        stopGuard();
        builder.shutdown();
    }
}
