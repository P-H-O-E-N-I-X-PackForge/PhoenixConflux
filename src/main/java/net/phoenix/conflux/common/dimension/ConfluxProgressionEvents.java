package net.phoenix.conflux.common.dimension;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.phoenix.conflux.common.research.ResearchNode;
import net.phoenix.conflux.common.research.ResearchTeamHelper;
import net.phoenix.conflux.common.research.ResearchTreeRegistry;
import net.phoenix.conflux.common.research.ResearchUnlock;
import net.phoenix.conflux.common.research.WorldResearchData;

import java.util.UUID;

@EventBusSubscriber(modid = "phoenixconflux")
public class ConfluxProgressionEvents {

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerLevel level = player.serverLevel();
            WorldResearchData researchData = WorldResearchData.get(level);
            ResearchTreeRegistry registry = ResearchTreeRegistry.INSTANCE;

            UUID teamId = ResearchTeamHelper.getTeamId(player);
            String discipline = researchData.getDiscipline(teamId);
            if (discipline != null) {
                DisciplineProgressionData.get(level).getProgression(teamId);
            }
        }
    }

    public static void onResearchUnlock(ServerPlayer player, ResearchNode node, UUID teamId) {
        ServerLevel level = player.serverLevel();
        WorldResearchData researchData = WorldResearchData.get(level);
        String discipline = researchData.getDiscipline(teamId);

        if (discipline == null) return;

        DisciplineTheme theme = DisciplineThemeRegistry.getTheme(discipline);
        if (theme == null) return;

        for (ResearchUnlock unlock : node.unlocks) {
            if ("world_stage".equals(unlock.type())) {
                String stageName = unlock.value();

                WorldProgressionApplier.applyWorldStageToTeam(level, teamId, stageName);

                WorldProgressionApplier.applyBiomeColorTransition(level, teamId, discipline, getPreviousStage(theme),
                        stageName);
                WorldProgressionApplier.applyStructureRetheming(level, teamId, discipline, stageName);
                WorldProgressionApplier.applySkyboxTransition(level, teamId, discipline, stageName);
            }
        }
    }

    private static String getPreviousStage(DisciplineTheme theme) {
        if (theme.colorProgression.length > 0) {
            return theme.colorProgression[0].milestone;
        }
        return "initial";
    }
}
