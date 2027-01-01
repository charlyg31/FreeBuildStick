package fr.freebuild.debugstick;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Conserve les formes choisies. Le jeu recalcule les connexions sans événement
 * annulable pour le bloc touché : on les rétablit donc au tick suivant.
 */
final class FrozenBlocks implements Listener {
    private static final BlockFace[] AROUND = {BlockFace.SELF, BlockFace.UP, BlockFace.DOWN,
            BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};

    private record ChunkId(World world, int x, int z) {}

    private final FreeBuildStick plugin;
    private final NamespacedKey key;
    private final Map<ChunkId, Map<Integer, String>> chunks = new HashMap<>();
    private final Set<Block> pending = new HashSet<>();

    FrozenBlocks(FreeBuildStick plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "frozen");
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                load(chunk);
            }
        }
    }

    boolean contains(Block block) {
        Map<Integer, String> blocks = chunks.get(id(block));
        return blocks != null && blocks.containsKey(pos(block));
    }

    boolean hasRoom(Block block) {
        Map<Integer, String> blocks = chunks.get(id(block));
        return blocks == null || blocks.containsKey(pos(block))
                || blocks.size() < plugin.getConfig().getInt("figer.max-par-chunk", 256);
    }

    void freeze(Block block, BlockData data) {
        chunks.computeIfAbsent(id(block), ignored -> new HashMap<>()).put(pos(block), data.getAsString());
        save(block);
    }

    boolean release(Block block) {
        Map<Integer, String> blocks = chunks.get(id(block));
        if (blocks == null || blocks.remove(pos(block)) == null) {
            return false;
        }
        if (blocks.isEmpty()) {
            chunks.remove(id(block));
        }
        save(block);
        return true;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPhysics(BlockPhysicsEvent event) {
        check(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        check(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        check(event.getBlock());
    }

    @EventHandler
    public void onLoad(ChunkLoadEvent event) {
        load(event.getChunk());
    }

    @EventHandler
    public void onUnload(ChunkUnloadEvent event) {
        chunks.remove(new ChunkId(event.getWorld(), event.getChunk().getX(), event.getChunk().getZ()));
    }

    private void check(Block changed) {
        if (chunks.isEmpty()) {
            return;
        }
        for (BlockFace face : AROUND) {
            int x = changed.getX() + face.getModX();
            int z = changed.getZ() + face.getModZ();
            Map<Integer, String> blocks = chunks.get(new ChunkId(changed.getWorld(), x >> 4, z >> 4));
            if (blocks == null || !blocks.containsKey(FrozenCodec.pack(x, changed.getY() + face.getModY(), z))) {
                continue;
            }
            if (pending.isEmpty()) {
                Bukkit.getScheduler().runTask(plugin, this::restorePending);
            }
            pending.add(changed.getRelative(face));
        }
    }

    private void restorePending() {
        Set<Block> todo = new HashSet<>(pending);
        pending.clear();
        todo.forEach(this::restore);
    }

    private void restore(Block block) {
        Map<Integer, String> blocks = chunks.get(id(block));
        String saved = blocks == null ? null : blocks.get(pos(block));
        if (saved == null) {
            return;
        }
        BlockData wanted;
        try {
            wanted = Bukkit.createBlockData(saved);
        } catch (IllegalArgumentException e) {
            release(block); // Bloc renommé ou supprimé par une mise à jour du jeu.
            return;
        }
        BlockData current = block.getBlockData();
        if (current.getMaterial() != wanted.getMaterial()) {
            release(block);
            return;
        }
        // L'eau reste gérée par le jeu : on ne la recrée jamais.
        if (wanted instanceof Waterlogged to && current instanceof Waterlogged from) {
            to.setWaterlogged(from.isWaterlogged());
        }
        if (!current.equals(wanted)) {
            block.setBlockData(wanted, false);
        }
    }

    private void load(Chunk chunk) {
        String text = chunk.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (text != null) {
            Map<Integer, String> blocks = FrozenCodec.decode(text);
            if (!blocks.isEmpty()) {
                chunks.put(new ChunkId(chunk.getWorld(), chunk.getX(), chunk.getZ()), blocks);
            }
        }
    }

    private void save(Block block) {
        Map<Integer, String> blocks = chunks.get(id(block));
        var container = block.getChunk().getPersistentDataContainer();
        if (blocks == null) {
            container.remove(key);
        } else {
            container.set(key, PersistentDataType.STRING, FrozenCodec.encode(blocks));
        }
    }

    private static ChunkId id(Block block) {
        return new ChunkId(block.getWorld(), block.getX() >> 4, block.getZ() >> 4);
    }

    private static int pos(Block block) {
        return FrozenCodec.pack(block.getX(), block.getY(), block.getZ());
    }
}
