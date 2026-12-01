package net.phoenix.conflux.common.dimension.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.common.dimension.ConfluxDimensionFactory;
import net.phoenix.conflux.common.research.ResearchTeamHelper;
import net.phoenix.conflux.common.research.WorldResearchData;

import java.util.UUID;

public record C2SDimensionTeleportPacket(String action) implements CustomPacketPayload {

    public static final Type<C2SDimensionTeleportPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2s_dimension_teleport"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SDimensionTeleportPacket> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.STRING_UTF8, C2SDimensionTeleportPacket::action,
                    C2SDimensionTeleportPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            ServerLevel overworld = player.getServer().overworld();
            WorldResearchData researchData = WorldResearchData.get(overworld);

            UUID teamId = ResearchTeamHelper.getTeamId(player);
            if (teamId == null) return;

            String discipline = researchData.getDiscipline(teamId);
            if (discipline == null) {
                if ("enter".equals(action)) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "\u00a76[Conflux] \u00a77You have not chosen a path, so there is no realm to enter."),
                            false);
                }
                return;
            }

            if ("enter".equals(action)) {
                ConfluxDimensionFactory.enterDisciplineDimension(player, teamId, discipline);
            } else if ("exit".equals(action)) {
                overworld = player.getServer().overworld();
                player.teleportTo(overworld, 0.5, 64, 0.5, 0, 0);
            }
        });
    }
}
