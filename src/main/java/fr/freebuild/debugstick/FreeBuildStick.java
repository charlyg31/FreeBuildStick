package fr.freebuild.debugstick;

import fr.freebuild.debugstick.protection.Protections;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class FreeBuildStick extends JavaPlugin {
    private Protections protections;
    private FrozenBlocks frozen;

    @Override
    public void onLoad() {
        Protections.registerEarlyFlags(this);
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        protections = new Protections(this);
        frozen = new FrozenBlocks(this);
        getServer().getPluginManager().registerEvents(frozen, this);
        getServer().getPluginManager().registerEvents(new StickListener(this), this);
        protections.status().forEach(getLogger()::info);
    }

    Protections protections() { return protections; }
    FrozenBlocks frozen() { return frozen; }

    void logEdit(Player player, Block block, BlockData before, BlockData after) {
        if (!Bukkit.getPluginManager().isPluginEnabled("CoreProtect")) {
            return;
        }
        try {
            CoreProtectLog.log(player, block, before, after);
        } catch (RuntimeException | LinkageError e) {
            getLogger().log(Level.WARNING, "Modification non enregistrée dans CoreProtect", e);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 && sender instanceof Player player && player.hasPermission("freebuildstick.use")) {
            giveSelf(player);
            return true;
        }
        if (!sender.hasPermission("freebuildstick.admin")) {
            if (sender instanceof Player player && player.hasPermission("freebuildstick.use")) {
                player.sendMessage("Fais /fbstick pour obtenir un debug stick.");
            } else {
                sender.sendMessage("Tu n'as pas la permission.");
            }
            return true;
        }
        switch (args.length == 0 ? "" : args[0]) {
            case "give" -> {
                Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1])
                        : sender instanceof Player player ? player : null;
                if (target == null) {
                    sender.sendMessage("Joueur introuvable.");
                } else if (!target.getInventory().addItem(new ItemStack(Material.DEBUG_STICK)).isEmpty()) {
                    sender.sendMessage("Inventaire plein.");
                } else {
                    sender.sendMessage("Debug stick donné à " + target.getName() + ".");
                }
            }
            case "info" -> {
                protections.status().forEach(sender::sendMessage);
                if (sender instanceof Player player && player.getTargetBlockExact(6) instanceof Block block) {
                    sender.sendMessage(block.getBlockData().getAsString() + " | figé : " + frozen.contains(block));
                    protections.explain(player, block).forEach(sender::sendMessage);
                }
            }
            case "reload" -> {
                reloadConfig();
                sender.sendMessage("Configuration rechargée.");
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Un seul à la fois, pour ne pas remplir les inventaires et les coffres. */
    private void giveSelf(Player player) {
        if (player.getInventory().contains(Material.DEBUG_STICK)) {
            player.sendMessage("Tu as déjà un debug stick.");
        } else if (!player.getInventory().addItem(new ItemStack(Material.DEBUG_STICK)).isEmpty()) {
            player.sendMessage("Inventaire plein.");
        } else {
            player.sendMessage("Voilà ton debug stick.");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("freebuildstick.admin")) {
            return List.of();
        }
        return args.length == 1 ? List.of("give", "info", "reload").stream()
                .filter(name -> name.startsWith(args[0])).toList() : null;
    }
}
