package fr.ffaroles;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Axis;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.data.type.WallSign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Construit le spawn en VRAIS blocs (aucune entite) : cour pavee, bassins, jardin de cerisiers, 8 niches avec lutrin
 * (livre des pouvoirs) et panneaux, et un portail d'obsidienne vers l'arene. Nord = portail (z negatif), sud = entree.
 */
public final class LobbyBuilder {

    public static final int HALF_X = 20;
    public static final int NORTH = 32;
    public static final int SOUTH = 16;
    public static final int PORTAL_Z = -29;
    public static final int SPAWN_Z = 9;

    private final FFARolesPlugin plugin;
    private BukkitTask task;
    private boolean running;

    private World world;
    private int ox;
    private int oz;
    private int y0;
    private boolean air;
    private long seed;

    public LobbyBuilder(FFARolesPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isRunning() {
        return running;
    }

    public void shutdown() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        running = false;
    }

    // ---------- Outils ----------

    private static double hash(long s, int x, int z) {
        long h = s ^ ((long) x * 0x9E3779B97F4A7C15L) ^ ((long) z * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * (1.0 / (1L << 53));
    }

    private Block block(int dx, int y, int dz) {
        return world.getBlockAt(ox + dx, y, oz + dz);
    }

    private void put(int dx, int y, int dz, Material material) {
        if (y < world.getMinHeight() || y >= world.getMaxHeight()) {
            return;
        }
        block(dx, y, dz).setType(material, false);
    }

    private void putData(int dx, int y, int dz, BlockData data) {
        if (y < world.getMinHeight() || y >= world.getMaxHeight()) {
            return;
        }
        block(dx, y, dz).setBlockData(data, false);
    }

    private static Material concrete(NamedTextColor color) {
        if (color == NamedTextColor.AQUA) {
            return Material.LIGHT_BLUE_CONCRETE;
        }
        if (color == NamedTextColor.DARK_RED) {
            return Material.RED_TERRACOTTA;
        }
        if (color == NamedTextColor.RED) {
            return Material.RED_CONCRETE;
        }
        if (color == NamedTextColor.DARK_GRAY) {
            return Material.BLACK_CONCRETE;
        }
        if (color == NamedTextColor.GOLD) {
            return Material.ORANGE_CONCRETE;
        }
        if (color == NamedTextColor.YELLOW) {
            return Material.YELLOW_CONCRETE;
        }
        if (color == NamedTextColor.GREEN) {
            return Material.LIME_CONCRETE;
        }
        if (color == NamedTextColor.DARK_GREEN) {
            return Material.GREEN_CONCRETE;
        }
        if (color == NamedTextColor.BLUE || color == NamedTextColor.DARK_BLUE) {
            return Material.BLUE_CONCRETE;
        }
        if (color == NamedTextColor.LIGHT_PURPLE || color == NamedTextColor.DARK_PURPLE) {
            return Material.PURPLE_CONCRETE;
        }
        return Material.WHITE_CONCRETE;
    }

    // ---------- Sol ----------

    private boolean isPool(int dx, int dz) {
        int ax = Math.abs(dx);
        return ax >= 4 && ax <= 6 && dz >= -26 && dz <= 0;
    }

    private Material floorMaterial(int dx, int dz) {
        int ax = Math.abs(dx);
        // plaza d'arrivee et couloirs lateraux
        if (dz >= 2) {
            if (dz == 2 || dz == SOUTH - 1 || ax == 13) {
                return Material.RED_NETHER_BRICKS;
            }
            double d = Math.hypot(dx, dz - SPAWN_Z);
            if (d < 1.8) {
                return Material.GOLD_BLOCK;
            }
            if (d < 3.4) {
                return Material.POLISHED_BLACKSTONE;
            }
            if (ax <= 13) {
                return ((dx + dz) & 1) == 0 ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS;
            }
            return ((dx + dz) & 1) == 0 ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS;
        }
        // hall du portail
        if (dz <= -23) {
            if (ax <= 7) {
                return ((dx + dz) & 1) == 0 ? Material.POLISHED_BLACKSTONE : Material.POLISHED_BLACKSTONE_BRICKS;
            }
        }
        // allee centrale
        if (ax <= 3) {
            if (dx == 0) {
                return Material.GOLD_BLOCK;
            }
            if (ax == 3) {
                return Material.RED_NETHER_BRICKS;
            }
            return (dz & 1) == 0 ? Material.POLISHED_BLACKSTONE : Material.POLISHED_BLACKSTONE_BRICKS;
        }
        if (ax == 7 && dz >= -26) {
            return Material.SMOOTH_QUARTZ;
        }
        if (ax <= 13) {
            return Material.GRASS_BLOCK;
        }
        return ((dx + dz) & 1) == 0 ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS;
    }

    private void buildColumn(int dx, int dz) {
        Material top = floorMaterial(dx, dz);
        boolean pool = isPool(dx, dz) && dz < 2;
        int depth = 3;
        if (air) {
            double u = Math.max(Math.abs(dx) / (double) (HALF_X + 2), Math.abs(dz + 8) / 26.0);
            u = Math.min(1.0, u);
            depth = 3 + (int) Math.round(18.0 * Math.pow(1.0 - u, 1.6) + 2.0 * hash(seed, dx, dz));
        }
        for (int y = y0 - depth; y <= y0; y++) {
            Material m;
            if (y == y0) {
                m = top;
            } else if (y >= y0 - 2) {
                m = Material.STONE_BRICKS;
            } else {
                double r = hash(seed + 3, dx * 7 + y, dz);
                m = r < 0.55 ? Material.DEEPSLATE : (r < 0.8 ? Material.TUFF : (r < 0.95 ? Material.BLACKSTONE : Material.CRYING_OBSIDIAN));
            }
            put(dx, y, dz, m);
        }
        if (pool) {
            put(dx, y0 - 1, dz, Material.SEA_LANTERN);
            put(dx, y0, dz, Material.WATER);
        }
        int existing = world.getHighestBlockYAt(ox + dx, oz + dz);
        int to = air ? y0 + 24 : Math.min(y0 + 24, existing);
        for (int y = y0 + 1; y <= to; y++) {
            Block b = block(dx, y, dz);
            if (b.getType() != Material.AIR) {
                b.setType(Material.AIR, false);
            }
        }
        if (top == Material.GRASS_BLOCK && !pool) {
            double r = hash(seed + 9, dx, dz);
            if (r < 0.10) {
                Material[] flowers = {Material.POPPY, Material.DANDELION, Material.ALLIUM, Material.AZURE_BLUET,
                        Material.CORNFLOWER, Material.PINK_TULIP, Material.LILY_OF_THE_VALLEY, Material.OXEYE_DAISY};
                put(dx, y0 + 1, dz, flowers[(int) (hash(seed + 10, dx, dz) * flowers.length)]);
            } else if (r < 0.28) {
                put(dx, y0 + 1, dz, Material.SHORT_GRASS);
            }
        }
    }

    // ---------- Murs ----------

    private void wallColumn(int dx, int dz, int along) {
        boolean pillar = Math.floorMod(along, 6) == 0;
        put(dx, y0 + 1, dz, Material.POLISHED_BLACKSTONE_BRICKS);
        for (int dy = 2; dy <= 6; dy++) {
            double r = hash(seed + 21, dx * 13 + dy, dz);
            put(dx, y0 + dy, dz, r < 0.12 ? Material.CRACKED_STONE_BRICKS : (r < 0.24 ? Material.MOSSY_STONE_BRICKS : Material.STONE_BRICKS));
        }
        put(dx, y0 + 7, dz, Material.DEEPSLATE_BRICKS);
        put(dx, y0 + 8, dz, Material.DEEPSLATE_BRICK_SLAB);
        if (pillar) {
            for (int dy = 1; dy <= 10; dy++) {
                put(dx, y0 + dy, dz, dy >= 9 ? Material.GILDED_BLACKSTONE : Material.POLISHED_BLACKSTONE_BRICKS);
            }
            put(dx, y0 + 11, dz, Material.LANTERN);
        }
    }

    private void walls() {
        for (int z = -NORTH; z <= SOUTH; z++) {
            wallColumn(-HALF_X, z, z);
            wallColumn(HALF_X, z, z);
        }
        for (int x = -HALF_X; x <= HALF_X; x++) {
            wallColumn(x, SOUTH, x);
            wallColumn(x, -NORTH, x);
        }
    }

    // ---------- Stations de roles ----------

    private ItemStack book(Role role) {
        ItemStack item = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) item.getItemMeta();
        meta.title(Component.text("Pouvoirs de " + role.getName()));
        meta.author(Component.text("FFA"));
        Component head = Component.text(role.getName() + "\n", NamedTextColor.BLACK, TextDecoration.BOLD)
                .append(Component.text(role.getUniverse() + "\n\n", NamedTextColor.DARK_GRAY))
                .append(Component.text(role.getPassive().isEmpty() ? "Pas de passif." : "Passif : " + role.getPassive(), NamedTextColor.BLACK));
        meta.addPages(head,
                page("Clic droit", role.getAbilityName(0), role.getCooldownSeconds(0) + " s de recharge", role.getAbilityDescription(0)),
                page("Accroupi + clic droit", role.getAbilityName(1), role.getCooldownSeconds(1) + " s de recharge", role.getAbilityDescription(1)),
                page("Touche F (ultime)", role.getUltimateName(), "jauge pleine : frappe, tue, charge", role.getUltimateDescription()));
        item.setItemMeta(meta);
        return item;
    }

