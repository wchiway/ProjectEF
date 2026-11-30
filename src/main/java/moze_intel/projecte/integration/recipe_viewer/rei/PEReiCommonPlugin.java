package moze_intel.projecte.integration.recipe_viewer.rei;

import me.shedaniel.rei.api.common.plugins.REICommonPlugin;
import me.shedaniel.rei.api.common.display.DisplaySerializerRegistry;
import moze_intel.projecte.PECore;

/** Registers serializers for ProjectE's dynamically generated REI displays. */
public class PEReiCommonPlugin implements REICommonPlugin {

	@Override
	public void registerDisplaySerializer(DisplaySerializerRegistry registry) {
		registry.register(PECore.rl("collector"), CollectorReiDisplay.SERIALIZER);
		registry.register(PECore.rl("world_transmutation"), WorldTransmuteReiDisplay.SERIALIZER);
	}
}
