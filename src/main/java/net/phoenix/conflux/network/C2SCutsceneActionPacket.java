package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.cinema.CutsceneActions;

public record C2SCutsceneActionPacket(ResourceLocation cutscene, ResourceLocation action)
        implements CustomPacketPayload {

    public static final Type<C2SCutsceneActionPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2_s_cutscene_action_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SCutsceneActionPacket> STREAM_CODEC = StreamCodec
            .composite(
                    ResourceLocation.STREAM_CODEC, C2SCutsceneActionPacket::cutscene,
                    ResourceLocation.STREAM_CODEC, C2SCutsceneActionPacket::action,
                    C2SCutsceneActionPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SCutsceneActionPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var player = ((net.minecraft.server.level.ServerPlayer) ctx.player());
            if (player != null) CutsceneActions.trigger(player, msg.cutscene(), msg.action());
        });
    }
}
