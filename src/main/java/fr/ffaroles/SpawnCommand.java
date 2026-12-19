package fr.ffaroles;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /setspawn (admin) construit le hub 3D ici, /spawn y ramene le joueur. */
public final class SpawnCommand implements CommandExecutor {

    private final FFARolesPlugin plugin;

    public SpawnCommand(FFARolesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Commande reservee aux joueurs.");
            return true;
        }
        SpawnManager spawn = plugin.getSpawnManager();
        if (command.getName().equalsIgnoreCase("arena")) {
            ArenaReset reset = plugin.getArenaReset();
            if (args.length > 0 && args[0].equalsIgnoreCase("reset")) {
                if (!player.hasPermission("ffaroles.admin")) {
                    player.sendMessage(Component.text("Tu n'as pas la permission.", NamedTextColor.RED));
                    return true;
                }
                if (reset.trackedCount() == 0) {
                    player.sendMessage(Component.text("L'arène est déjà propre : aucun bloc modifié.", NamedTextColor.GRAY));
                } else {
                    reset.resetNow();
                }
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("kit")) {
                if (!player.hasPermission("ffaroles.admin")) {
                    player.sendMessage(Component.text("Tu n'as pas la permission.", NamedTextColor.RED));
                    return true;
                }
                plugin.getKitManager().give(player);
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("generate")) {
                if (!player.hasPermission("ffaroles.admin")) {
                    player.sendMessage(Component.text("Tu n'as pas la permission.", NamedTextColor.RED));
                    return true;
                }
                Integer height = null;
                long seed = ArenaGenerator.randomSeed();
                if (args.length > 1) {
                    try {
                        height = Integer.parseInt(args[1]);
                    } catch (NumberFormatException e) {
                        player.sendMessage(Component.text("Utilisation : /arena generate [hauteur] [graine]", NamedTextColor.RED));
                        return true;
                    }
                }
                if (args.length > 2) {
                    try {
                        seed = Long.parseLong(args[2]);
                    } catch (NumberFormatException e) {
                        seed = args[2].hashCode();
                    }
                }
                plugin.getArenaGenerator().start(player, seed, height);
                return true;
            }
            int seconds = reset.getSecondsLeft();
            player.sendMessage(Component.text(String.format("Prochaine réinitialisation dans %d:%02d. Blocs modifiés : %d. Bordure : %d blocs.",
                    seconds / 60, seconds % 60, reset.trackedCount(), plugin.getArenaManager().size()), NamedTextColor.GRAY));
            player.sendMessage(Component.text("Admin : /arena reset, /arena generate [hauteur] [graine], /arena kit.", NamedTextColor.DARK_GRAY));
            return true;
        }
        if (command.getName().equalsIgnoreCase("setarena")) {
            if (!player.hasPermission("ffaroles.admin")) {
                player.sendMessage(Component.text("Tu n'as pas la permission.", NamedTextColor.RED));
                return true;
            }
            Integer size = null;
            if (args.length > 0) {
                try {
                    size = Math.max(50, Math.min(5000, Integer.parseInt(args[0])));
                } catch (NumberFormatException e) {
                    player.sendMessage(Component.text("Utilisation : /setarena [taille]", NamedTextColor.RED));
                    return true;
                }
            }
            plugin.getArenaManager().setCenter(player.getLocation(), size);
            player.sendMessage(Component.text("Centre de l'arène défini ici. Bordure : "
                    + plugin.getArenaManager().size() + " blocs.", NamedTextColor.GREEN));
            if (spawn.hasSpawn() && spawn.getSpawn().getWorld().equals(player.getWorld())) {
                double dx = spawn.getSpawn().getX() - player.getLocation().getX();
                double dz = spawn.getSpawn().getZ() - player.getLocation().getZ();
                if (Math.sqrt(dx * dx + dz * dz) > plugin.getArenaManager().size() / 2.0) {
                    player.sendMessage(Component.text("Attention : le spawn est en dehors de la bordure !", NamedTextColor.RED));
                }
            }
            return true;
        }
        if (command.getName().equalsIgnoreCase("setspawn")) {
            if (!player.hasPermission("ffaroles.admin")) {
                player.sendMessage(Component.text("Tu n'as pas la permission.", NamedTextColor.RED));
                return true;
            }
            boolean air = args.length > 0 && args[0].equalsIgnoreCase("air");
            Location target = player.getLocation().clone();
            if (air) {
                int height = 50;
                if (args.length > 1) {
                    try {
                        height = Integer.parseInt(args[1]);
                    } catch (NumberFormatException e) {
                        player.sendMessage(Component.text("Utilisation : /setspawn air [hauteur]", NamedTextColor.RED));
                        return true;
                    }
                }
                height = Math.max(10, Math.min(300, height));
                double maxY = player.getWorld().getMaxHeight() - 30;
                target.setY(Math.min(target.getY() + height, maxY));
            }
            spawn.setSpawn(target, air, player);
            player.sendMessage(Component.text(air
                    ? "Construction du spawn dans les airs lancée (environ 10 secondes), tu seras téléporté dessus à la fin."
                    : "Construction du spawn lancée ici (environ 10 secondes). Mets-toi sur un terrain dégagé d'environ 45 x 50 blocs.", NamedTextColor.GREEN));
            return true;
        }
        if (!spawn.hasSpawn()) {
            player.sendMessage(Component.text("Aucun spawn n'est defini.", NamedTextColor.RED));
            return true;
        }
        spawn.teleport(player);
        return true;
    }
}
