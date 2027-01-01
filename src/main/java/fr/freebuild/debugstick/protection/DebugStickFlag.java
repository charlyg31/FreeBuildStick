package fr.freebuild.debugstick.protection;

import com.plotsquared.core.configuration.caption.StaticCaption;
import com.plotsquared.core.plot.flag.types.BooleanFlag;

/** PlotSquared déduit le nom « debug-stick » du nom de cette classe : ne pas la renommer. */
public final class DebugStickFlag extends BooleanFlag<DebugStickFlag> {
    DebugStickFlag(boolean value) {
        super(value, StaticCaption.of("Autorise le debug stick sur le plot"));
    }

    @Override
    protected DebugStickFlag flagOf(Boolean value) {
        return new DebugStickFlag(value);
    }
}
