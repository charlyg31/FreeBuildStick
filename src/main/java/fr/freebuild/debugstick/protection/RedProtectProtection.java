package fr.freebuild.debugstick.protection;

import br.net.fabiozumbi12.RedProtect.Bukkit.RedProtect;
import br.net.fabiozumbi12.RedProtect.Bukkit.Region;
import br.net.fabiozumbi12.RedProtect.Core.config.Category.FlagGuiCategory;
import br.net.fabiozumbi12.RedProtect.Core.config.GuiLangCore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Properties;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

final class RedProtectProtection implements Protection {
    private static final int GUI_SIZE = 54;

    RedProtectProtection(boolean enabledByDefault, Logger logger) {
        RedProtect redProtect = RedProtect.get();
        redProtect.getAPI().addFlag(FLAG, enabledByDefault, false);
        // Les claims déjà chargés n'ont pas encore ce flag, et le menu échoue s'il manque.
        Object value = redProtect.getConfigManager().getDefFlagsValues().get(FLAG);
        for (Region region : redProtect.getAPI().getAllRegions()) {
            region.getFlags().putIfAbsent(FLAG, value);
        }
        try {
            addToMenu(redProtect, logger);
        } catch (ReflectiveOperationException | IOException | RuntimeException | LinkageError e) {
            // Le flag reste utilisable avec /rp flag.
            logger.log(Level.WARNING, "Flag ajouté à RedProtect, mais pas complètement à son menu", e);
        }
    }

    private static void addToMenu(RedProtect redProtect, Logger logger)
            throws ReflectiveOperationException, IOException {
        var config = redProtect.getConfigManager();
        var icons = config.guiRoot().gui_flags;
        if (!icons.containsKey(FLAG)) {
            Set<Integer> used = icons.values().stream().map(icon -> icon.slot).collect(Collectors.toSet());
            var free = IntStream.range(0, GUI_SIZE).filter(slot -> !used.contains(slot)).findFirst();
            if (free.isEmpty()) {
                logger.warning("Menu RedProtect plein : utilisez /rp flag " + FLAG);
                return;
            }
            icons.put(FLAG, new FlagGuiCategory.GuiFlag(Material.DEBUG_STICK.name(), free.getAsInt()));
            config.saveGui();
        }
        // RedProtect n'offre pas d'API pour traduire un flag ajouté.
        var field = GuiLangCore.class.getDeclaredField("loadedLang");
        field.setAccessible(true);
        Properties texts = (Properties) field.get(redProtect.guiLang);
        String prefix = "gui.flags." + FLAG;
        if (texts.containsKey(prefix + ".name")) {
            return;
        }
        String name = "&eDebug stick";
        String description = "&7Autorise le debug stick/n&7pour les membres du claim.";
        texts.put(prefix + ".name", name);
        texts.put(prefix + ".description", description);
        // Ses textes sont relus à chaque monde chargé : il faut aussi les écrire dans son fichier.
        Path file = redProtect.getDataFolder().toPath().resolve("gui" + config.configRoot().language + ".properties");
        Files.writeString(file, System.lineSeparator() + prefix + ".name=" + name
                + System.lineSeparator() + prefix + ".description=" + description + System.lineSeparator(),
                StandardOpenOption.APPEND);
    }

    @Override
    public Verdict check(Player player, Block block) {
        RedProtect redProtect = RedProtect.get();
        Region region = redProtect.getRegionManager().getTopRegion(block.getLocation());
        if (region != null) {
            if (!region.canBuild(player) || deniesPlacing(region, block.getType())) {
                return Verdict.DENIED;
            }
            return region.getFlagBool(FLAG) ? Verdict.ALLOWED : Verdict.FLAG_OFF;
        }
        // Hors claim : au mieux « pas de zone », pour laisser parler WorldGuard.
        if (player.hasPermission("redprotect.bypass.world")) {
            return Verdict.OUTSIDE;
        }
        var world = redProtect.getConfigManager().globalFlagsRoot().worlds.get(block.getWorld().getName());
        return world != null && world.build
                && !redProtect.getConfigManager().needClaimToBuild(player, block)
                && redProtect.getUtil().canBuildNear(player, block.getLocation())
                ? Verdict.OUTSIDE : Verdict.DENIED;
    }

    /** Region#denyPlace n'existe pas dans toutes les versions 8.1 : on lit le flag directement. */
    private static boolean deniesPlacing(Region region, Material type) {
        return region.flagExists("deny-place") && Arrays.stream(region.getFlagString("deny-place").split(","))
                .anyMatch(name -> name.trim().equalsIgnoreCase(type.name()));
    }
}
