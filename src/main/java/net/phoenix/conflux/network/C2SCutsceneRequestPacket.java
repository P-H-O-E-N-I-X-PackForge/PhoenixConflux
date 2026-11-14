package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.cinema.Cutscenes;

public record C2SCutsceneRequestPacket(ResourceLocation cutscene) implements CustomPacketPayload {

    public static final Type<C2SCutsceneRequestPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2_s_cutscene_request_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SCutsceneRequestPacket> STREAM_CODEC = StreamCodec
            .composite(
                    ResourceLocation.STREAM_CODEC, C2SCutsceneRequestPacket::cutscene,
                    C2SCutsceneRequestPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SCutsceneRequestPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var player = ((net.minecraft.server.level.ServerPlayer) ctx.player());
            if (player != null) Cutscenes.play(player, msg.cutscene());
        });
    }
}
