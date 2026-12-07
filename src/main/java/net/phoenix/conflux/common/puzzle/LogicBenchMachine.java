package net.phoenix.conflux.common.puzzle;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.misc.EnergyContainerList;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.phoenixvine.wiki.ui.hud.HudModel;
import net.phoenixvine.wiki.ui.hud.HudTheme;
import net.phoenixvine.wiki.ui.hud.MachineHud;

import brachy.modularui.value.sync.IntSyncValue;
import brachy.modularui.value.sync.PanelSyncManager;
import brachy.modularui.value.sync.StringSyncValue;

import java.util.ArrayList;
import java.util.List;

/**
 * Makes research data by puzzle instead of by computation. Put a data item and the thing to research in an input bus,
 * build the circuit the bench asks for on its board, and the bench writes the research to the data item.
 *
 * <p>
 * The board is read from the world: the input and output ports fix its position and direction, and everything
 * between them is whatever the player built.
 */
public class LogicBenchMachine extends WorkableElectricMultiblockMachine {

    public static final int ROWS = 7;
    public static final int COLS = 9;
    private static final int SCAN_INTERVAL = 20;
    private static final long EU_PER_RESEARCH = 8_192L * 20;
    private static final int RADIUS = 12;

    private int cooldown;

    // what the screen shows; the server fills them in and they are synced to the client
    private String status = "";
    private String target = "";
    private String tableText = "";
    private int rowsRight;
    private int rowsTotal;

    public LogicBenchMachine(BlockEntityCreationInfo holder) {
        super(holder);
        this.subscribeServerTick(this::benchTick);
    }

    /** What a research job needs and gives. */
    private record Job(String researchId, String itemName, int level, List<SizedIngredient> inputs, ItemStack output) {}

    private void benchTick() {
        if (isRemote() || getLevel() == null || !isFormed()) return;
        if (--cooldown > 0) return;
        cooldown = SCAN_INTERVAL;

        List<IItemHandlerModifiable> in = handlers(IO.IN);
        Job job = findJob(in);
        if (job == null) {
            say("Put a data stick, orb or module and the item to research in the input bus.", "", "", 0, 0);
            return;
        }

        LogicPuzzle puzzle = LogicPuzzle.generate(job.researchId().hashCode() * 31L + 0x51ED, job.level());
        String table = tableText(puzzle);
        BoardScanner.Cell[][] board = readBoard();
        if (board == null) {
            say("The ports are not where they belong. Rebuild the board.", job.itemName(), table, 0, puzzle.table().length);
            return;
        }

        BoardScanner.Result scan = BoardScanner.scan(board, puzzle.inputs());
        int right = scan.ok() ? rowsRight(puzzle, scan.circuit()) : 0;
        if (!scan.ok()) {
            say(scan.problems().get(0), job.itemName(), table, 0, puzzle.table().length);
            return;
        }
        if (!puzzle.solvedBy(scan.circuit())) {
            say("The circuit is built, but " + right + " of " + puzzle.table().length + " rows are right.",
                    job.itemName(), table, right, puzzle.table().length);
            return;
        }

        List<IItemHandlerModifiable> out = handlers(IO.OUT);
        if (!canInsert(out, job.output())) {
            say("The output bus is full.", job.itemName(), table, right, puzzle.table().length);
            return;
        }
        if (!drawPower()) {
            say("Solved. Waiting for power.", job.itemName(), table, right, puzzle.table().length);
            return;
        }
        for (SizedIngredient ingredient : job.inputs()) take(in, ingredient);
        insert(out, job.output().copy());
        say("Solved. Research written.", job.itemName(), table, puzzle.table().length, puzzle.table().length);
    }

    private void say(String status, String target, String table, int right, int total) {
        if (!status.equals(this.status) || !target.equals(this.target) || right != rowsRight || total != rowsTotal) {
            this.status = status;
            this.target = target;
            this.tableText = table;
            this.rowsRight = right;
            this.rowsTotal = total;
            setChanged();
        }
    }

    // --- the job: which research the inputs ask for

    private List<IItemHandlerModifiable> handlers(IO io) {
        List<IItemHandlerModifiable> out = new ArrayList<>();
        for (IRecipeHandler<?> handler : getCapabilitiesFlat(io, ItemRecipeCapability.CAP)) {
            if (handler instanceof IItemHandlerModifiable item) out.add(item);
        }
        return out;
    }

