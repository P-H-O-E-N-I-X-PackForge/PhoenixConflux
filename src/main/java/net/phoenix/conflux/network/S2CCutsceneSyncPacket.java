package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.cinema.spec.SpecLimits;

/**
 * One cutscene, as the server has it, for the client to read what it shows from. A reset comes first, so a cutscene the
 * server no longer has is not kept. A file longer than {@link SpecLimits#MAX_JSON_CHARS} is never sent.
 */
public record S2CCutsceneSyncPacket(boolean isReset, ResourceLocation id, String json) implements CustomPacketPayload {

    private static final ResourceLocation NONE = ResourceLocation.fromNamespaceAndPath("minecraft", "none");

    public static final Type<S2CCutsceneSyncPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "s2c_cutscene_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, S2CCutsceneSyncPacket> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.BOOL, S2CCutsceneSyncPacket::isReset,
                    ResourceLocation.STREAM_CODEC, S2CCutsceneSyncPacket::id,
                    ByteBufCodecs.stringUtf8(SpecLimits.MAX_JSON_CHARS), S2CCutsceneSyncPacket::json,
                    S2CCutsceneSyncPacket::new);

    public static S2CCutsceneSyncPacket reset() {
        return new S2CCutsceneSyncPacket(true, NONE, "");
    }

    public static S2CCutsceneSyncPacket of(ResourceLocation id, String json) {
        return new S2CCutsceneSyncPacket(false, id, json);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(S2CCutsceneSyncPacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!FMLEnvironment.dist.isClient()) return;
            net.phoenix.conflux.client.cinema.cutscene.CutsceneManager.sync(msg);
        });
    }
}
