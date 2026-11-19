package net.phoenix.conflux.network;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.phoenix.conflux.common.dimension.network.C2SDimensionTeleportPacket;
import net.phoenix.conflux.common.dimension.network.S2CDisciplineProgressionSyncPacket;
import net.phoenix.conflux.common.panoptic.*;
import net.phoenix.conflux.common.research.GatedRecipeRegistry;
import net.phoenix.conflux.common.signature.S2CSignaturePacket;
import net.phoenix.conflux.common.signature.SignatureEvents;
import net.phoenix.conflux.common.research.DisciplineInfo;
import net.phoenix.conflux.common.research.ResearchTeamHelper;
import net.phoenix.conflux.common.research.ResearchTreeRegistry;
import net.phoenix.conflux.common.research.WorldResearchData;
import net.phoenix.conflux.common.terminal.ConfluxDataStore;

import java.util.UUID;

public final class ConfluxNetwork {

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(C2SCinemaScreenConfigPacket.TYPE, C2SCinemaScreenConfigPacket.STREAM_CODEC, C2SCinemaScreenConfigPacket::handle);
        registrar.playToServer(C2SCinemaActionPacket.TYPE, C2SCinemaActionPacket.STREAM_CODEC, C2SCinemaActionPacket::handle);
        registrar.playToServer(C2SCinemaGivePacket.TYPE, C2SCinemaGivePacket.STREAM_CODEC, C2SCinemaGivePacket::handle);
        registrar.playToClient(S2CPlayCutscenePacket.TYPE, S2CPlayCutscenePacket.STREAM_CODEC, S2CPlayCutscenePacket::handle);
        registrar.playToClient(S2CCutsceneSyncPacket.TYPE, S2CCutsceneSyncPacket.STREAM_CODEC, S2CCutsceneSyncPacket::handle);
        registrar.playToServer(C2SCutsceneFinishedPacket.TYPE, C2SCutsceneFinishedPacket.STREAM_CODEC, C2SCutsceneFinishedPacket::handle);
        registrar.playToServer(C2SCutsceneActionPacket.TYPE, C2SCutsceneActionPacket.STREAM_CODEC, C2SCutsceneActionPacket::handle);
        registrar.playToServer(C2SCutsceneRequestPacket.TYPE, C2SCutsceneRequestPacket.STREAM_CODEC, C2SCutsceneRequestPacket::handle);
        registrar.playToClient(S2CPhysicsImpulsePacket.TYPE, S2CPhysicsImpulsePacket.STREAM_CODEC, S2CPhysicsImpulsePacket::handle);
        registrar.playToClient(S2CFamiliarityPacket.TYPE, S2CFamiliarityPacket.STREAM_CODEC, S2CFamiliarityPacket::handle);

        registrar.playToServer(C2SResearchUnlockPacket.TYPE, C2SResearchUnlockPacket.STREAM_CODEC,
                C2SResearchUnlockPacket::handle);

        registrar.playToServer(C2SAbandonDisciplinePacket.TYPE, C2SAbandonDisciplinePacket.STREAM_CODEC,
                C2SAbandonDisciplinePacket::handle);

        registrar.playToServer(C2SResearchAllPacket.TYPE, C2SResearchAllPacket.STREAM_CODEC,
                C2SResearchAllPacket::handle);

        registrar.playToServer(C2SEditResearchTreePacket.TYPE, C2SEditResearchTreePacket.STREAM_CODEC,
                C2SEditResearchTreePacket::handle);

        registrar.playToServer(C2SChooseDisciplinePacket.TYPE, C2SChooseDisciplinePacket.STREAM_CODEC,
                C2SChooseDisciplinePacket::handle);

        registrar.playToClient(S2CResearchSyncPacket.TYPE, S2CResearchSyncPacket.STREAM_CODEC,
                S2CResearchSyncPacket::handle);

        registrar.playToClient(S2CResearchDataPacket.TYPE, S2CResearchDataPacket.STREAM_CODEC,
                S2CResearchDataPacket::handle);

        registrar.playToClient(S2CSignaturePacket.TYPE,
                S2CSignaturePacket.STREAM_CODEC,
                S2CSignaturePacket::handle);

        registrar.playToServer(C2SDimensionTeleportPacket.TYPE,
                C2SDimensionTeleportPacket.STREAM_CODEC,
                (msg, ctx) -> msg.handle(ctx));

        registrar.playToClient(
                S2CDisciplineProgressionSyncPacket.TYPE,
                S2CDisciplineProgressionSyncPacket.STREAM_CODEC,
                (msg, ctx) -> msg.handle(ctx));

        registrar.playToClient(S2CPanopticStatePacket.TYPE,
                S2CPanopticStatePacket.STREAM_CODEC,
                S2CPanopticStatePacket::handle);
        registrar.playToClient(S2CPanopticSolutionPacket.TYPE,
                S2CPanopticSolutionPacket.STREAM_CODEC,
                S2CPanopticSolutionPacket::handle);
        registrar.playToServer(C2SPanopticDevDisciplinePacket.TYPE,
                C2SPanopticDevDisciplinePacket.STREAM_CODEC,
                C2SPanopticDevDisciplinePacket::handle);
        registrar.playToServer(C2SPanopticRevealPacket.TYPE,
                C2SPanopticRevealPacket.STREAM_CODEC,
                C2SPanopticRevealPacket::handle);
        registrar.playToServer(C2SPanopticModePacket.TYPE,
                C2SPanopticModePacket.STREAM_CODEC,
                C2SPanopticModePacket::handle);
        registrar.playToServer(C2SPanopticAnswerPacket.TYPE,
                C2SPanopticAnswerPacket.STREAM_CODEC,
                C2SPanopticAnswerPacket::handle);
    }

    public static void sendDefinitions(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, S2CResearchDataPacket.reset());
        ResearchTreeRegistry.INSTANCE.rawJson().forEach((id, json) -> PacketDistributor.sendToPlayer(player,
                new S2CResearchDataPacket(S2CResearchDataPacket.TREE, id, json)));
        GatedRecipeRegistry.INSTANCE.rawJson()
                .forEach((id, json) -> PacketDistributor.sendToPlayer(player,
                        new S2CResearchDataPacket(S2CResearchDataPacket.RULE, id, json)));
    }

    public static void syncResearchToPlayer(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        UUID teamId = ResearchTeamHelper.getTeamId(player);
        WorldResearchData data = WorldResearchData.get(level);
        DisciplineInfo disc = data.getDisciplineInfo(teamId, ResearchTreeRegistry.INSTANCE);
        PacketDistributor.sendToPlayer(player, new S2CResearchSyncPacket(
                data.getUnlocked(teamId), data.getLockedOut(teamId), data.getFlags(teamId),
                disc.disciplineId(), disc.disciplineTitle(), disc.committed(), disc.switchCost(),
                ConfluxDataStore.get(level).snapshot(teamId)));
        SignatureEvents.sendTo(player);
    }
}
