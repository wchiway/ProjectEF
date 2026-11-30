package moze_intel.projecte.gameObjs.customRecipes;

import java.util.function.Function;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * Utilities for adapting a vanilla shapeless recipe's codecs to ProjectE's recipe wrapper.
 */
public final class PERecipeSerializer {

	private PERecipeSerializer() {
	}

	public static <RECIPE extends WrappedShapelessRecipe> RecipeSerializer<RECIPE> wrapped(Function<ShapelessRecipe, RECIPE> wrapper) {
		return new RecipeSerializer<>(
				ShapelessRecipe.SERIALIZER.codec().xmap(wrapper, WrappedShapelessRecipe::getInternal),
				ShapelessRecipe.SERIALIZER.streamCodec().map(wrapper, WrappedShapelessRecipe::getInternal)
		);
	}
}
