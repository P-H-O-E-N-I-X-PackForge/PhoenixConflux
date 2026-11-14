package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.client.ClientResearchCache;

public record S2CResearchDataPacket(byte kind, ResourceLocation id, String json) implements CustomPacketPayload {

    public static final byte RESET = 0;
    public static final byte TREE = 1;
    public static final byte RULE = 2;
    public static final byte REMOVE = 3;

    private static final int MAX_JSON = 1 << 20;

    public static final Type<S2CResearchDataPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "s2_c_research_data_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CResearchDataPacket> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.BYTE, S2CResearchDataPacket::kind,
                    ResourceLocation.STREAM_CODEC, S2CResearchDataPacket::id,
                    ByteBufCodecs.stringUtf8(MAX_JSON), S2CResearchDataPacket::json,
                    S2CResearchDataPacket::new);

    public static S2CResearchDataPacket reset() {
        return new S2CResearchDataPacket(RESET, ResourceLocation.fromNamespaceAndPath("phoenixconflux", "reset"), "");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(S2CResearchDataPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) ClientResearchCache.acceptDefinition(msg.kind, msg.id, msg.json);
        });
    }
}
