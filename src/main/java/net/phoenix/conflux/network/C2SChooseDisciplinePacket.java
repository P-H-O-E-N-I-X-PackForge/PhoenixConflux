package net.phoenix.conflux.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.conflux.common.research.ResearchTeamHelper;
import net.phoenix.conflux.common.research.ResearchTreeRegistry;
import net.phoenix.conflux.common.research.WorldResearchData;

import java.util.UUID;

public record C2SChooseDisciplinePacket(String disciplineId) implements CustomPacketPayload {

    public static final Type<C2SChooseDisciplinePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2_s_choose_discipline_packet"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SChooseDisciplinePacket> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.STRING_UTF8, C2SChooseDisciplinePacket::disciplineId,
                    C2SChooseDisciplinePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SChooseDisciplinePacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = ((net.minecraft.server.level.ServerPlayer) ctx.player());
            if (player == null) return;
            if (!(player.level() instanceof ServerLevel level)) return;

            UUID teamId = ResearchTeamHelper.getTeamId(player);
            if (teamId == null) return;

            boolean success = WorldResearchData.get(level)
                    .chooseDiscipline(teamId, pkt.disciplineId, ResearchTreeRegistry.INSTANCE);
            if (!success) {
                String current = WorldResearchData.get(level).getDiscipline(teamId);
                if (current == null) {
                    boolean hasTree = ResearchTreeRegistry.INSTANCE.getAllTrees().stream()
                            .anyMatch(t -> t.isDisciplineTree() && pkt.disciplineId.equals(t.discipline));
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(hasTree ?
                            "\u00a76[Conflux] \u00a7cThat path is sealed: it is not open to your team yet." :
                            "\u00a76[Conflux] \u00a7cThat path has no research tree yet, so it cannot be chosen. A " +
                                    "tree with \"discipline\": \"" + pkt.disciplineId + "\" has to exist."),
                            false);
                }
                if (current != null) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "\u00a76[Conflux] \u00a77You already follow \u00a7r" + current +
                                    "\u00a77. A path is changed by " +
                                    "abandoning it from the Conflux button or at a research terminal (only there once " +
                                    "committed), which costs research data (a great deal more " +
                                    "once you have committed)."),
                            false);
                }
            }
            if (success) {
                var theme = net.phoenix.conflux.common.dimension.DisciplineThemeRegistry.getTheme(pkt.disciplineId);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "\u00a76[Conflux] \u00a77Path chosen: \u00a7r" +
                                (theme != null ? theme.displayName : pkt.disciplineId) +
                                "\u00a77. Entering your discipline realm..."),
                        false);
                ConfluxNetwork.syncResearchToPlayer(player);
                net.phoenix.conflux.api.ConfluxHooks.fireTeam(player.server, teamId,
                        net.phoenix.conflux.api.ConfluxHooks.CONFLUX_DISCIPLINE_CHOSEN,
                        net.phoenix.conflux.api.ConfluxHooks.data("discipline",
                                pkt.disciplineId));

                net.phoenix.conflux.api.event.ConfluxEvents.teamChanged(player.server,
                        teamId);
            }
        });
    }
}
