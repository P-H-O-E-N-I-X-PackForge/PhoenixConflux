package net.phoenix.conflux.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.cinema.CinemaScreenBlockEntity;
import net.phoenix.conflux.network.PacketCodecs;

public record C2SCinemaActionPacket(BlockPos pos, Action action) implements CustomPacketPayload {

    public static final Type<C2SCinemaActionPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2_s_cinema_action_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SCinemaActionPacket> STREAM_CODEC = StreamCodec
            .composite(
                    BlockPos.STREAM_CODEC, C2SCinemaActionPacket::pos,
                    PacketCodecs.enumOrdinal(Action.class), C2SCinemaActionPacket::action,
                    C2SCinemaActionPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public enum Action {
        CYCLE_COLOR,
        REMOVE_CURRENT_LINE,
        NEXT_LINE,
        PREVIOUS_LINE
    }

    private static final double MAX_DISTANCE_SQ = 64.0 * 64.0;

    public static void handle(C2SCinemaActionPacket msg, IPayloadContext ctxGetter) {
        IPayloadContext ctx = ctxGetter;
        ctx.enqueueWork(() -> {
            ServerPlayer player = ((net.minecraft.server.level.ServerPlayer) ctx.player());
            if (player == null) return;
            if (player.distanceToSqr(msg.pos().getX() + 0.5, msg.pos().getY() + 0.5, msg.pos().getZ() + 0.5) >
                    MAX_DISTANCE_SQ) {
                return;
            }
            if (!player.level().isLoaded(msg.pos())) return;
            if (!(player.level().getBlockEntity(msg.pos()) instanceof CinemaScreenBlockEntity screen)) return;

            switch (msg.action()) {
                case CYCLE_COLOR -> screen.cycleColor();
                case REMOVE_CURRENT_LINE -> screen.removeCurrentLine();
                case NEXT_LINE -> screen.advanceLine();
                case PREVIOUS_LINE -> screen.retreatLine();
            }
        });
    }
}