    private Job findJob(List<IItemHandlerModifiable> in) {
        boolean any = false;
        for (IItemHandlerModifiable handler : in) {
            for (int i = 0; i < handler.getSlots(); i++) {
                if (!handler.getStackInSlot(i).isEmpty()) any = true;
            }
        }
        if (!any) return null;
        for (var type : List.of(GTRecipeTypes.RESEARCH_STATION_RECIPES, GTRecipeTypes.SCANNER_RECIPES)) {
            for (var holder : getLevel().getRecipeManager().getAllRecipesFor(type.get())) {
                Job job = jobFor(holder.value(), in);
                if (job != null) return job;
            }
        }
        return null;
    }

    private static Job jobFor(GTRecipe recipe, List<IItemHandlerModifiable> in) {
        List<com.gregtechceu.gtceu.api.recipe.content.Content> outputs = recipe
                .getOutputContents(ItemRecipeCapability.CAP);
        if (outputs.isEmpty()) return null;
        ItemStack output = ItemRecipeCapability.CAP.of(outputs.getFirst().content()).getItems()[0];
        var research = output.get(GTDataComponents.RESEARCH_ITEM);
        if (research == null) return null;

        List<SizedIngredient> inputs = new ArrayList<>();
        for (var content : recipe.getInputContents(ItemRecipeCapability.CAP)) {
            SizedIngredient ingredient = ItemRecipeCapability.CAP.of(content.content());
            if (!has(in, ingredient)) return null;
            inputs.add(ingredient);
        }
        int level = output.is(GTItems.TOOL_DATA_MODULE.get()) ? 3 : output.is(GTItems.TOOL_DATA_ORB.get()) ? 2 : 1;
        String name = recipe.getInputContents(ItemRecipeCapability.CAP).size() > 1 ?
                ItemRecipeCapability.CAP.of(recipe.getInputContents(ItemRecipeCapability.CAP).get(1).content())
                        .getItems()[0].getHoverName().getString() :
                research.researchId();
        return new Job(research.researchId(), name, level, inputs, output);
    }

