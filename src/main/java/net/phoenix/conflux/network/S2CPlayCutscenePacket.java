package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.cinema.spec.SpecLimits;

import java.util.List;

/**
 * Tells a client to play a cutscene: which one, the token of the session the server began for it (the client has to
 * give it back with everything it asks), which conditions of the cutscene are true for the player (by the text of the
 * condition), and whether it is a replay.
 */
public record S2CPlayCutscenePacket(ResourceLocation id, long token, List<String> trueConditions, boolean replay)
        implements CustomPacketPayload {

    public static final Type<S2CPlayCutscenePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "s2_c_play_cutscene_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CPlayCutscenePacket> STREAM_CODEC = StreamCodec
            .composite(
                    ResourceLocation.STREAM_CODEC, S2CPlayCutscenePacket::id,
                    ByteBufCodecs.VAR_LONG, S2CPlayCutscenePacket::token,
                    ByteBufCodecs.stringUtf8(2048).apply(ByteBufCodecs.list(SpecLimits.MAX_PAGES * 4)),
                    S2CPlayCutscenePacket::trueConditions,
                    ByteBufCodecs.BOOL, S2CPlayCutscenePacket::replay,
                    S2CPlayCutscenePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(S2CPlayCutscenePacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!FMLEnvironment.dist.isClient()) return;
            net.phoenix.conflux.client.cinema.cutscene.CutsceneManager.play(msg);
        });
    }
}
