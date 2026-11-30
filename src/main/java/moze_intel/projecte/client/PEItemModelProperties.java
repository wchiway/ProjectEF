package moze_intel.projecte.client;

import com.mojang.serialization.MapCodec;
import moze_intel.projecte.gameObjs.items.rings.SWRG.SWRGMode;
import moze_intel.projecte.gameObjs.registries.PEDataComponentTypes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Numeric selectors used by the active/mode item models. */
public enum PEItemModelProperties implements RangeSelectItemModelProperty {
	ACTIVE,
	MODE;

	private final MapCodec<PEItemModelProperties> codec = MapCodec.unit(this);

	public static void register() {
		RangeSelectItemModelProperties.ID_MAPPER.put(PECoreClient.ACTIVE_OVERRIDE, ACTIVE.codec);
		RangeSelectItemModelProperties.ID_MAPPER.put(PECoreClient.MODE_OVERRIDE, MODE.codec);
	}

	@Override
	public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
		if (this == ACTIVE) {
			return stack.getOrDefault(PEDataComponentTypes.ACTIVE.get(), false) ? 1 : 0;
		}
		var arcanaMode = stack.get(PEDataComponentTypes.ARCANA_MODE.get());
		return arcanaMode == null ? stack.getOrDefault(PEDataComponentTypes.SWRG_MODE.get(), SWRGMode.OFF).ordinal() : arcanaMode.ordinal();
	}

	@Override
	public MapCodec<? extends RangeSelectItemModelProperty> type() {
		return codec;
	}
}
