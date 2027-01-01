package fr.freebuild.debugstick;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FrozenCodecTest {
    @Test
    void roundTripKeepsEqualsSignsInBlockData() {
        Map<Integer, String> blocks = Map.of(
                FrozenCodec.pack(-1, -64, 17), "minecraft:oak_fence[east=false,north=true]",
                FrozenCodec.pack(5, 319, 2), "minecraft:stone_brick_wall[up=true]");
        assertEquals(blocks, FrozenCodec.decode(FrozenCodec.encode(blocks)));
    }

    @Test
    void damagedLinesAreSkipped() {
        assertEquals(Map.of(12, "minecraft:oak_fence"), FrozenCodec.decode("abc\n=x\nnope=1\n12=minecraft:oak_fence\n"));
        assertEquals(Map.of(), FrozenCodec.decode(""));
    }

    @Test
    void everyPositionInAChunkIsUnique() {
        Set<Integer> seen = new HashSet<>();
        for (int y = -64; y < 320; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    seen.add(FrozenCodec.pack(x, y, z));
                }
            }
        }
        assertEquals(384 * 256, seen.size());
    }
}
