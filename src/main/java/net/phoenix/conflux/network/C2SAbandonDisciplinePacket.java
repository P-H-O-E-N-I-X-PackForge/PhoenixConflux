package net.phoenix.conflux.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.common.research.ResearchTeamHelper;
import net.phoenix.conflux.common.research.ResearchTreeRegistry;
import net.phoenix.conflux.common.research.WorldResearchData;
import net.phoenix.conflux.common.terminal.ResearchTerminalBlockEntity;

import java.util.Optional;
import java.util.UUID;

/** The position is empty when sent from the viewer opened away from a terminal. */
public record C2SAbandonDisciplinePacket(Optional<BlockPos> terminalPos) implements CustomPacketPayload {

    public static final Type<C2SAbandonDisciplinePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2_s_abandon_discipline_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SAbandonDisciplinePacket> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.optional(BlockPos.STREAM_CODEC), C2SAbandonDisciplinePacket::terminalPos,
                    C2SAbandonDisciplinePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SAbandonDisciplinePacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = ((net.minecraft.server.level.ServerPlayer) ctx.player());
            if (player == null) return;
            if (!(player.level() instanceof ServerLevel level)) return;

            UUID teamId = ResearchTeamHelper.getTeamId(player);
            WorldResearchData data = WorldResearchData.get(level);
            if (pkt.terminalPos.isPresent()) {
                BlockPos pos = pkt.terminalPos.get();
                if (!(level.getBlockEntity(pos) instanceof ResearchTerminalBlockEntity)) return;
                if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return;
            } else if (data.isCommitted(teamId)) {
                return;
            }

            boolean success = data.abandonDiscipline(teamId, level, ResearchTreeRegistry.INSTANCE);
            if (!success) {
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "\u00a7cNot enough research data to abandon your discipline."), true);
            }
            if (success) {
                ConfluxNetwork.syncResearchToPlayer(player);
                net.phoenix.conflux.api.event.ConfluxEvents.teamChanged(player.server, teamId);
            }
        });
    }
}
