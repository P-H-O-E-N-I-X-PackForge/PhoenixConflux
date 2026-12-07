package net.phoenix.conflux.common.panoptic;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.misc.EnergyContainerList;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.common.machine.owner.MachineOwner;
import com.gregtechceu.gtceu.common.machine.owner.PlayerOwner;
import com.gregtechceu.gtceu.utils.ExtendedUseOnContext;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.phoenix.conflux.common.research.WorldResearchData;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.phoenix.conflux.ConfluxDataType;
import net.phoenix.conflux.common.hatch.ConfluxDataHatchPartMachine;
import net.phoenixvine.wiki.util.TeamUtils;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PanopticEngineMachine extends WorkableElectricMultiblockMachine {

    private static final int REFRESH_TICKS = 20;

    @SaveField
    @SyncToClient
    private float growth = 0f;
    @SaveField
    @SyncToClient
    private long treeSeed = 0L;

    @SaveField
    @SyncToClient
    private int disciplineIndex = 3;

    /** What the tree gives once the Engine is complete: leaves it sheds, or power. */
    public static final int MODE_LEAVES = 0;
    public static final int MODE_POWER = 1;
    private static final int LEAF_PERIOD_TICKS = 1200;
    private static final int LEAVES_TO_CHANGE_MODE = 8;
    private static final long POWER_PER_TICK = GTValues.V[GTValues.UHV] * 16L;

    @SaveField
    @SyncToClient
    private int mode = MODE_LEAVES;
    @SaveField
    private int leafClock = 0;
    private boolean complete = false;

    private float shownGrowth = -1f;
    private long lastShownNanos = 0L;

    public PanopticEngineMachine(BlockEntityCreationInfo holder) {
        super(holder);
        this.subscribeServerTick(this::refresh);
        this.subscribeServerTick(this::reward);
    }

    private void refresh() {
        if (isRemote() || !isFormed() || !(getLevel() instanceof ServerLevel level)) return;
        if (getOffsetTimer() % REFRESH_TICKS != 0) return;
        UUID team = team();
        if (team == null) return;

        complete = WorldResearchData.get(level).hasFlag(team, PanopticData.COMPLETE_FLAG);
        PanopticData data = PanopticData.get(level);
        float g = data.growth(team);
        long seed = data.team(team).seed;
        int disc = indexOf(PanopticService.discipline(level, team));

        if (g != growth) {
            growth = g;
            getSyncDataHolder().markClientSyncFieldDirty("growth");
        }
        if (seed != treeSeed) {
            treeSeed = seed;
            getSyncDataHolder().markClientSyncFieldDirty("treeSeed");
        }
        if (disc != disciplineIndex) {
            disciplineIndex = disc;
            getSyncDataHolder().markClientSyncFieldDirty("disciplineIndex");
        }
        setChanged();
    }

    private @Nullable UUID team() {
        MachineOwner owner = getOwner();
        if (owner == null) return null;
        if (owner instanceof PlayerOwner) return TeamUtils.getTeamIdOrPlayerFallback(owner.getUUID());
        return owner.getUUID();
    }

    private static int indexOf(@Nullable String discipline) {
        if (discipline == null) return 3;
        return switch (discipline) {
            case "phoenix" -> 0;
            case "sculk" -> 1;
            case "void" -> 2;
            case "sealed_a" -> 4;
            case "sealed_b" -> 5;
            default -> 3;
        };
    }

    /** The tree's reward: a leaf every so often, or a steady flood of power. */
    private void reward() {
        if (isRemote() || !isFormed() || !complete) return;
        if (mode == MODE_POWER) {
            List<IEnergyContainer> containers = new ArrayList<>();
            for (IRecipeHandler<?> handler : getCapabilitiesFlat(IO.OUT, EURecipeCapability.CAP)) {
                if (handler instanceof IEnergyContainer container) containers.add(container);
            }
            if (!containers.isEmpty()) new EnergyContainerList(containers).changeEnergy(POWER_PER_TICK);
            return;
        }
        if (++leafClock < LEAF_PERIOD_TICKS) return;
        var leaf = PanopticLeaves.of(getDiscipline());
        if (leaf == null) return;
        ItemStack stack = new ItemStack(leaf.get());
        for (IRecipeHandler<?> handler : getCapabilitiesFlat(IO.OUT, ItemRecipeCapability.CAP)) {
            if (handler instanceof IItemHandlerModifiable items &&
                    ItemHandlerHelper.insertItemStacked(items, stack.copy(), true).isEmpty()) {
                ItemHandlerHelper.insertItemStacked(items, stack, false);
                leafClock = 0;
                setChanged();
                return;
            }
        }
        // no room: keep the leaf waiting rather than losing it
        leafClock = LEAF_PERIOD_TICKS;
    }

    /** Give the Engine leaves of your discipline to change what its tree gives. */
    private InteractionResult changeMode(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof PanopticLeaves.LeafItem leaf)) return InteractionResult.PASS;
        if (!complete) {
            player.displayClientMessage(Component.literal("\u00a7cThe Engine has not finished seeing you yet."), true);
            return InteractionResult.CONSUME;
        }
        if (!leaf.discipline().equals(getDiscipline())) {
            player.displayClientMessage(Component.literal("\u00a7cThe Engine does not know that kind of leaf."), true);
            return InteractionResult.CONSUME;
        }
        if (held.getCount() < LEAVES_TO_CHANGE_MODE) {
            player.displayClientMessage(Component.literal("\u00a7cIt wants " + LEAVES_TO_CHANGE_MODE + " leaves."), true);
            return InteractionResult.CONSUME;
        }
        held.shrink(LEAVES_TO_CHANGE_MODE);
        mode = mode == MODE_LEAVES ? MODE_POWER : MODE_LEAVES;
        leafClock = 0;
        getSyncDataHolder().markClientSyncFieldDirty("mode");
        setChanged();
        player.displayClientMessage(Component.literal(mode == MODE_POWER ?
                "\u00a76The tree turns to power." : "\u00a7aThe tree sheds its leaves again."), true);
        return InteractionResult.CONSUME;
    }

    /**
     * The screen's button: switch what the tree gives, paying the leaves out of the player's pack. Returns what to tell
     * the player.
     */
    public String switchModeFromScreen(ServerPlayer player) {
        if (!complete) return "The Engine has not finished seeing you yet.";
        int have = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof PanopticLeaves.LeafItem leaf && leaf.discipline().equals(getDiscipline())) {
                have += stack.getCount();
            }
        }
        if (have < LEAVES_TO_CHANGE_MODE) {
            return "It wants " + LEAVES_TO_CHANGE_MODE + " of your leaves in your pack. You have " + have + ".";
        }
        int left = LEAVES_TO_CHANGE_MODE;
        for (ItemStack stack : player.getInventory().items) {
            if (left <= 0) break;
            if (stack.getItem() instanceof PanopticLeaves.LeafItem leaf && leaf.discipline().equals(getDiscipline())) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }
        mode = mode == MODE_LEAVES ? MODE_POWER : MODE_LEAVES;
        leafClock = 0;
        getSyncDataHolder().markClientSyncFieldDirty("mode");
        setChanged();
        return mode == MODE_POWER ? "The tree turns to power." : "The tree sheds its leaves again.";
    }

    public static int leavesToChangeMode() {
        return LEAVES_TO_CHANGE_MODE;
    }

    public int getMode() {
        return mode;
    }

    public @Nullable String pay(PanopticOffering offering) {
        if (offering.isFree()) return null;
        List<String> missing = new ArrayList<>();

        long[] stored = new long[ConfluxDataType.values().length];
        List<ConfluxDataHatchPartMachine> dataHatches = new ArrayList<>();
        for (MultiblockPartMachine part : getParts()) {
            if (part instanceof ConfluxDataHatchPartMachine hatch && hatch.getIo() == IO.IN) {
                dataHatches.add(hatch);
                for (ConfluxDataType t : ConfluxDataType.values()) stored[t.ordinal()] += hatch.stored(t);
            }
        }
        for (ConfluxDataType t : ConfluxDataType.values()) {
            long need = offering.data()[t.ordinal()];
            if (need > stored[t.ordinal()]) {
                missing.add(String.format(java.util.Locale.ROOT, "%,d more %s", need - stored[t.ordinal()],
                        t.displayName));
            }
        }

        List<NotifiableFluidTank> tanks = new ArrayList<>();
        for (MultiblockPartMachine part : getParts()) {
            for (NotifiableFluidTank tank : part.getTraits(NotifiableFluidTank.class)) {
                if (tank.handlerIO == IO.IN || tank.handlerIO == IO.BOTH) tanks.add(tank);
            }
        }
        for (PanopticOffering.FluidCost cost : offering.fluids()) {
            Fluid fluid = fluidOf(cost.fluidId());
            int have = 0;
            for (NotifiableFluidTank tank : tanks) {
                have += tank.drainInternal(new FluidStack(fluid, Integer.MAX_VALUE), IFluidHandler.FluidAction.SIMULATE)
                        .getAmount();
            }
            if (have < cost.millibuckets()) {
                missing.add(String.format(java.util.Locale.ROOT, "%,d more mB of %s", cost.millibuckets() - have,
                        new FluidStack(fluid, 1).getHoverName().getString()));
            }
        }
        if (!missing.isEmpty()) return "The Engine lacks " + String.join(", ", missing) + ".";

        for (ConfluxDataType t : ConfluxDataType.values()) {
            long need = offering.data()[t.ordinal()];
            for (ConfluxDataHatchPartMachine hatch : dataHatches) {
                if (need <= 0) break;
                need -= hatch.withdraw(t, need);
            }
        }
        for (PanopticOffering.FluidCost cost : offering.fluids()) {
            Fluid fluid = fluidOf(cost.fluidId());
            int need = cost.millibuckets();
            for (NotifiableFluidTank tank : tanks) {
                if (need <= 0) break;
                need -= tank.drainInternal(new FluidStack(fluid, need), IFluidHandler.FluidAction.EXECUTE).getAmount();
            }
        }
        return null;
    }

    private static Fluid fluidOf(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Fluid fluid = rl == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(rl);
        return fluid == Fluids.EMPTY ? Fluids.WATER : fluid;
    }

    public static @Nullable PanopticEngineMachine at(Level level, BlockPos pos) {
        return MetaMachine.getMachine(level, pos) instanceof PanopticEngineMachine e ? e : null;
    }

    @Override
    public brachy.modularui.screen.ModularPanel<?> buildUI(brachy.modularui.factory.PosGuiData data,
                                                           brachy.modularui.value.sync.PanelSyncManager syncManager,
                                                           brachy.modularui.screen.UISettings settings) {
        return net.phoenixvine.wiki.ui.hud.MachineHud.build(this, data, syncManager, settings, (id, value) -> {},
                this::hudModel);
    }

    private String disciplineName() {
        String d = getDiscipline();
        if (d == null) return "none yet";
        return switch (d) {
            case "phoenix" -> "Phoenix";
            case "sculk" -> "Sculk";
            case "void" -> "Void";
            case "sealed_a" -> "Sealed A";
            case "sealed_b" -> "Sealed B";
            default -> d;
        };
    }

    private net.phoenixvine.wiki.ui.hud.HudModel hudModel() {
        var T = net.phoenixvine.wiki.ui.hud.HudTheme.ASTRAL;
        return net.phoenixvine.wiki.ui.hud.HudModel.of("Panoptic Engine")
                .theme(T)
                .formed(this::isFormed)
                .hero(net.phoenixvine.wiki.ui.hud.Heroes.constellation(getBlockPos().asLong(), net.phoenixvine.wiki.ui.hud.Heroes.eased(() -> growth), T.accent()), 44)
                .badge(() -> growth >= 0.999f ? (mode == MODE_POWER ? new net.phoenixvine.wiki.ui.hud.HudModel.Badge("POWER", net.phoenixvine.wiki.ui.hud.HudModel.GOLD) :
                        new net.phoenixvine.wiki.ui.hud.HudModel.Badge("SHEDDING", net.phoenixvine.wiki.ui.hud.HudModel.GREEN)) : new net.phoenixvine.wiki.ui.hud.HudModel.Badge("GROWING", net.phoenixvine.wiki.ui.hud.HudModel.CYAN))
                .subtitle(() -> growth >= 0.999f ? "The tree is whole" : "The tree grows as it sees you")
                .cells(() -> java.util.List.of(
                        net.phoenixvine.wiki.ui.hud.HudModel.cell("DISCIPLINE", disciplineName(), "decides the leaves", net.phoenixvine.wiki.ui.hud.HudModel.PURPLE),
                        net.phoenixvine.wiki.ui.hud.HudModel.cell("GROWTH", String.format(java.util.Locale.ROOT, "%.0f%%", growth * 100f), "of the tree",
                                net.phoenixvine.wiki.ui.hud.HudModel.GREEN),
                        net.phoenixvine.wiki.ui.hud.HudModel.cell("GIVES", mode == MODE_POWER ? "Power" : "Leaves",
                                mode == MODE_POWER ? "steady EU" : "one every minute", net.phoenixvine.wiki.ui.hud.HudModel.GOLD),
                        net.phoenixvine.wiki.ui.hud.HudModel.cell("TO SWITCH", LEAVES_TO_CHANGE_MODE + " leaves", "sneak-click holding them",
                                net.phoenixvine.wiki.ui.hud.HudModel.CYAN)))
                .bars(() -> java.util.List.of(new net.phoenixvine.wiki.ui.hud.HudModel.Bar("Growth", growth,
                        String.format(java.util.Locale.ROOT, "%.0f%%", growth * 100f), net.phoenixvine.wiki.ui.hud.HudModel.GREEN)))
                .notes(() -> java.util.List.of(net.phoenixvine.wiki.ui.hud.HudModel.line(
                        "Sneak-click with an empty hand to open the tree. Hold your discipline's leaves to switch it.",
                        net.phoenixvine.wiki.ui.hud.HudModel.MID)))
                .math(() -> java.util.List.of(
                        net.phoenixvine.wiki.ui.hud.HudModel.heading("REWARD"),
                        net.phoenixvine.wiki.ui.hud.HudModel.line("a finished tree sheds a leaf every " + LEAF_PERIOD_TICKS / 20 + " seconds", net.phoenixvine.wiki.ui.hud.HudModel.MID),
                        net.phoenixvine.wiki.ui.hud.HudModel.line("or gives " + (POWER_PER_TICK) + " EU/t in power mode", net.phoenixvine.wiki.ui.hud.HudModel.MID),
                        net.phoenixvine.wiki.ui.hud.HudModel.heading("MODE"),
                        net.phoenixvine.wiki.ui.hud.HudModel.line(LEAVES_TO_CHANGE_MODE + " leaves of your discipline switch it", net.phoenixvine.wiki.ui.hud.HudModel.MID)))
                .graph("growth %", net.phoenixvine.wiki.ui.hud.HudModel.GREEN, () -> growth * 100f, 100.0f);
    }

    @Override
    public InteractionResult onUse(ExtendedUseOnContext context) {
        if (context.getPlayer().isShiftKeyDown() && isFormed() && context.getPlayer() instanceof ServerPlayer shifter &&
                shifter.getMainHandItem().getItem() instanceof PanopticLeaves.LeafItem) {
            return changeMode(shifter);
        }
        if (!context.getPlayer().isShiftKeyDown()) return super.onUse(context);
        if (!isFormed()) return super.onUse(context);
        if (context.getPlayer() instanceof ServerPlayer player) {
            S2CPanopticStatePacket.send(player, S2CPanopticStatePacket.of(player, getBlockPos(), true, null));
        }
        return InteractionResult.sidedSuccess(isRemote());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (getLevel() != null && getLevel().isClientSide) {
            net.phoenix.conflux.client.PanopticWorldRenderer.add(this);
        }
    }

    @Override
    public void onUnload() {
        if (getLevel() != null && getLevel().isClientSide) {
            net.phoenix.conflux.client.PanopticWorldRenderer.remove(this);
        }
        super.onUnload();
    }

    public float getGrowth() {
        return growth;
    }

    public long getTreeSeed() {
        return treeSeed;
    }

    public @Nullable String getDiscipline() {
        return switch (disciplineIndex) {
            case 0 -> "phoenix";
            case 1 -> "sculk";
            case 2 -> "void";
            case 4 -> "sealed_a";
            case 5 -> "sealed_b";
            default -> null;
        };
    }

    public float shownGrowth() {
        long now = System.nanoTime();
        if (shownGrowth < 0f) {
            shownGrowth = growth;
        } else {
            float dt = Math.min(0.25f, (now - lastShownNanos) / 1_000_000_000f);
            shownGrowth += (growth - shownGrowth) * Math.min(1f, dt * 0.9f);
            if (Math.abs(growth - shownGrowth) < 0.0005f) shownGrowth = growth;
        }
        lastShownNanos = now;
        return shownGrowth;
    }
}