    private Component page(String key, String name, String detail, String description) {
        return Component.text(key + "\n", NamedTextColor.DARK_GRAY)
                .append(Component.text(name + "\n", NamedTextColor.BLACK, TextDecoration.BOLD))
                .append(Component.text(detail + "\n\n", NamedTextColor.DARK_GRAY))
                .append(Component.text(description, NamedTextColor.BLACK));
    }

    private void sign(int dx, int y, int dz, BlockFace facing, Component... lines) {
        WallSign data = (WallSign) Material.CHERRY_WALL_SIGN.createBlockData();
        data.setFacing(facing);
        Block b = block(dx, y, dz);
        b.setBlockData(data, false);
        BlockState state = b.getState();
        if (state instanceof Sign sign) {
            SignSide side = sign.getSide(Side.FRONT);
            for (int i = 0; i < lines.length && i < 4; i++) {
                side.line(i, lines[i]);
            }
            sign.setWaxed(true);
            sign.update(true, false);
        }
    }

    private void lectern(int dx, int y, int dz, BlockFace facing, ItemStack book) {
        org.bukkit.block.data.type.Lectern data = (org.bukkit.block.data.type.Lectern) Material.LECTERN.createBlockData();
        data.setFacing(facing);
        data.setHasBook(true);
        Block b = block(dx, y, dz);
        b.setBlockData(data, false);
        BlockState state = b.getState();
        if (state instanceof org.bukkit.block.Lectern lectern) {
            lectern.getInventory().setItem(0, book);
            lectern.update(true, false);
        }
    }

