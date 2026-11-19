package net.phoenix.conflux.client;

import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.gui.viewer.GTViewerVisibility;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Hides the GT recipes the player's discipline and research do not allow from EMI and JEI. The viewers apply this
 * when they load, and again whenever {@link GTViewerVisibility#refresh()} is called.
 */
public final class ConfluxViewerRules {

    private static boolean registered = false;

    private ConfluxViewerRules() {}

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        GTViewerVisibility.addRule((category, id, entry) -> {
            if (!(entry instanceof GTRecipe recipe)) return true;
            return !ConfluxRecipeVisibility.hidden(id, outputsOf(recipe), false);
        });
    }

    private static List<ItemStack> outputsOf(GTRecipe recipe) {
        List<ItemStack> outputs = new ArrayList<>();
        for (var content : recipe.getOutputContents(ItemRecipeCapability.CAP)) {
            for (var entry : ItemRecipeCapability.CAP.toViewerEntries(content)) {
                var stacks = entry.entries().getStacks();
                if (!stacks.isEmpty() && stacks.get(0) instanceof ItemStack stack && !stack.isEmpty()) {
                    outputs.add(stack);
                }
            }
        }
        return outputs;
    }
}
