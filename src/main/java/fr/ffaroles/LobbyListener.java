package fr.ffaroles;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Portail du spawn (entree instantanee dans l'arene) et protection des blocs du lobby. */
public final class LobbyListener implements Listener {

    private final FFARolesPlugin plugin;
    private final Map<UUID, Long> portalCooldown = new HashMap<>();

    public LobbyListener(FFARolesPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean locked(Location l, Player player) {
        SpawnManager spawn = plugin.getSpawnManager();
        return spawn.hasSpawn() && !spawn.isBuilding() && spawn.inHub(l)
                && (player == null || !player.hasPermission("ffaroles.admin"));
    }

    // ---------- Portail ----------

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock() || event.getTo() == null) {
            return;
        }
        Location to = event.getTo();
        if (to.getBlock().getType() != Material.NETHER_PORTAL
                && to.clone().add(0, 1, 0).getBlock().getType() != Material.NETHER_PORTAL) {
            return;
        }
        SpawnManager spawn = plugin.getSpawnManager();
        if (!spawn.hasSpawn() || !spawn.inHub(to)) {
            return;
        }
        Player player = event.getPlayer();
        long now = System.currentTimeMillis();
        Long last = portalCooldown.get(player.getUniqueId());
        if (last != null && now - last < 3000L) {
            return;
        }
        portalCooldown.put(player.getUniqueId(), now);
        plugin.getArenaManager().enter(player);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {
        SpawnManager spawn = plugin.getSpawnManager();
        if (spawn.hasSpawn() && spawn.inHub(event.getFrom())) {
            event.setCancelled(true);
        }
    }

    // ---------- Protection du lobby ----------

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (locked(event.getBlock().getLocation(), event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (locked(event.getBlock().getLocation(), event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (locked(event.getBlock().getLocation(), event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (locked(event.getBlock().getLocation(), event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        if (locked(event.getBlock().getLocation(), event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        SpawnManager spawn = plugin.getSpawnManager();
        event.blockList().removeIf(block -> spawn.hasSpawn() && spawn.inHub(block.getLocation()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        SpawnManager spawn = plugin.getSpawnManager();
        event.blockList().removeIf(block -> spawn.hasSpawn() && spawn.inHub(block.getLocation()));
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobSpawn(CreatureSpawnEvent event) {
        SpawnManager spawn = plugin.getSpawnManager();
        if (spawn.hasSpawn() && spawn.inHub(event.getLocation())
                && event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL) {
            event.setCancelled(true);
        }
    }
}
