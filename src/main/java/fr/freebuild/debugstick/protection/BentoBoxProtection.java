package fr.freebuild.debugstick.protection;

import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import world.bentobox.bentobox.BentoBox;
import world.bentobox.bentobox.api.events.BentoBoxReadyEvent;
import world.bentobox.bentobox.api.flags.Flag;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.lists.Flags;

final class BentoBoxProtection implements Protection, Listener {
    private final Flag flag;

    BentoBoxProtection(Plugin plugin, boolean enabledByDefault) {
        flag = new Flag.Builder("DEBUG_STICK", Material.DEBUG_STICK).type(Flag.Type.SETTING).mode(Flag.Mode.BASIC)
                .defaultSetting(enabledByDefault).defaultRank(enabledByDefault ? 0 : -1).build();
        if (!BentoBox.getInstance().getFlagsManager().registerFlag(flag)) {
            throw new IllegalStateException("BentoBox a refusé le flag DEBUG_STICK");
        }
        translate();
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    /** BentoBox recharge ses langues pendant son démarrage. */
    @EventHandler
    public void onReady(BentoBoxReadyEvent event) {
        translate();
    }

    private void translate() {
        for (Locale locale : new Locale[] {Locale.US, Locale.FRANCE}) {
            flag.setTranslatedName(locale, "Debug stick");
            flag.setTranslatedDescription(locale, "&a Autorise le debug stick sur l'île");
        }
    }

    @Override
    public Verdict check(Player player, Block block) {
        BentoBox bentoBox = BentoBox.getInstance();
        var location = block.getLocation();
        if (!bentoBox.getIWM().inWorld(location)) {
            return Verdict.OUTSIDE;
        }
        var island = bentoBox.getIslands().getProtectedIslandAt(location).orElse(null);
        if (island == null) {
            return Verdict.DENIED;
        }
        User user = User.getInstance(player);
        if (island.isDeleted() || !island.isAllowed(user, Flags.PLACE_BLOCKS)
                || !island.isAllowed(user, Flags.BREAK_BLOCKS)) {
            return Verdict.DENIED;
        }
        return island.isAllowed(flag) ? Verdict.ALLOWED : Verdict.FLAG_OFF;
    }
}
