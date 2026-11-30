package moze_intel.projecte.emc.components.processor;

import java.util.HashMap;
import java.util.Map;
import java.util.function.ToLongFunction;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.components.DataComponentProcessor;
import moze_intel.projecte.config.PEConfigTranslations;
import moze_intel.projecte.emc.EMCMappingHandler;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Range;

@DataComponentProcessor
public class ArmorTrimProcessor extends PersistentComponentProcessor<ArmorTrim> {

	private static Map<Identifier, Long> templateCosts = Map.of();
	private Map<Identifier, Long> materialCosts = Map.of();

	@Override
	public String getName() {
		return PEConfigTranslations.DCP_ARMOR_TRIM.title();
	}

	@Override
	public String getTranslationKey() {
		return PEConfigTranslations.DCP_ARMOR_TRIM.getTranslationKey();
	}

	@Override
	public String getDescription() {
		return PEConfigTranslations.DCP_ARMOR_TRIM.tooltip();
	}

	@Override
	@Range(from = 0, to = Long.MAX_VALUE)
	public long recalculateEMC(@NotNull ItemInfo info, @Range(from = 1, to = Long.MAX_VALUE) long currentEMC, @NotNull ArmorTrim trim) throws ArithmeticException {
		long materialEmc = trim.material().unwrapKey().map(key -> materialCosts.getOrDefault(key.identifier(), 0L)).orElse(0L);
		long templateEmc = trim.pattern().unwrapKey().map(key -> templateCosts.getOrDefault(key.identifier(), 0L)).orElse(0L);
		if (materialEmc <= 0 || templateEmc <= 0) {
			// An unknown ingredient cannot give the decorated item a transmutable value.
			return 0;
		}
		return Math.addExact(Math.addExact(currentEMC, materialEmc), templateEmc);
	}

	@Override
	public void updateCachedValues(@Nullable ToLongFunction<ItemInfo> emcLookup) {
		if (emcLookup == null) {
			materialCosts = Map.of();
			return;
		}
		Map<Identifier, Long> costs = new HashMap<>();
		for (Holder.Reference<Item> item : BuiltInRegistries.ITEM.listElements().toList()) {
			Holder<TrimMaterial> material = item.components().get(DataComponents.PROVIDES_TRIM_MATERIAL);
			if (material != null) {
				material.unwrapKey().ifPresent(key -> costs.merge(key.identifier(), emcLookup.applyAsLong(ItemInfo.fromItem(item)), Math::min));
			}
		}
		materialCosts = Map.copyOf(costs);
	}

	/** Recipes now own the template-to-pattern relationship; clients receive these costs with the EMC table. */
	public static void refreshTemplateCosts(RecipeManager recipes) {
		Map<Identifier, Long> costs = new HashMap<>();
		for (var holder : recipes.getRecipes()) {
			if (holder.value() instanceof SmithingTrimRecipe recipe) {
				long cost = recipe.templateIngredient().map(ingredient -> ingredient.items()
						.mapToLong(item -> EMCMappingHandler.getStoredEmcValue(ItemInfo.fromItem(item))).min().orElse(0)).orElse(0L);
				for (var display : recipe.display()) {
					if (display instanceof SmithingRecipeDisplay smithing && smithing.result() instanceof SlotDisplay.SmithingTrimDemoSlotDisplay trim) {
						trim.pattern().unwrapKey().ifPresent(key -> costs.merge(key.identifier(), cost, Math::min));
					}
				}
			}
		}
		setTemplateCosts(costs);
	}

	public static Map<Identifier, Long> getTemplateCosts() {
		return templateCosts;
	}

	public static void setTemplateCosts(Map<Identifier, Long> costs) {
		templateCosts = Map.copyOf(costs);
	}

	@Override
	protected boolean validItem(@NotNull ItemInfo info) {
		return info.getItem().is(ItemTags.TRIMMABLE_ARMOR);
	}

	@Override
	protected boolean shouldPersist(@NotNull ItemInfo info, @NotNull ArmorTrim component) {
		return true;
	}

	@Override
	protected DataComponentType<ArmorTrim> getComponentType(@NotNull ItemInfo info) {
		return DataComponents.TRIM;
	}
}
