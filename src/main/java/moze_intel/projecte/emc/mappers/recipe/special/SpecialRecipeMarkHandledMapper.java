package moze_intel.projecte.emc.mappers.recipe.special;

import java.util.List;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager;
import moze_intel.projecte.api.mapper.recipe.IRecipeTypeMapper;
import moze_intel.projecte.api.mapper.recipe.RecipeTypeMapper;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import moze_intel.projecte.config.MappingConfig;
import moze_intel.projecte.config.PEConfigTranslations;
import moze_intel.projecte.emc.components.processor.DamageProcessor;
import moze_intel.projecte.emc.components.processor.DecoratedPotProcessor;
import moze_intel.projecte.emc.components.processor.DecoratedShieldProcessor;
import moze_intel.projecte.emc.components.processor.FireworkProcessor;
import moze_intel.projecte.emc.components.processor.FireworkStarProcessor;
import moze_intel.projecte.emc.components.processor.MapScaleProcessor;
import moze_intel.projecte.gameObjs.customRecipes.PhiloStoneSmeltingRecipe;
import moze_intel.projecte.gameObjs.customRecipes.RecipesCovalenceRepair;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BannerDuplicateRecipe;
import net.minecraft.world.item.crafting.BookCloningRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.DecoratedPotRecipe;
import net.minecraft.world.item.crafting.FireworkRocketRecipe;
import net.minecraft.world.item.crafting.FireworkStarFadeRecipe;
import net.minecraft.world.item.crafting.FireworkStarRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.MapExtendingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.item.crafting.ShieldDecorationRecipe;
import net.minecraft.world.item.crafting.TransmuteRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;

@RecipeTypeMapper
public class SpecialRecipeMarkHandledMapper implements IRecipeTypeMapper {

	@Override
	public final boolean handleRecipe(IMappingCollector<NormalizedSimpleStack, Long> mapper, RecipeHolder<?> recipeHolder, RegistryAccess registryAccess,
			INSSFakeGroupManager fakeGroupManager) {
		Recipe<?> recipe = recipeHolder.value();
		if (recipe instanceof CustomRecipe) {
			if (recipe instanceof ShieldDecorationRecipe) {
				return MappingConfig.isEnabled(DecoratedShieldProcessor.INSTANCE);
			} else if (recipe instanceof DecoratedPotRecipe) {
				return MappingConfig.isEnabled(DecoratedPotProcessor.INSTANCE);
			} else if (recipe instanceof RepairItemRecipe || recipe instanceof RecipesCovalenceRepair) {
				return MappingConfig.isEnabled(DamageProcessor.INSTANCE);
			} else if (recipe instanceof FireworkStarRecipe || recipe instanceof FireworkStarFadeRecipe) {
				return MappingConfig.isEnabled(FireworkStarProcessor.INSTANCE);
			} else if (recipe instanceof FireworkRocketRecipe) {
				return MappingConfig.isEnabled(FireworkProcessor.INSTANCE);
			} else if (recipe instanceof MapExtendingRecipe) {
				return MappingConfig.isEnabled(MapScaleProcessor.INSTANCE);
			}
			//TODO: Do we eventually want to try and figure out how to handle the armor dye recipe?
			//Not needed, it just recreates the smelting recipes
			return recipe instanceof PhiloStoneSmeltingRecipe
				   //Cloning recipes create something from themselves without changing overall EMC values.
					|| recipe instanceof BookCloningRecipe || recipe instanceof BannerDuplicateRecipe;
		} else if (recipeHolder.id().identifier().getNamespace().equals("minecraft")
				&& recipeHolder.id().identifier().getPath().equals("map_cloning")
				&& recipe instanceof TransmuteRecipe transmute) {
			//The vanilla map-cloning transmute copies the filled-map components and adds blank-map count to the result.
			return hasVanillaMapCloningShape(transmute);
		}
		return false;
	}

	private static boolean hasVanillaMapCloningShape(TransmuteRecipe recipe) {
		List<Ingredient> ingredients = recipe.placementInfo().ingredients();
		if (ingredients.size() != 9 || countExactIngredient(ingredients, Items.FILLED_MAP) != 1 || countExactIngredient(ingredients, Items.MAP) != 8) {
			return false;
		}
		List<RecipeDisplay> displays = recipe.display();
		if (displays.size() != 8) {
			return false;
		}
		boolean[] countsSeen = new boolean[10];
		for (RecipeDisplay display : displays) {
			if (!(display instanceof ShapelessCraftingRecipeDisplay shapeless)
					|| !(shapeless.result() instanceof SlotDisplay.ItemStackSlotDisplay itemStackDisplay)
					|| !itemStackDisplay.stack().components().isEmpty()) {
				return false;
			}
			ItemStack result = itemStackDisplay.stack().create();
			int count = result.getCount();
			if (result.getItem() != Items.FILLED_MAP || count < 2 || count > 9 || countsSeen[count]) {
				return false;
			}
			countsSeen[count] = true;
		}
		for (int count = 2; count <= 9; count++) {
			if (!countsSeen[count]) {
				return false;
			}
		}
		return true;
	}

	private static int countExactIngredient(List<Ingredient> ingredients, Item item) {
		return (int) ingredients.stream().filter(ingredient -> {
			List<Holder<Item>> items = ingredient.items().toList();
			return items.size() == 1 && items.getFirst().value() == item;
		}).count();
	}

	@Override
	public final boolean canHandle(RecipeType<?> recipeType) {
		return recipeType == RecipeType.CRAFTING;
	}

	@Override
	public String getName() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_MARK_HANDLED.title();
	}

	@Override
	public String getTranslationKey() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_MARK_HANDLED.getTranslationKey();
	}

	@Override
	public String getDescription() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_MARK_HANDLED.tooltip();
	}
}
