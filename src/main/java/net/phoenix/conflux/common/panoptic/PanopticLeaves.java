package net.phoenix.conflux.common.panoptic;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import com.tterrag.registrate.util.entry.ItemEntry;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.phoenix.conflux.PhoenixConflux.REGISTRATE;

/** The leaves the Panoptic Engine's tree sheds, one kind for each discipline. */
public final class PanopticLeaves {

    private PanopticLeaves() {}

    static {
        REGISTRATE.creativeModeTab(() -> net.phoenix.conflux.PhoenixConflux.PHOENIX_CREATIVE_TAB);
    }

    /** A leaf of one discipline's tree. */
    public static class LeafItem extends Item {

        private final String discipline;
        private final String lore;

        public LeafItem(Properties properties, String discipline, String lore) {
            super(properties);
            this.discipline = discipline;
            this.lore = lore;
        }

        public String discipline() {
            return discipline;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                    TooltipFlag flag) {
            tooltip.add(Component.literal("§7" + lore + "§r"));
            tooltip.add(Component.literal("§8Shed by the Panoptic Engine's tree.§r"));
        }
    }

    private static final Map<String, ItemEntry<LeafItem>> LEAVES = new HashMap<>();

    private static ItemEntry<LeafItem> leaf(String discipline, String name, String lore) {
        ItemEntry<LeafItem> entry = REGISTRATE
                .item("panoptic_leaf_" + discipline, p -> new LeafItem(p.stacksTo(64), discipline, lore))
                .lang(name)
                .register();
        LEAVES.put(discipline, entry);
        return entry;
    }

    public static final ItemEntry<LeafItem> PHOENIX = leaf("phoenix", "Leaf of Ash",
            "It is warm. It remembers every fire your team has lit.");
    public static final ItemEntry<LeafItem> SCULK = leaf("sculk", "Leaf of Echo",
            "It hums back whatever is said near it.");
    public static final ItemEntry<LeafItem> VOID = leaf("void", "Leaf of the Null",
            "It weighs nothing, and you have counted it twice.");
    public static final ItemEntry<LeafItem> SEALED_A = leaf("sealed_a", "Leaf of Iron Hours",
            "Stamped, numbered, and never late.");
    public static final ItemEntry<LeafItem> SEALED_B = leaf("sealed_b", "Leaf of Inversion",
            "It is the colour of the leaf beside it.");

    /** The leaf of a discipline, or null if the discipline has none. */
    public static @Nullable ItemEntry<LeafItem> of(@Nullable String discipline) {
        return discipline == null ? null : LEAVES.get(discipline);
    }

    public static void init() {}
}
