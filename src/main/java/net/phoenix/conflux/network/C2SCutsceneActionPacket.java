package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.cinema.CutsceneActions;

/** A cutscene a player is in asks the server to run one of its actions. The server checks the session. */
public record C2SCutsceneActionPacket(long token, ResourceLocation cutscene, ResourceLocation action)
        implements CustomPacketPayload {

    public static final Type<C2SCutsceneActionPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2_s_cutscene_action_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SCutsceneActionPacket> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.VAR_LONG, C2SCutsceneActionPacket::token,
                    ResourceLocation.STREAM_CODEC, C2SCutsceneActionPacket::cutscene,
                    ResourceLocation.STREAM_CODEC, C2SCutsceneActionPacket::action,
                    C2SCutsceneActionPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SCutsceneActionPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                CutsceneActions.trigger(player, msg.token(), msg.cutscene(), msg.action());
            }
        });
    }
}
