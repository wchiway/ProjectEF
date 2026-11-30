package moze_intel.projecte.integration.recipe_viewer.rei;

import java.util.List;
import java.util.Optional;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import moze_intel.projecte.PECore;
import moze_intel.projecte.integration.recipe_viewer.FuelUpgradeRecipe;
import net.minecraft.network.codec.ByteBufCodecs;

/**
 * REI display for a collector fuel upgrade (input fuel + EMC -> upgraded fuel).
 * Mirrors {@link moze_intel.projecte.integration.recipe_viewer.emi.CollectorEmiRecipe} on top of the shared
 * {@link FuelUpgradeRecipe} data produced by {@link moze_intel.projecte.integration.recipe_viewer.RecipeViewerHelper}.
 */
public class CollectorReiDisplay extends BasicDisplay {

	public static final CategoryIdentifier<CollectorReiDisplay> CATEGORY = CategoryIdentifier.of(PECore.rl("collector"));
	public static final DisplaySerializer<CollectorReiDisplay> SERIALIZER = DisplaySerializer.of(
			FuelUpgradeRecipe.CODEC.fieldOf("recipe").xmap(CollectorReiDisplay::new, display -> display.recipe),
			ByteBufCodecs.fromCodecWithRegistries(FuelUpgradeRecipe.CODEC).map(CollectorReiDisplay::new, display -> display.recipe)
	);

	private final FuelUpgradeRecipe recipe;
	private final long upgradeEMC;

	public CollectorReiDisplay(FuelUpgradeRecipe recipe) {
		super(
				List.of(EntryIngredients.of(recipe.input().value())),
				List.of(EntryIngredients.of(recipe.output().value())),
				Optional.of(recipe.syntheticId())
		);
		this.recipe = recipe;
		this.upgradeEMC = recipe.upgradeEMC();
	}

	public long getUpgradeEMC() {
		return upgradeEMC;
	}

	@Override
	public CategoryIdentifier<?> getCategoryIdentifier() {
		return CATEGORY;
	}

	@Override
	public DisplaySerializer<CollectorReiDisplay> getSerializer() {
		return SERIALIZER;
	}
}
