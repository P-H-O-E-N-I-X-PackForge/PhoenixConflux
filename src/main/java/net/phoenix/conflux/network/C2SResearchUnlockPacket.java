package net.phoenix.conflux.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.common.dimension.ConfluxDimensionFactory;
import net.phoenix.conflux.common.dimension.ConfluxProgressionEvents;
import net.phoenix.conflux.common.research.ResearchNode;
import net.phoenix.conflux.common.research.ResearchTeamHelper;
import net.phoenix.conflux.common.research.ResearchTreeRegistry;
import net.phoenix.conflux.common.research.WorldResearchData;
import net.phoenix.conflux.common.terminal.ResearchTerminalBlockEntity;

import java.util.UUID;

public record C2SResearchUnlockPacket(ResourceLocation nodeId, BlockPos terminalPos) implements CustomPacketPayload {

    public static final Type<C2SResearchUnlockPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2_s_research_unlock_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SResearchUnlockPacket> STREAM_CODEC = StreamCodec
            .composite(
                    ResourceLocation.STREAM_CODEC, C2SResearchUnlockPacket::nodeId,
                    BlockPos.STREAM_CODEC, C2SResearchUnlockPacket::terminalPos,
                    C2SResearchUnlockPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SResearchUnlockPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = ((net.minecraft.server.level.ServerPlayer) ctx.player());
            if (player == null) return;
            if (!(player.level() instanceof ServerLevel level)) return;

            if (!(level.getBlockEntity(pkt.terminalPos) instanceof ResearchTerminalBlockEntity terminal)) return;
            if (player.distanceToSqr(pkt.terminalPos.getX() + 0.5, pkt.terminalPos.getY() + 0.5,
                    pkt.terminalPos.getZ() + 0.5) > 64)
                return;

            ResearchNode node = ResearchTreeRegistry.INSTANCE.getNode(pkt.nodeId).orElse(null);
            if (node == null) return;

            UUID teamId = ResearchTeamHelper.getTeamId(player);
            WorldResearchData researchData = WorldResearchData.get(level);
            String disciplineBefore = researchData.getDiscipline(teamId);

            boolean success = researchData.tryUnlock(teamId, node, terminal, ResearchTreeRegistry.INSTANCE, player);
            if (success) {
                ConfluxNetwork.syncResearchToPlayer(player);

                String disciplineAfter = researchData.getDiscipline(teamId);
                if (disciplineAfter != null && !disciplineAfter.equals(disciplineBefore)) {
                    ConfluxDimensionFactory
                            .enterDisciplineDimension(player, teamId, disciplineAfter);
                }

                ConfluxProgressionEvents
                        .onResearchUnlock(player, node, teamId);
            }
        });
    }
}
