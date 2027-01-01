package fr.freebuild.debugstick.protection;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** {@link Verdict#OUTSIDE} signifie « aucune de mes zones ici », pas « autorisé ». */
interface Protection {
    String FLAG = "debug-stick";

    Verdict check(Player player, Block block);
}
