package fr.freebuild.debugstick;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Remplace le comportement de TOUS les debug sticks, sauf pour la permission bypass. */
final class StickListener implements Listener {
    private final FreeBuildStick plugin;
    private final Map<UUID, String> selected = new HashMap<>();
    private final Map<UUID, Long> lastUse = new HashMap<>();

    StickListener(FreeBuildStick plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getItem() == null || event.getItem().getType() != Material.DEBUG_STICK
                || player.hasPermission("freebuildstick.bypass")) {
            return;
        }
        boolean refusedByOther = event.useInteractedBlock() == Event.Result.DENY;
        event.setCancelled(true);
        Block block = event.getClickedBlock();
        Action action = event.getAction();
        if (block == null || event.getHand() != EquipmentSlot.HAND
                || (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK)) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = lastUse.get(player.getUniqueId());
        if (last != null && now - last < plugin.getConfig().getLong("delai-ms", 150)) {
            return;
        }
        lastUse.put(player.getUniqueId(), now);

        if (!player.hasPermission("freebuildstick.use")) {
            tell(player, "pas-permission", "", "");
        } else if (refusedByOther || !playable(player)) {
            tell(player, "interdit-ici", "", "");
        } else {
            switch (plugin.protections().check(player, block)) {
                case DENIED -> tell(player, "interdit-ici", "", "");
                case FLAG_OFF, FLAG_UNSET -> tell(player, "flag-desactive", "", "");
                case OUTSIDE -> tell(player, "hors-zone", "", "");
                case ALLOWED -> use(player, block, action == Action.RIGHT_CLICK_BLOCK);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (event.getPlayer().getInventory().getItemInMainHand().getType() == Material.DEBUG_STICK
                && !event.getPlayer().hasPermission("freebuildstick.bypass")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        selected.remove(event.getPlayer().getUniqueId());
        lastUse.remove(event.getPlayer().getUniqueId());
    }

    private boolean playable(Player player) {
        return (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.CREATIVE)
                && !plugin.getConfig().getStringList("mondes-interdits").contains(player.getWorld().getName());
    }

    private void use(Player player, Block block, boolean edit) {
        if (!edit && player.isSneaking()) {
            tell(player, plugin.frozen().release(block) ? "libere" : "pas-fige", "", "");
            return;
        }
        Set<String> groups = new HashSet<>(plugin.getConfig().getStringList("groupes"));
        List<Property<?>> properties = Properties.of(block, groups);
        if (properties.isEmpty()) {
            tell(player, "bloc-refuse", "", "");
            return;
        }
        String wanted = selected.get(player.getUniqueId());
        int index = 0;
        boolean known = false;
        for (int i = 0; i < properties.size(); i++) {
            if (properties.get(i).id().equals(wanted)) {
                index = i;
                known = true;
            }
        }
        BlockData before = block.getBlockData();
        if (!edit) {
            Property<?> next = properties.get(known ? (index + 1) % properties.size() : 0);
            selected.put(player.getUniqueId(), next.id());
            tell(player, "selection", next.id(), next.read(before));
            return;
        }

        Property<?> property = properties.get(index);
        BlockData after = property.cycle(before, player.isSneaking());
        if (after == null) {
            tell(player, "bloc-refuse", "", "");
            return;
        }
        boolean freeze = plugin.getConfig().getBoolean("figer.actif", true) && Properties.needsFreeze(after);
        if (freeze && !plugin.frozen().hasRoom(block)) {
            tell(player, "limite", "", "");
            return;
        }
        if (!new DebugStickEditEvent(player, block, after).callEvent() || !block.getBlockData().equals(before)) {
            tell(player, "interdit-ici", "", "");
            return;
        }
        block.setBlockData(after, false);
        if (freeze) {
            plugin.frozen().freeze(block, after);
        }
        plugin.logEdit(player, block, before, after);
        selected.put(player.getUniqueId(), property.id());
        tell(player, "modifie", property.id(), property.read(after));
    }

    private void tell(Player player, String message, String property, String value) {
        player.sendActionBar(MiniMessage.miniMessage().deserialize(
                plugin.getConfig().getString("messages." + message, message),
                Placeholder.unparsed("propriete", property), Placeholder.unparsed("valeur", value)));
    }
}
