package net.phoenix.conflux.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.common.dimension.ConfluxProgressionEvents;
import net.phoenix.conflux.common.research.ResearchNode;
import net.phoenix.conflux.common.research.ResearchTeamHelper;
import net.phoenix.conflux.common.research.ResearchTree;
import net.phoenix.conflux.common.research.ResearchTreeRegistry;
import net.phoenix.conflux.common.research.WorldResearchData;
import net.phoenix.conflux.common.terminal.ResearchTerminalBlockEntity;

import java.util.UUID;

public record C2SResearchAllPacket(ResourceLocation treeId, BlockPos terminalPos) implements CustomPacketPayload {

    private static final int MAX_PASSES = 64;

    public static final Type<C2SResearchAllPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2s_research_all"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SResearchAllPacket> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, C2SResearchAllPacket::treeId,
            BlockPos.STREAM_CODEC, C2SResearchAllPacket::terminalPos,
            C2SResearchAllPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SResearchAllPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level))
                return;
            if (!(level.getBlockEntity(pkt.terminalPos) instanceof ResearchTerminalBlockEntity terminal)) return;
            if (player.distanceToSqr(pkt.terminalPos.getX() + 0.5, pkt.terminalPos.getY() + 0.5,
                    pkt.terminalPos.getZ() + 0.5) > 64)
                return;

            ResearchTree tree = ResearchTreeRegistry.INSTANCE.getTree(pkt.treeId).orElse(null);
            if (tree == null) return;

            UUID teamId = ResearchTeamHelper.getTeamId(player);
            WorldResearchData data = WorldResearchData.get(level);

            int unlockedCount = 0;
            for (int pass = 0; pass < MAX_PASSES; pass++) {
                boolean progressed = false;
                for (ResearchNode node : tree.getNodes()) {
                    if (node.isCommitmentNode) continue;
                    if (data.getUnlocked(teamId).contains(node.id)) continue;
                    if (node.hidden && !node.isVisible(data.getUnlocked(teamId))) continue;
                    if (data.tryUnlock(teamId, node, terminal, ResearchTreeRegistry.INSTANCE, player)) {
                        progressed = true;
                        unlockedCount++;
                        ConfluxProgressionEvents
                                .onResearchUnlock(player, node, teamId);
                    }
                }
                if (!progressed) break;
            }

            if (unlockedCount > 0) {
                ConfluxNetwork.syncResearchToPlayer(player);
                player.sendSystemMessage(net.minecraft.network.chat.Component
                        .literal("Researched " + unlockedCount + " node" + (unlockedCount == 1 ? "" : "s") + "."));
            } else {
                player.sendSystemMessage(net.minecraft.network.chat.Component
                        .literal("Nothing in this tree can be researched right now."));
            }
        });
    }
}
