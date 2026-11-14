package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record S2CPlayCutscenePacket(ResourceLocation id) implements CustomPacketPayload {

    public static final Type<S2CPlayCutscenePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "s2_c_play_cutscene_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CPlayCutscenePacket> STREAM_CODEC = StreamCodec
            .composite(
                    ResourceLocation.STREAM_CODEC, S2CPlayCutscenePacket::id,
                    S2CPlayCutscenePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(S2CPlayCutscenePacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!FMLEnvironment.dist.isClient()) return;

            net.phoenix.conflux.client.cinema.cutscene.CutsceneManager.play(msg.id());
        });
    }
}
