package net.phoenix.conflux.common.dimension.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.common.dimension.client.ClientDisciplineProgressionCache;

public record S2CDisciplineProgressionSyncPacket(CompoundTag data) implements CustomPacketPayload {

    public static final Type<S2CDisciplineProgressionSyncPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "s2c_discipline_progression_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CDisciplineProgressionSyncPacket> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.COMPOUND_TAG, S2CDisciplineProgressionSyncPacket::data,
                    S2CDisciplineProgressionSyncPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
                ClientDisciplineProgressionCache.deserializeFromNBT(data);
            }
        });
    }

    public static void send(ServerPlayer player, CompoundTag data) {
        PacketDistributor.sendToPlayer(player, new S2CDisciplineProgressionSyncPacket(data));
    }
}
