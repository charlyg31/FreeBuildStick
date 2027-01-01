package fr.freebuild.debugstick;

import net.coreprotect.CoreProtect;
import net.coreprotect.CoreProtectAPI;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

final class CoreProtectLog {
    private CoreProtectLog() {}

    static void log(Player player, Block block, BlockData before, BlockData after) {
        CoreProtectAPI api = CoreProtect.getInstance().getAPI();
        if (!api.isEnabled()) {
            return;
        }
        if (!api.logRemoval(player.getName(), block.getLocation(), before.getMaterial(), before)
                || !api.logPlacement(player.getName(), block.getLocation(), after.getMaterial(), after)) {
            throw new IllegalStateException("CoreProtect a refusé l'enregistrement");
        }
    }
}
