package fr.freebuild.debugstick.protection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Il faut être dans une zone qui autorise, et qu'aucune protection ne refuse. En panne = refus. */
public final class Protections {
    private static final long LOG_INTERVAL_MS = 60_000;

    private final Plugin plugin;
    private final Map<String, Protection> installed = new LinkedHashMap<>();
    private long lastError;

    public Protections(Plugin plugin) {
        this.plugin = plugin;
        boolean flagDefault = plugin.getConfig().getBoolean("flag-par-defaut", true);
        hook("WorldGuard", () -> new WorldGuardProtection());
        hook("PlotSquared", () -> new PlotSquaredProtection(flagDefault));
        hook("RedProtect", () -> new RedProtectProtection(flagDefault, plugin.getLogger()));
        hook("BentoBox", () -> new BentoBoxProtection(plugin, flagDefault));
    }

    /** À appeler dans onLoad. En cas d'échec, hook() constatera l'absence du flag et refusera tout. */
    public static void registerEarlyFlags(Plugin plugin) {
        if (Bukkit.getPluginManager().getPlugin("WorldGuard") == null) {
            return;
        }
        try {
            WorldGuardProtection.registerFlag();
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.SEVERE, "Flag WorldGuard non enregistré", e);
        }
    }

    private void hook(String name, Supplier<Protection> factory) {
        if (Bukkit.getPluginManager().getPlugin(name) == null) {
            return;
        }
        Protection protection = null;
        try {
            protection = factory.get();
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.SEVERE, name + " est installé mais illisible : le stick refusera tout", e);
        }
        installed.put(name, protection);
    }

    public Verdict check(Player player, Block block) {
        for (String required : plugin.getConfig().getStringList("protections-obligatoires")) {
            if (!Bukkit.getPluginManager().isPluginEnabled(required)) {
                return Verdict.DENIED;
            }
        }
        Verdict result = Verdict.OUTSIDE;
        for (String name : installed.keySet()) {
            Verdict verdict = check(name, player, block);
            if (verdict.compareTo(result) < 0) {
                result = verdict;
            }
        }
        return result;
    }

    private Verdict check(String name, Player player, Block block) {
        Protection protection = installed.get(name);
        if (protection == null || !Bukkit.getPluginManager().isPluginEnabled(name)) {
            return Verdict.DENIED;
        }
        try {
            return protection.check(player, block);
        } catch (RuntimeException | LinkageError e) {
            long now = System.currentTimeMillis();
            if (now - lastError > LOG_INTERVAL_MS) {
                lastError = now;
                plugin.getLogger().log(Level.SEVERE, name + " a échoué : modification refusée", e);
            }
            return Verdict.DENIED;
        }
    }

    public List<String> status() {
        List<String> lines = new ArrayList<>();
        installed.forEach((name, protection) -> lines.add(name + " : "
                + (protection != null && Bukkit.getPluginManager().isPluginEnabled(name) ? "reconnu" : "EN PANNE, tout est refusé")));
        for (String required : plugin.getConfig().getStringList("protections-obligatoires")) {
            if (!Bukkit.getPluginManager().isPluginEnabled(required)) {
                lines.add(required + " : OBLIGATOIRE MAIS ABSENT, tout est refusé");
            }
        }
        if (lines.isEmpty()) {
            lines.add("Aucune protection trouvée : le stick est refusé partout");
        }
        return lines;
    }

    public List<String> explain(Player player, Block block) {
        return installed.keySet().stream()
                .map(name -> name + " : " + switch (check(name, player, block)) {
                    case DENIED -> "refuse";
                    case FLAG_OFF -> "flag debug-stick désactivé";
                    case ALLOWED -> "autorise";
                    case FLAG_UNSET -> "flag debug-stick non activé";
                    case OUTSIDE -> "hors zone";
                }).toList();
    }
}
