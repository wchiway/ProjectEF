package moze_intel.projecte.emc.mappers.recipe.special;

import java.util.List;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager;
import moze_intel.projecte.api.mapper.recipe.RecipeTypeMapper;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import moze_intel.projecte.config.PEConfigTranslations;
import moze_intel.projecte.utils.EMCHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.ImbueRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;

@RecipeTypeMapper
public class TippedArrowMapper extends SpecialRecipeMapper {

	private static final Identifier TIPPED_ARROW = BuiltInRegistries.ITEM.getKey(Items.TIPPED_ARROW);
	private static final Identifier LINGERING_POTION = BuiltInRegistries.ITEM.getKey(Items.LINGERING_POTION);

	@Override
	protected boolean isTargetRecipe(RecipeHolder<?> recipeHolder, RegistryAccess registryAccess) {
		if (!(recipeHolder.value() instanceof ImbueRecipe recipe)) {
			return false;
		}
		List<RecipeDisplay> displays = recipe.display();
		if (displays.size() != 1 || !(displays.getFirst() instanceof ShapedCraftingRecipeDisplay display)
				|| display.width() != 3 || display.height() != 3 || display.ingredients().size() != 9
				|| !(display.result() instanceof SlotDisplay.WithAnyPotion withAnyPotion)
				|| !(withAnyPotion.display() instanceof SlotDisplay.ItemStackSlotDisplay resultDisplay)) {
			return false;
		}
		ItemStack result = resultDisplay.stack().create();
		if (result.getItem() != Items.TIPPED_ARROW || result.getCount() != 8 || !resultDisplay.stack().components().isEmpty()) {
			return false;
		}
		List<Ingredient> ingredients = recipe.placementInfo().ingredients();
		return ingredients.size() == 9
				&& countExactIngredient(ingredients, Items.ARROW) == 8
				&& countExactIngredient(ingredients, Items.LINGERING_POTION) == 1;
	}

	private static int countExactIngredient(List<Ingredient> ingredients, Item item) {
		return (int) ingredients.stream().filter(ingredient -> {
			List<Holder<Item>> items = ingredient.items().toList();
			return items.size() == 1 && items.getFirst().value() == item;
		}).count();
	}

	@Override
	protected boolean handleSpecialRecipe(IMappingCollector<NormalizedSimpleStack, Long> mapper, RecipeHolder<?> recipeHolder,
			RegistryAccess registryAccess, INSSFakeGroupManager fakeGroupManager) {
		NSSItem nssArrow = NSSItem.createItem(Items.ARROW);
		List<Holder.Reference<Potion>> potions = registryAccess.lookupOrThrow(Registries.POTION).listElements().toList();
		for (Holder<Potion> potionType : potions) {
			PotionContents potionContents = new PotionContents(potionType);
			mapper.addConversion(8, createItem(TIPPED_ARROW, potionContents), EMCHelper.intMapOf(
					nssArrow, 8,
					createItem(LINGERING_POTION, potionContents), 1
			));
		}
		PECore.debugLog("{} Statistics:", getName());
		PECore.debugLog("Found {} Tipped Arrow Recipes", potions.size());
		return true;
	}

	private NSSItem createItem(Identifier item, PotionContents contents) {
		return NSSItem.createItem(item, DataComponentPatch.builder().set(DataComponents.POTION_CONTENTS, contents).build());
	}

	@Override
	public String getName() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_TIPPED_ARROW.title();
	}

	@Override
	public String getTranslationKey() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_TIPPED_ARROW.getTranslationKey();
	}

	@Override
	public String getDescription() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_TIPPED_ARROW.tooltip();
	}
}