    private static Component black(String text) {
        return Component.text(text, NamedTextColor.BLACK);
    }

    private void station(Role role, int side, int zc) {
        Material color = concrete(role.getColor());
        BlockFace inward = side < 0 ? BlockFace.EAST : BlockFace.WEST;
        for (int ax = 14; ax <= 19; ax++) {
            for (int dz = zc - 3; dz <= zc + 3; dz++) {
                boolean border = ax == 14 || dz == zc - 3 || dz == zc + 3;
                put(side * ax, y0, dz, border ? Material.POLISHED_BLACKSTONE : color);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int dy = 1; dy <= 5; dy++) {
                put(side * 14, y0 + dy, zc + s * 3, Material.POLISHED_BLACKSTONE_BRICKS);
            }
            put(side * 14, y0 + 6, zc + s * 3, Material.LANTERN);
            for (int ax = 14; ax <= 19; ax++) {
                put(side * ax, y0 + 5, zc + s * 3, Material.STRIPPED_CHERRY_LOG);
            }
        }
        for (int ax = 15; ax <= 19; ax += 2) {
            for (int dz = zc - 2; dz <= zc + 2; dz++) {
                put(side * ax, y0 + 5, dz, Material.CHERRY_SLAB);
            }
        }
        for (int dz = zc - 1; dz <= zc + 1; dz++) {
            put(side * HALF_X, y0 + 4, dz, color);
            put(side * HALF_X, y0 + 5, dz, color);
        }
        sign(side * 19, y0 + 3, zc, inward,
                Component.text(role.getName(), NamedTextColor.BLACK, TextDecoration.BOLD),
                Component.text(role.getUniverse().length() > 15 ? role.getUniverse().substring(0, 15) : role.getUniverse(), NamedTextColor.DARK_GRAY),
                black("Clic droit :"), black(role.getAbilityName(0)));
        sign(side * 19, y0 + 2, zc, inward,
                black("Accroupi+clic:"), black(role.getAbilityName(1)),
                black("Ultime (F) :"), black(role.getUltimateName()));
        lectern(side * 17, y0 + 1, zc, inward, book(role));
    }

