package moze_intel.projecte.emc.mappers.recipe.special;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager;
import moze_intel.projecte.api.mapper.recipe.RecipeTypeMapper;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import moze_intel.projecte.config.PEConfigTranslations;
import moze_intel.projecte.emc.mappers.recipe.RecipeMappingHelper;
import moze_intel.projecte.utils.EMCHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.SuspiciousEffectHolder;

@RecipeTypeMapper
public class SuspiciousStewMapper extends SpecialRecipeMapper {

	@Override
	protected boolean isTargetRecipe(RecipeHolder<?> recipeHolder, RegistryAccess registryAccess) {
		if (!(recipeHolder.value() instanceof ShapelessRecipe recipe)) {
			return false;
		}
		ItemStack result = RecipeMappingHelper.getFixedResult(recipe);
		if (result.getItem() != Items.SUSPICIOUS_STEW || result.getCount() != 1) {
			return false;
		}
		Holder<Item> flower = getFlower(recipe);
		if (flower == null) {
			return false;
		}
		SuspiciousEffectHolder effectHolder = SuspiciousEffectHolder.tryGet(flower.value());
		SuspiciousStewEffects expectedEffects = effectHolder == null ? null : effectHolder.getSuspiciousEffects();
		return Objects.equals(result.get(DataComponents.SUSPICIOUS_STEW_EFFECTS), expectedEffects);
	}

	private static Holder<Item> getFlower(ShapelessRecipe recipe) {
		List<Ingredient> remainingIngredients = new ArrayList<>(recipe.placementInfo().ingredients());
		if (remainingIngredients.size() != 4 || !removeExactItem(remainingIngredients, Items.BOWL)
				|| !removeExactItem(remainingIngredients, Items.BROWN_MUSHROOM) || !removeExactItem(remainingIngredients, Items.RED_MUSHROOM)
				|| remainingIngredients.size() != 1) {
			return null;
		}
		List<Holder<Item>> flowerItems = remainingIngredients.getFirst().items().toList();
		if (flowerItems.size() != 1 || !flowerItems.getFirst().is(ItemTags.SMALL_FLOWERS)) {
			return null;
		}
		return flowerItems.getFirst();
	}

	private static boolean removeExactItem(List<Ingredient> ingredients, Item item) {
		for (Iterator<Ingredient> iterator = ingredients.iterator(); iterator.hasNext(); ) {
			List<Holder<Item>> items = iterator.next().items().toList();
			if (items.size() == 1 && items.getFirst().value() == item) {
				iterator.remove();
				return true;
			}
		}
		return false;
	}

	@Override
	protected boolean handleSpecialRecipe(IMappingCollector<NormalizedSimpleStack, Long> mapper, RecipeHolder<?> recipeHolder,
			RegistryAccess registryAccess, INSSFakeGroupManager fakeGroupManager) {
		if (!(recipeHolder.value() instanceof ShapelessRecipe recipe)) {
			return false;
		}
		ItemStack result = RecipeMappingHelper.getFixedResult(recipe);
		Holder<Item> flower = getFlower(recipe);
		if (result.getItem() != Items.SUSPICIOUS_STEW || result.getCount() != 1 || flower == null) {
			return false;
		}
		SuspiciousEffectHolder effectHolder = SuspiciousEffectHolder.tryGet(flower.value());
		SuspiciousStewEffects effects = effectHolder == null ? null : effectHolder.getSuspiciousEffects();
		if (!Objects.equals(result.get(DataComponents.SUSPICIOUS_STEW_EFFECTS), effects)) {
			return false;
		}
		mapper.addConversion(1, NSSItem.createItem(result), EMCHelper.intMapOf(
				NSSItem.createItem(Items.BOWL), 1,
				NSSItem.createItem(Items.RED_MUSHROOM), 1,
				NSSItem.createItem(Items.BROWN_MUSHROOM), 1,
				NSSItem.createItem(flower), 1
		));
		PECore.debugLog("{} Statistics:", getName());
		PECore.debugLog("Mapped suspicious stew recipe {}", recipeHolder.id());
		return true;
	}

	@Override
	public String getName() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_SUSPICIOUS_STEW.title();
	}

	@Override
	public String getTranslationKey() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_SUSPICIOUS_STEW.getTranslationKey();
	}

	@Override
	public String getDescription() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_SUSPICIOUS_STEW.tooltip();
	}
}
