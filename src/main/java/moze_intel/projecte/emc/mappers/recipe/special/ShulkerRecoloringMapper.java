package moze_intel.projecte.emc.mappers.recipe.special;

import java.util.List;
import java.util.Optional;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager;
import moze_intel.projecte.api.mapper.recipe.RecipeTypeMapper;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import moze_intel.projecte.config.PEConfigTranslations;
import moze_intel.projecte.emc.mappers.recipe.RecipeMappingHelper;
import moze_intel.projecte.utils.Constants;
import moze_intel.projecte.utils.EMCHelper;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.TransmuteRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import org.jetbrains.annotations.Nullable;

@RecipeTypeMapper
public class ShulkerRecoloringMapper extends SpecialRecipeMapper {

	@Override
	protected boolean isTargetRecipe(RecipeHolder<?> recipeHolder, RegistryAccess registryAccess) {
		if (!(recipeHolder.value() instanceof TransmuteRecipe recipe)) {
			return false;
		}
		List<RecipeDisplay> displays = recipe.display();
		if (displays.isEmpty() || !(displays.getFirst() instanceof ShapelessCraftingRecipeDisplay firstDisplay)
				|| !(firstDisplay.result() instanceof SlotDisplay.ItemStackSlotDisplay firstResult)) {
			return false;
		}
		Item output = firstResult.stack().typeHolder().value();
		boolean allowsOneDye = false;
		for (RecipeDisplay recipeDisplay : displays) {
			if (!(recipeDisplay instanceof ShapelessCraftingRecipeDisplay display)
					|| !(display.result() instanceof SlotDisplay.ItemStackSlotDisplay result)
					|| result.stack().typeHolder().value() != output || result.stack().count() != 1
					|| !result.stack().components().isEmpty()) {
				return false;
			}
			allowsOneDye |= display.ingredients().size() == 2;
		}
		// Transmute placement lists repeat the material up to its maximum count (eight in vanilla).
		// The two-ingredient display establishes that one dye suffices for this fixed output.
		List<Ingredient> ingredients = recipe.placementInfo().ingredients();
		Optional<HolderSet.Named<Item>> shulkerBoxes = registryAccess.lookupOrThrow(Registries.ITEM).get(ItemTags.SHULKER_BOXES);
		Item dye = getMatchingDye(output);
		if (!allowsOneDye || ingredients.size() < 2 || shulkerBoxes.isEmpty() || dye == null) {
			return false;
		}
		Ingredient boxes = Ingredient.of(shulkerBoxes.get());
		Ingredient dyeIngredient = Ingredient.of(dye);
		return ingredients.stream().filter(boxes::equals).count() == 1
				&& ingredients.stream().allMatch(ingredient -> ingredient.equals(boxes) || ingredient.equals(dyeIngredient));
	}

	@Nullable
	private static Item getMatchingDye(Item output) {
		for (DyeColor color : Constants.COLORS) {
			Item coloredBox = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(color.getName() + "_shulker_box"));
			if (output == coloredBox) {
				return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(color.getName() + "_dye"));
			}
		}
		return null;
	}

	@Override
	protected boolean handleSpecialRecipe(IMappingCollector<NormalizedSimpleStack, Long> mapper, RecipeHolder<?> recipeHolder,
			RegistryAccess registryAccess, INSSFakeGroupManager fakeGroupManager) {
		// The predicate validated every display and its material; map only this recipe's output.
		ItemStack coloredBox = RecipeMappingHelper.getFixedResult(recipeHolder.value().display().getFirst().result());
		Item dye = getMatchingDye(coloredBox.getItem());
		if (dye == null) {
			return false;
		}
		mapper.addConversion(1, NSSItem.createItem(coloredBox), EMCHelper.intMapOf(
				NSSItem.createItem(Items.SHULKER_BOX), 1,
				NSSItem.createItem(dye), 1
		));
		return true;
	}

	@Override
	public String getName() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_SHULKER_RECOLORING.title();
	}

	@Override
	public String getTranslationKey() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_SHULKER_RECOLORING.getTranslationKey();
	}

	@Override
	public String getDescription() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_SHULKER_RECOLORING.tooltip();
	}
}
