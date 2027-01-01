package fr.freebuild.debugstick;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Axis;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.TileState;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.data.type.Fence;
import org.bukkit.block.data.type.GlassPane;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.type.Wall;

/** Liste blanche : tout ce qui n'est pas décrit ici est refusé. */
final class Properties {
    private static final List<BlockFace> SIDES =
            List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);
    private static final Set<Material> MUSHROOMS =
            Set.of(Material.BROWN_MUSHROOM_BLOCK, Material.RED_MUSHROOM_BLOCK, Material.MUSHROOM_STEM);
    private static final Set<Material> PILLARS = Set.of(Material.BASALT, Material.POLISHED_BASALT,
            Material.BONE_BLOCK, Material.HAY_BLOCK, Material.DEEPSLATE, Material.MUDDY_MANGROVE_ROOTS,
            Material.BAMBOO_BLOCK, Material.STRIPPED_BAMBOO_BLOCK);

    private Properties() {}

    static List<Property<?>> of(Block block, Set<String> groups) {
        if (block.getState(false) instanceof TileState) {
            return List.of();
        }
        BlockData data = block.getBlockData();
        Material type = block.getType();
        List<Property<?>> result = new ArrayList<>();
        if (data instanceof Wall && groups.contains("murs")) {
            for (BlockFace side : SIDES) {
                result.add(new Property<>(side.name().toLowerCase(java.util.Locale.ROOT),
                        List.of(Wall.Height.NONE, Wall.Height.LOW, Wall.Height.TALL),
                        d -> ((Wall) d).getHeight(side), (d, v) -> ((Wall) d).setHeight(side, v)));
            }
            result.add(new Property<>("up", List.of(true, false),
                    d -> ((Wall) d).isUp(), (d, v) -> ((Wall) d).setUp(v)));
        } else if (data instanceof Stairs stairs && groups.contains("escaliers")) {
            result.add(new Property<>("shape", List.of(Stairs.Shape.values()),
                    d -> ((Stairs) d).getShape(), (d, v) -> ((Stairs) d).setShape(v)));
            result.add(new Property<>("half", List.of(Bisected.Half.values()),
                    d -> ((Stairs) d).getHalf(), (d, v) -> ((Stairs) d).setHalf(v)));
            result.add(facing(stairs));
        } else if (data instanceof MultipleFacing multiple && facesAllowed(data, type, groups)) {
            for (BlockFace face : BlockFace.values()) {
                if (multiple.getAllowedFaces().contains(face)) {
                    result.add(new Property<>(face.name().toLowerCase(java.util.Locale.ROOT), List.of(true, false),
                            d -> ((MultipleFacing) d).hasFace(face), (d, v) -> ((MultipleFacing) d).setFace(face, v)));
                }
            }
        } else if (data instanceof Orientable orientable && groups.contains("piliers") && isPillar(type)) {
            result.add(new Property<>("axis", List.of(Axis.values()).stream()
                    .filter(orientable.getAxes()::contains).toList(),
                    d -> ((Orientable) d).getAxis(), (d, v) -> ((Orientable) d).setAxis(v)));
        } else if (data instanceof Directional directional && groups.contains("terre-cuite-emaillee")
                && type.name().endsWith("_GLAZED_TERRACOTTA")) {
            result.add(facing(directional));
        }
        return result;
    }

    /** Ces formes sont recalculées par le jeu dès qu'un voisin change. */
    static boolean needsFreeze(BlockData data) {
        return data instanceof Wall || data instanceof Stairs || data instanceof MultipleFacing;
    }

    /** Un muret sans poteau ni côté serait invisible et traversable. */
    static boolean isVisible(BlockData data) {
        return !(data instanceof Wall wall) || wall.isUp()
                || SIDES.stream().anyMatch(side -> wall.getHeight(side) != Wall.Height.NONE);
    }

    private static Property<BlockFace> facing(Directional directional) {
        return new Property<>("facing", SIDES.stream().filter(directional.getFaces()::contains).toList(),
                d -> ((Directional) d).getFacing(), (d, v) -> ((Directional) d).setFacing(v));
    }

    private static boolean facesAllowed(BlockData data, Material type, Set<String> groups) {
        // GlassPane d'abord : selon la version, il peut aussi être un Fence.
        if (data instanceof GlassPane || type == Material.IRON_BARS) {
            return groups.contains("vitres");
        }
        if (data instanceof Fence) {
            return groups.contains("barrieres");
        }
        return MUSHROOMS.contains(type) && groups.contains("champignons");
    }

    /** Liste nominative : un portail du Nether ou un cœur grinçant est aussi « Orientable ». */
    private static boolean isPillar(Material type) {
        String name = type.name();
        return PILLARS.contains(type) || Tag.LOGS.isTagged(type)
                || name.endsWith("_PILLAR") || name.endsWith("_FROGLIGHT");
    }
}
