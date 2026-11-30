package moze_intel.projecte.emc;

import java.util.List;
import moze_intel.projecte.emc.mappers.recipe.RecipeMappingHelper;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/** Standalone, isolated component fixture; does not claim a world/datapack or client startup test. */
public final class RecipeMappingSmoke {

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	public static void main(String[] args) {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		// Full vanilla prototype initialization requires world tags. Bind only this fixture's item.
		Items.DIAMOND.builtInRegistryHolder().bindComponents(DataComponentMap.builder()
				.set(DataComponents.MAX_STACK_SIZE, 64)
				.set(DataComponents.ITEM_NAME, Component.literal("Diamond"))
				.build());
		ItemStack named = new ItemStack(Items.DIAMOND, 7);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Fixed recipe result"));
		ItemStackTemplate template = ItemStackTemplate.fromNonEmptyStack(named);
		SlotDisplay fixed = new SlotDisplay.ItemStackSlotDisplay(template);
		ItemStack result = RecipeMappingHelper.getFixedResult(fixed);
		require(ItemStack.matches(named, result), "fixed result lost count or components");
		result.setCount(1);
		require(RecipeMappingHelper.getFixedResult(fixed).getCount() == 7, "result mutation changed template");
		require(RecipeMappingHelper.getFixedResult(new SlotDisplay.ItemSlotDisplay(Items.DIAMOND.builtInRegistryHolder())).getCount() == 1,
				"plain item result must contain one item");
		require(RecipeMappingHelper.getFixedResult(SlotDisplay.Empty.INSTANCE).isEmpty(), "empty display gained output");
		require(RecipeMappingHelper.getFixedResult(new SlotDisplay.Composite(List.of(fixed))).isEmpty(), "composite display treated as a fixed result");
		require(RecipeMappingHelper.getFixedResult(new SlotDisplay.WithAnyPotion(fixed)).isEmpty(), "potion example treated as a fixed result");

		ShapelessRecipe recipe = new ShapelessRecipe(new Recipe.CommonInfo(true),
				new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""), template, List.of(Ingredient.of(Items.DIAMOND)));
		require(ItemStack.matches(named, RecipeMappingHelper.getFixedResult(recipe)), "fixed shapeless recipe result changed");
		require(recipe.placementInfo().ingredients().size() == 1, "recipe placement ingredients lost");
		System.out.println("PASS: fixed output count/components/copy isolation; plain/empty/composite/potion displays; shapeless result and placement ingredients");
	}
}
