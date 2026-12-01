package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.common.research.ResearchTreeEditStore;

public record C2SEditResearchTreePacket(ResourceLocation treeId, String json) implements CustomPacketPayload {

    private static final int MAX_JSON = 1 << 20;

    public static final Type<C2SEditResearchTreePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2s_edit_research_tree"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SEditResearchTreePacket> STREAM_CODEC = StreamCodec
            .composite(
                    ResourceLocation.STREAM_CODEC, C2SEditResearchTreePacket::treeId,
                    ByteBufCodecs.stringUtf8(MAX_JSON), C2SEditResearchTreePacket::json,
                    C2SEditResearchTreePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SEditResearchTreePacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (!player.hasPermissions(2)) {
                player.sendSystemMessage(Component.literal(
                        "§c[Conflux] NOT saved: editing research needs operator permission (level 2) on this server."));
                return;
            }
            boolean delete = pkt.json.isEmpty();
            String error = delete ? ResearchTreeEditStore.delete(player.server, pkt.treeId) :
                    ResearchTreeEditStore.apply(player.server, pkt.treeId, pkt.json);
            if (error == null) {
                player.displayClientMessage(
                        Component.literal((delete ? "Deleted research tree " : "Saved research tree ") + pkt.treeId),
                        true);
            } else {
                player.sendSystemMessage(Component.literal("\u00a7c[Conflux] NOT saved (" + pkt.treeId + "): " + error));
            }
        });
    }
}
