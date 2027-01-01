package fr.freebuild.debugstick.protection;

import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.flag.GlobalFlagContainer;
import com.plotsquared.core.plot.flag.implementations.DoneFlag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Volontairement strict : les permissions d'administration de PlotSquared sont ignorées. */
final class PlotSquaredProtection implements Protection {
    PlotSquaredProtection(boolean enabledByDefault) {
        GlobalFlagContainer.getInstance().addFlag(new DebugStickFlag(enabledByDefault));
    }

    @Override
    public Verdict check(Player player, Block block) {
        Location location = Location.at(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        var area = location.getPlotArea();
        if (area == null) {
            return Verdict.OUTSIDE;
        }
        var plot = area.getPlot(location);
        if (plot == null || !area.buildRangeContainsY(block.getY())
                || !plot.hasOwner() || !plot.isAdded(player.getUniqueId())
                || (Settings.Done.RESTRICT_BUILDING && DoneFlag.isDone(plot))) {
            return Verdict.DENIED;
        }
        return plot.getFlag(DebugStickFlag.class) ? Verdict.ALLOWED : Verdict.FLAG_OFF;
    }
}
