package moze_intel.projecte.gameObjs.registries;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import moze_intel.projecte.PECore;
import moze_intel.projecte.gameObjs.customRecipes.PERecipeSerializer;
import moze_intel.projecte.gameObjs.customRecipes.PhiloStoneSmeltingRecipe;
import moze_intel.projecte.gameObjs.customRecipes.RecipeShapelessKleinStar;
import moze_intel.projecte.gameObjs.customRecipes.RecipesCovalenceRepair;
import moze_intel.projecte.gameObjs.registration.PEDeferredHolder;
import moze_intel.projecte.gameObjs.registration.PEDeferredRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class PERecipeSerializers {

	public static final PEDeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = new PEDeferredRegister<>(Registries.RECIPE_SERIALIZER, PECore.MODID);

	public static final PEDeferredHolder<RecipeSerializer<?>, RecipeSerializer<RecipesCovalenceRepair>> COVALENCE_REPAIR =
			RECIPE_SERIALIZERS.register("covalence_repair", () -> custom(() -> new RecipesCovalenceRepair(CraftingBookCategory.MISC)));
	public static final PEDeferredHolder<RecipeSerializer<?>, RecipeSerializer<RecipeShapelessKleinStar>> KLEIN =
			RECIPE_SERIALIZERS.register("crafting_shapeless_kleinstar", () -> PERecipeSerializer.<RecipeShapelessKleinStar>wrapped(RecipeShapelessKleinStar::new));
	public static final PEDeferredHolder<RecipeSerializer<?>, RecipeSerializer<PhiloStoneSmeltingRecipe>> PHILO_STONE_SMELTING =
			RECIPE_SERIALIZERS.register("philo_stone_smelting", () -> custom(() -> new PhiloStoneSmeltingRecipe(CraftingBookCategory.MISC)));

	private static <RECIPE extends CustomRecipe> RecipeSerializer<RECIPE> custom(Supplier<RECIPE> factory) {
		RECIPE recipe = factory.get();
		return new RecipeSerializer<>(MapCodec.unit(recipe), StreamCodec.unit(recipe));
	}
}