    private void stations() {
        List<Role> roles = new ArrayList<>(plugin.getRoleManager().all());
        int[] zs = {-24, -16, -8, 0};
        for (int i = 0; i < roles.size() && i < 8; i++) {
            int side = i < 4 ? -1 : 1;
            station(roles.get(i), side, zs[i % 4]);
        }
    }

    // ---------- Portail ----------

    private void portal() {
        int z = PORTAL_Z;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dy = 1; dy <= 11; dy++) {
                put(dx, y0 + dy, z - 1, Material.POLISHED_BLACKSTONE_BRICKS);
                put(dx, y0 + dy, z - 2, Material.POLISHED_BLACKSTONE_BRICKS);
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = 0; dy <= 8; dy++) {
                boolean border = Math.abs(dx) == 3 || dy == 0 || dy == 8;
                if (border) {
                    boolean accent = (Math.abs(dx) == 3 && dy % 3 == 0) || (dy == 8 && dx % 2 == 0);
                    put(dx, y0 + dy, z, accent ? Material.CRYING_OBSIDIAN : Material.OBSIDIAN);
                }
            }
        }
        Orientable portalData = (Orientable) Material.NETHER_PORTAL.createBlockData();
        portalData.setAxis(Axis.X);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 1; dy <= 7; dy++) {
                putData(dx, y0 + dy, z, portalData);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            for (int dy = 1; dy <= 11; dy++) {
                put(s * 5, y0 + dy, z, dy % 4 == 0 ? Material.SEA_LANTERN : Material.QUARTZ_PILLAR);
            }
            put(s * 5, y0 + 12, z, Material.LANTERN);
            for (int dz = z + 1; dz <= z + 3; dz++) {
                put(s * 3, y0 + 1, dz, Material.SOUL_LANTERN);
            }
        }
        sign(0, y0 + 8, z + 1, BlockFace.SOUTH,
                Component.text("PORTAIL", NamedTextColor.DARK_RED, TextDecoration.BOLD),
                black("DE L'ARÈNE"), black("Rôle aléatoire"), black("Bonne chance !"));
    }

    // ---------- Decor ----------

    private void cherryTree(int dx, int dz) {
        int trunk = 5 + (int) (hash(seed + 15, dx, dz) * 3);
        for (int dy = 1; dy <= trunk; dy++) {
            put(dx, y0 + dy, dz, Material.CHERRY_LOG);
        }
        Leaves leaves = (Leaves) Material.CHERRY_LEAVES.createBlockData();
        leaves.setPersistent(true);
        int top = y0 + trunk;
        for (int ox2 = -3; ox2 <= 3; ox2++) {
            for (int oy = -2; oy <= 3; oy++) {
                for (int oz2 = -3; oz2 <= 3; oz2++) {
                    if (ox2 * ox2 + oy * oy * 1.6 + oz2 * oz2 > 10.5 || (ox2 == 0 && oz2 == 0 && oy <= 0)) {
                        continue;
                    }
                    Block b = block(dx + ox2, top + oy, dz + oz2);
                    if (b.getType() == Material.AIR) {
                        b.setBlockData(leaves, false);
                    }
                }
            }
        }
    }

    private void lamp(int dx, int dz) {
        for (int dy = 1; dy <= 4; dy++) {
            put(dx, y0 + dy, dz, Material.POLISHED_BLACKSTONE_WALL);
        }
        put(dx, y0 + 5, dz, Material.LANTERN);
    }

    private void decor() {
        int[] treeZ = {-22, -12, -3};
        for (int z : treeZ) {
            cherryTree(-10, z);
            cherryTree(10, z);
        }
        int[] lampZ = {-24, -16, -8, 0};
        for (int z : lampZ) {
            lamp(-7, z);
            lamp(7, z);
        }
        int[] plazaZ = {4, 14};
        for (int z : plazaZ) {
            lamp(-12, z);
            lamp(12, z);
        }
        // panneaux d'accueil sur le mur sud
        sign(-3, y0 + 3, SOUTH - 1, BlockFace.NORTH, Component.text("BIENVENUE", NamedTextColor.DARK_RED, TextDecoration.BOLD),
                black("sur le serveur"), black("FFA Rôles !"), black(""));
        sign(0, y0 + 3, SOUTH - 1, BlockFace.NORTH, black("Lis les pouvoirs"), black("des rôles sur"),
                black("les lutrins des"), black("niches latérales"));
        sign(3, y0 + 3, SOUTH - 1, BlockFace.NORTH, black("puis traverse"), black("le portail au"),
                black("nord pour aller"), black("dans l'arène !"));
    }

    // ---------- Lancement ----------

    /** origin : coin "centre" du spawn (le sol est a origin.y - 1). done : appele une fois tout construit. */
    public void build(Location origin, boolean inAir, Runnable done) {
        if (running) {
            return;
        }
        world = origin.getWorld();
        ox = origin.getBlockX();
        oz = origin.getBlockZ();
        y0 = origin.getBlockY() - 1;
        air = inAir;
        seed = 7919L * ox + 104729L * oz + y0;
        if (y0 - 26 < world.getMinHeight() || y0 + 26 >= world.getMaxHeight()) {
            Bukkit.broadcast(Component.text("Hauteur impossible pour le spawn : il faut au moins 26 blocs en dessous et 26 au-dessus.", NamedTextColor.RED));
            return;
        }
        List<int[]> columns = new ArrayList<>();
        for (int dx = -HALF_X - 1; dx <= HALF_X + 1; dx++) {
            for (int dz = -NORTH - 1; dz <= SOUTH + 1; dz++) {
                columns.add(new int[]{dx, dz});
            }
        }
        List<Runnable> jobs = new ArrayList<>();
        jobs.add(this::walls);
        jobs.add(this::stations);
        jobs.add(this::portal);
        jobs.add(this::decor);
        int perTick = Math.max(20, plugin.getConfig().getInt("spawn.build-columns-per-tick", 60));

        running = true;
        Bukkit.broadcast(Component.text("🛠 Construction du nouveau spawn en cours...", NamedTextColor.GOLD));
        task = new BukkitRunnable() {
            int index = 0;
            int jobIndex = 0;

            @Override
            public void run() {
                if (index < columns.size()) {
                    int end = Math.min(columns.size(), index + perTick);
                    for (; index < end; index++) {
                        int[] c = columns.get(index);
                        buildColumn(c[0], c[1]);
                    }
                    return;
                }
                if (jobIndex < jobs.size()) {
                    jobs.get(jobIndex++).run();
                    return;
                }
                cancel();
                running = false;
                task = null;
                Bukkit.broadcast(Component.text("✔ Spawn construit !", NamedTextColor.GREEN));
                if (done != null) {
                    done.run();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }
}
