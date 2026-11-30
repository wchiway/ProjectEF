package moze_intel.projecte.emc.mappers.recipe;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/** Helpers for mapping fixed recipe outputs without treating display-only examples as actual results. */
public final class RecipeMappingHelper {

	private RecipeMappingHelper() {
	}

	public static ItemStack getFixedResult(Recipe<?> recipe) {
		List<RecipeDisplay> displays = recipe.display();
		if (displays.size() != 1) {
			return ItemStack.EMPTY;
		}
		return getFixedResult(displays.getFirst().result());
	}

	public static ItemStack getFixedResult(SlotDisplay display) {
		if (display instanceof SlotDisplay.ItemStackSlotDisplay stackDisplay) {
			return stackDisplay.stack().create();
		} else if (display instanceof SlotDisplay.ItemSlotDisplay itemDisplay) {
			return new ItemStack(itemDisplay.item());
		}
		// Potion, dye and trim demonstrations may represent many different component-bearing items.
		// These must be mapped from their actual recipe semantics, not the first display example.
		return ItemStack.EMPTY;
	}
}
