package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.client.ClientFamiliarity;

public record S2CFamiliarityPacket(String dimension, int centerX, int centerZ, int radius, byte[] levels)
        implements CustomPacketPayload {

    public static final Type<S2CFamiliarityPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "s2c_familiarity"));
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CFamiliarityPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(128), S2CFamiliarityPacket::dimension,
            ByteBufCodecs.INT, S2CFamiliarityPacket::centerX,
            ByteBufCodecs.INT, S2CFamiliarityPacket::centerZ,
            PacketCodecs.BYTE_INT, S2CFamiliarityPacket::radius,
            ByteBufCodecs.BYTE_ARRAY, S2CFamiliarityPacket::levels,
            S2CFamiliarityPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(S2CFamiliarityPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!FMLEnvironment.dist.isClient()) return;
            ClientFamiliarity.apply(msg.dimension(), msg.centerX(), msg.centerZ(), msg.radius(), msg.levels());
        });
    }
}
