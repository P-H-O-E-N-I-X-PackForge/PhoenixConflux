package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.cinema.Cutscenes;

/**
 * A cutscene a player is in asks to go on to another, by a choice. The server only does it for a cutscene the current
 * one leads to.
 */
public record C2SCutsceneRequestPacket(long token, ResourceLocation from, ResourceLocation to)
        implements CustomPacketPayload {

    public static final Type<C2SCutsceneRequestPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2_s_cutscene_request_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SCutsceneRequestPacket> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.VAR_LONG, C2SCutsceneRequestPacket::token,
                    ResourceLocation.STREAM_CODEC, C2SCutsceneRequestPacket::from,
                    ResourceLocation.STREAM_CODEC, C2SCutsceneRequestPacket::to,
                    C2SCutsceneRequestPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SCutsceneRequestPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                Cutscenes.request(player, msg.token(), msg.from(), msg.to());
            }
        });
    }
}
