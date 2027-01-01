package fr.freebuild.debugstick;

import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/** Émis avant chaque modification : un plugin maison peut l'annuler. */
public final class DebugStickEditEvent extends PlayerEvent implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Block block;
    private final BlockData newData;
    private boolean cancelled;

    public DebugStickEditEvent(Player player, Block block, BlockData newData) {
        super(player);
        this.block = block;
        this.newData = newData.clone();
    }

    public Block getBlock() { return block; }
    public BlockData getNewData() { return newData.clone(); }
    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { cancelled = cancel; }
    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
