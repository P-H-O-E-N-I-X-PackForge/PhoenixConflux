package net.phoenix.conflux.common.dimension;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.List;

/**
 * What is in the chest in the middle of the ethereal spawn: the books and the terminal of the suite, and a guide that
 * holds what the screens around it say. It is filled in directly, not by a loot table, so a book from a mod that is not
 * there is simply left out.
 */
public final class EtherealSpawnChest {

    private static final String[] ITEMS = { "phantasia:phantasia_manual", "phoenix_archive:lore_tablet",
            "phoenix_chronicles:chronicle_book", "ars_nouveau:worn_notebook",
            "integrateddynamics:on_the_dynamics_of_integration" };

    private static final String[] GUIDE_PAGES = {
            "GUIDE TO THE CONFLUX\n\nEverything the screens of the threshold say, to read again whenever you like.\n\nYour first choice is free. You make it once, so read first.",
            "HOW TO READ THE SCREENS\n\nClick a button, or an icon with an outline, to use it. Use the arrows to turn the page, or right-click anywhere else on a screen to go to the next one.",
            "THE CONFLUX\n\nA body of knowledge that grows as you work, and a place that answers to it.\n\nYour team has one Conflux. Whatever one of you researches, all of you have.",
            "RESEARCH\n\nEach discipline is a tree. Finishing a node opens new recipes, machines or abilities for your whole team.\n\nSome things stay locked until the Conflux teaches them.",
            "DATA\n\nResearch is paid in five kinds of data: Material (iron), Biological (slime), Energetic (redstone), Computational (comparator) and Arcane (amethyst, only with Ars Nouveau).",
            "MAKING DATA\n\nData-producer machines make it. Spend it at a research terminal, on the nodes of your path.\n\nEach discipline leans on different kinds, so what you build first depends on what you choose.",
            "THE PHOENIX\n\nRebirth through consumption. Fire, heat and raw energy: forges, reactors, reactions that burn hot.\n\nIt opens through Ember Awakening and you commit at The Pyre.",
            "THE PHOENIX\n\nChoose it if you want power and speed, and do not mind handling a lot of heat.\n\nChanging your mind costs energetic and material data.",
            "THE SCULK\n\nA network that remembers every death that fed it. Not a parasite: a library.\n\nLiving systems: growth, sensing, signals, and information that spreads.",
            "THE SCULK\n\nIt opens through First Contact and you commit at The Joining.\n\nChoose it if you like patient, sprawling builds and machines that sense and respond. Changing costs biological and material data.",
            "THE VOID\n\nBefore the first thing there was the space between things. It was patient.\n\nSpace and computation: storage, distance, odd geometry and the arcane.",
            "THE VOID\n\nIt opens through First Silence and you commit at The Inversion.\n\nChoose it if you like logistics, dimensions and precise control. Changing costs computational and arcane data.",
            "COMMITTING\n\nEvery path has a commitment node: The Pyre, The Joining, The Inversion. Researching it commits you, and the research after it is built on that.",
            "CHANGING YOUR PATH\n\nAbandon it from the Conflux button in your inventory, or at a terminal (only there once committed). It costs research data, and ten times as much once you have committed, and you lose the research of the path you leave.",
            "AFTER YOU CHOOSE\n\nYou are taken to the realm of your discipline. Your quest book has a chapter for your path, and the first quests tell you where to begin.\n\nReturn here with /conflux dimension return.",
            "THE HUD BAR\n\nOpen your inventory: a row of small buttons runs along the top. Quest book, map, research and the star map.\n\nDrag them where you like. The settings button at the end hides, resizes or resets them.",
            "CONTINUUM\n\nA map of the sky that is really there: stars, clouds and black holes you can fly to.\n\nOpen the star map from the HUD bar, pick a body, and send a mission there." };

    private EtherealSpawnChest() {}

    private static ItemStack guide() {
        List<Filterable<Component>> pages = new ArrayList<>();
        for (String page : GUIDE_PAGES) pages.add(Filterable.passThrough(Component.literal(page)));
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent(Filterable.passThrough("Guide to the Conflux"), "The Conflux", 0, pages, true));
        return book;
    }

    /** What the chest holds: the books and the terminal of the mods that are installed, and the guide. */
    public static List<ItemStack> contents() {
        List<ItemStack> stacks = new ArrayList<>();
        for (String id : ITEMS) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
            if (item != Items.AIR) stacks.add(new ItemStack(item));
        }
        stacks.add(guide());
        return stacks;
    }

    public static void fill(Container chest) {
        chest.clearContent();
        int slot = 0;
        for (ItemStack stack : contents()) {
            if (slot >= chest.getContainerSize()) break;
            chest.setItem(slot++, stack);
        }
    }
}
