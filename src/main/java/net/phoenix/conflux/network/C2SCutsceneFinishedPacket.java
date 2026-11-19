package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.cinema.Cutscenes;

/** The cutscene a player was in is over, whether it ran to the end or they skipped it. */
public record C2SCutsceneFinishedPacket(long token, ResourceLocation cutscene) implements CustomPacketPayload {

    public static final Type<C2SCutsceneFinishedPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2s_cutscene_finished"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SCutsceneFinishedPacket> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.VAR_LONG, C2SCutsceneFinishedPacket::token,
                    ResourceLocation.STREAM_CODEC, C2SCutsceneFinishedPacket::cutscene,
                    C2SCutsceneFinishedPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SCutsceneFinishedPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) Cutscenes.finish(player, msg.token(), msg.cutscene());
        });
    }
}
