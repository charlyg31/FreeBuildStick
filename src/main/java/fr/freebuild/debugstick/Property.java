package fr.freebuild.debugstick;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import org.bukkit.block.data.BlockData;

/** Une propriété modifiable d'un bloc, avec ses seules valeurs autorisées. */
record Property<T>(String id, List<T> values, Function<BlockData, T> getter, BiConsumer<BlockData, T> setter) {

    String read(BlockData data) {
        return String.valueOf(getter.apply(data)).toLowerCase(java.util.Locale.ROOT);
    }

    /** Copie de {@code data} avec la valeur suivante valide, ou null s'il n'y en a pas. */
    BlockData cycle(BlockData data, boolean backwards) {
        int start = values.indexOf(getter.apply(data));
        int step = backwards ? -1 : 1;
        for (int i = 1; i < values.size() + (start < 0 ? 1 : 0); i++) {
            BlockData next = data.clone();
            setter.accept(next, values.get(Math.floorMod(start + step * i, values.size())));
            if (Properties.isVisible(next)) {
                return next;
            }
        }
        return null;
    }
}
