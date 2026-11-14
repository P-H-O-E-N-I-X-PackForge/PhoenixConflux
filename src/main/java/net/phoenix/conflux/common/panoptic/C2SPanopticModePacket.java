package net.phoenix.conflux.common.panoptic;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The Engine's screen asking to switch what its tree gives. The leaves it costs are taken from the player's pack. */
public record C2SPanopticModePacket(BlockPos controller) implements CustomPacketPayload {

    public static final Type<C2SPanopticModePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixconflux", "c2s_panoptic_mode"));
    public static final StreamCodec<RegistryFriendlyByteBuf, C2SPanopticModePacket> STREAM_CODEC = StreamCodec.of(
            (buf, m) -> buf.writeBlockPos(m.controller), buf -> new C2SPanopticModePacket(buf.readBlockPos()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(C2SPanopticModePacket msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(msg.controller.getX() + 0.5, msg.controller.getY() + 0.5,
                    msg.controller.getZ() + 0.5) > 64 * 64) {
                return;
            }
            PanopticEngineMachine engine = PanopticEngineMachine.at(player.serverLevel(), msg.controller);
            if (engine == null || !engine.isFormed()) return;
            String said = engine.switchModeFromScreen(player);
            S2CPanopticStatePacket.send(player, S2CPanopticStatePacket.withMessage(player, msg.controller, said));
        });
    }
}
