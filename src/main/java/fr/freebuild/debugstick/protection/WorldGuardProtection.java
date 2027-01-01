package fr.freebuild.debugstick.protection;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Désactivé de base : il faut « debug-stick allow » sur la région, et pouvoir y construire. */
final class WorldGuardProtection implements Protection {
    private final StateFlag flag;

    WorldGuardProtection() {
        if (!(WorldGuard.getInstance().getFlagRegistry().get(FLAG) instanceof StateFlag registered)) {
            throw new IllegalStateException("Flag " + FLAG + " absent de WorldGuard");
        }
        flag = registered;
    }

    /** WorldGuard n'accepte de nouveaux flags qu'avant son activation, donc dans onLoad. */
    static void registerFlag() {
        var registry = WorldGuard.getInstance().getFlagRegistry();
        if (registry.get(FLAG) == null) {
            registry.register(new StateFlag(FLAG, false));
        }
    }

    @Override
    public Verdict check(Player player, Block block) {
        var local = WorldGuardPlugin.inst().wrapPlayer(player);
        var platform = WorldGuard.getInstance().getPlatform();
        var query = platform.getRegionContainer().createQuery();
        var location = BukkitAdapter.adapt(block.getLocation());
        if (!platform.getSessionManager().hasBypass(local, BukkitAdapter.adapt(block.getWorld()))
                && !(query.testBuild(location, local, Flags.BLOCK_PLACE)
                && query.testBuild(location, local, Flags.BLOCK_BREAK))) {
            return Verdict.DENIED;
        }
        var regions = query.getApplicableRegions(location);
        StateFlag.State state = regions.queryState(local, flag);
        if (state == StateFlag.State.DENY) {
            return Verdict.FLAG_OFF;
        }
        if (regions.size() == 0) {
            return Verdict.OUTSIDE;
        }
        return state == StateFlag.State.ALLOW ? Verdict.ALLOWED : Verdict.FLAG_UNSET;
    }
}
