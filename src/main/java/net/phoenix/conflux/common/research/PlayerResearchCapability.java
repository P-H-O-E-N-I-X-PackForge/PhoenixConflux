package net.phoenix.conflux.common.research;

import net.minecraft.world.entity.player.Player;
import net.phoenix.conflux.ConfluxAttachments;

public final class PlayerResearchCapability {

    private PlayerResearchCapability() {}

    public static PlayerResearchData get(Player player) {
        return player.getData(ConfluxAttachments.RESEARCH);
    }
}
