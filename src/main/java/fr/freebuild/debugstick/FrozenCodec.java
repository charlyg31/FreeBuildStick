package fr.freebuild.debugstick;

import java.util.HashMap;
import java.util.Map;

/** Format enregistré dans le chunk : une ligne « position=données » par bloc. */
final class FrozenCodec {
    private FrozenCodec() {}

    static int pack(int x, int y, int z) {
        return (y + 2048) << 8 | (z & 15) << 4 | (x & 15);
    }

    static String encode(Map<Integer, String> blocks) {
        StringBuilder out = new StringBuilder();
        blocks.forEach((pos, data) -> out.append(pos).append('=').append(data).append('\n'));
        return out.toString();
    }

    static Map<Integer, String> decode(String text) {
        Map<Integer, String> blocks = new HashMap<>();
        for (String line : text.split("\n")) {
            int split = line.indexOf('=');
            if (split < 1) {
                continue;
            }
            try {
                blocks.put(Integer.parseInt(line.substring(0, split)), line.substring(split + 1));
            } catch (NumberFormatException ignored) {
                // Ligne abîmée : on garde les autres.
            }
        }
        return blocks;
    }
}