    private static boolean has(List<IItemHandlerModifiable> in, SizedIngredient ingredient) {
        int count = 0;
        for (IItemHandlerModifiable handler : in) {
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack stack = handler.getStackInSlot(i);
                if (!stack.isEmpty() && ingredient.ingredient().test(stack)) count += stack.getCount();
            }
        }
        return count >= ingredient.count();
    }

    private static void take(List<IItemHandlerModifiable> in, SizedIngredient ingredient) {
        int left = ingredient.count();
        for (IItemHandlerModifiable handler : in) {
            for (int i = 0; i < handler.getSlots() && left > 0; i++) {
                ItemStack stack = handler.getStackInSlot(i);
                if (stack.isEmpty() || !ingredient.ingredient().test(stack)) continue;
                left -= handler.extractItem(i, left, false).getCount();
            }
        }
    }

    private static boolean canInsert(List<IItemHandlerModifiable> out, ItemStack stack) {
        for (IItemHandlerModifiable handler : out) {
            if (ItemHandlerHelper.insertItemStacked(handler, stack.copy(), true).isEmpty()) return true;
        }
        return false;
    }

    private static void insert(List<IItemHandlerModifiable> out, ItemStack stack) {
        for (IItemHandlerModifiable handler : out) {
            stack = ItemHandlerHelper.insertItemStacked(handler, stack, false);
            if (stack.isEmpty()) return;
        }
    }

    private boolean drawPower() {
        List<IEnergyContainer> containers = new ArrayList<>();
        for (IRecipeHandler<?> handler : getCapabilitiesFlat(IO.IN, EURecipeCapability.CAP)) {
            if (handler instanceof IEnergyContainer container) containers.add(container);
        }
        if (containers.isEmpty()) return false;
        EnergyContainerList list = new EnergyContainerList(containers);
        if (list.getEnergyStored() < EU_PER_RESEARCH) return false;
        list.removeEnergy(EU_PER_RESEARCH);
        return true;
    }

    // --- the board: found by its ports

    private BoardScanner.Cell[][] readBoard() {
        BlockPos a = null;
        BlockPos b = null;
        BlockPos o = null;
        BlockPos origin = getBlockPos();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-RADIUS, -1, -RADIUS),
                origin.offset(RADIUS, 3, RADIUS))) {
            BoardScanner.Cell cell = cellAt(pos);
            if (cell == BoardScanner.Cell.IN_A) a = pos.immutable();
            else if (cell == BoardScanner.Cell.IN_B) b = pos.immutable();
            else if (cell == BoardScanner.Cell.OUT) o = pos.immutable();
        }
        if (a == null || b == null || o == null) return null;

        BoardGeometry geometry = BoardGeometry.fromPorts(a, b, o);
        if (geometry == null) return null;

        BoardScanner.Cell[][] grid = new BoardScanner.Cell[ROWS][COLS];
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) grid[r][c] = cellAt(geometry.at(r, c));
        }
        return grid;
    }

    private BoardScanner.Cell cellAt(BlockPos pos) {
        BlockState state = getLevel().getBlockState(pos);
        return LogicBlocks.cellOf(state.getBlock());
    }

    // --- the screen

    private static int rowsRight(LogicPuzzle puzzle, Circuit circuit) {
        if (circuit.inputs() != puzzle.inputs() || circuit.outputs().length != puzzle.outputs()) return 0;
        int right = 0;
        for (int in = 0; in < puzzle.table().length; in++) {
            if (circuit.evaluate(in) == puzzle.table()[in]) right++;
        }
        return right;
    }

    private static String tableText(LogicPuzzle puzzle) {
        StringBuilder sb = new StringBuilder();
        String[] names = { "A", "B", "C" };
        for (int i = 0; i < puzzle.inputs(); i++) sb.append(names[i]).append(' ');
        sb.append("| Q");
        for (int row = 0; row < puzzle.table().length; row++) {
            sb.append('\n');
            for (int i = 0; i < puzzle.inputs(); i++) sb.append((row >> i) & 1).append(' ');
            sb.append("| ").append(puzzle.table()[row] & 1);
        }
        return sb.toString();
    }

    @Override
    public brachy.modularui.screen.ModularPanel<?> buildUI(brachy.modularui.factory.PosGuiData data,
                                                           PanelSyncManager syncManager,
                                                           brachy.modularui.screen.UISettings settings) {
        syncManager.syncValue("status", 0, new StringSyncValue(() -> status, v -> status = v));
        syncManager.syncValue("target", 0, new StringSyncValue(() -> target, v -> target = v));
        syncManager.syncValue("table", 0, new StringSyncValue(() -> tableText, v -> tableText = v));
        syncManager.syncValue("right", 0, new IntSyncValue(() -> rowsRight, v -> rowsRight = v));
        syncManager.syncValue("total", 0, new IntSyncValue(() -> rowsTotal, v -> rowsTotal = v));
        return MachineHud.build(this, data, syncManager, settings, (id, value) -> {}, this::hudModel);
    }

    private HudModel hudModel() {
        return HudModel.of("Logic Bench")
                .formed(this::isFormed)
                .theme(net.phoenixvine.wiki.ui.hud.HudTheme.DATA)
                .badge(() -> rowsTotal > 0 && rowsRight == rowsTotal ? new HudModel.Badge("SOLVED", HudModel.GREEN) :
                        target.isEmpty() ? new HudModel.Badge("IDLE", HudModel.MID) :
                                new HudModel.Badge("PUZZLE", HudModel.GOLD))
                .subtitle(() -> target.isEmpty() ? "Waiting for research" : "Researching " + target)
                .cells(() -> List.of(
                        HudModel.cell("ROWS", rowsRight + " / " + rowsTotal, "right", HudModel.GREEN),
                        HudModel.cell("POWER", String.format(java.util.Locale.ROOT, "%,d EU", EU_PER_RESEARCH),
                                "per research", HudModel.CYAN)))
                .bars(() -> List.of(new HudModel.Bar("Truth table", rowsTotal == 0 ? 0f : rowsRight / (float) rowsTotal,
                        rowsRight + " / " + rowsTotal, HudModel.PURPLE)))
                .notes(this::notes);
    }

    private List<HudModel.Line> notes() {
        List<HudModel.Line> lines = new ArrayList<>();
        if (!status.isEmpty()) lines.add(HudModel.line(status, HudModel.WHITE));
        if (!tableText.isEmpty()) {
            lines.add(HudModel.heading("BUILD THIS"));
            for (String row : tableText.split("\n")) lines.add(HudModel.line(row, HudModel.MID));
        }
        return lines;
    }
}
