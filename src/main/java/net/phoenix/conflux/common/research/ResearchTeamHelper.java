package net.phoenix.conflux.common.research;

import net.minecraft.server.level.ServerPlayer;
import net.phoenixvine.wiki.util.TeamUtils;

import java.util.UUID;

public final class ResearchTeamHelper {

    public static UUID getTeamId(ServerPlayer player) {
        return TeamUtils.getTeamIdOrPlayerFallback(player.getUUID());
    }

    private ResearchTeamHelper() {}
}
