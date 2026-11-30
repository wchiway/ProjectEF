package moze_intel.projecte.gameObjs.registries;

import java.util.EnumMap;
import java.util.Map;
import moze_intel.projecte.PECore;
import moze_intel.projecte.gameObjs.registration.PEDeferredHolder;
import moze_intel.projecte.gameObjs.registration.PEDeferredRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

public class PEArmorMaterials {

	private PEArmorMaterials() {
	}

	// Armor materials are ordinary values in 26.1, not entries in a vanilla registry.
	public static final PEDeferredRegister<ArmorMaterial> ARMOR_MATERIALS = PEDeferredRegister.createValues("armor_material", PECore.MODID);
	private static final TagKey<Item> NO_REPAIR = TagKey.create(Registries.ITEM, PECore.rl("unrepairable_armor"));
	private static final Map<ArmorType, Integer> DIAMOND_RESISTANCES = Util.make(new EnumMap<>(ArmorType.class), map -> {
		map.put(ArmorType.BOOTS, 3);
		map.put(ArmorType.LEGGINGS, 6);
		map.put(ArmorType.CHESTPLATE, 8);
		map.put(ArmorType.HELMET, 3);
		map.put(ArmorType.BODY, 11);
	});

	public static final PEDeferredHolder<ArmorMaterial, ArmorMaterial> DARK_MATTER = ARMOR_MATERIALS.register("dark_matter", id -> material(id, 0.1F));
	public static final PEDeferredHolder<ArmorMaterial, ArmorMaterial> RED_MATTER = ARMOR_MATERIALS.register("red_matter", id -> material(id, 0.2F));
	public static final PEDeferredHolder<ArmorMaterial, ArmorMaterial> GEM_ARMOR = ARMOR_MATERIALS.register("gem_armor", id -> material(id, 0.25F));

	private static ArmorMaterial material(Identifier id, float knockbackResistance) {
		return new ArmorMaterial(0, DIAMOND_RESISTANCES, 0, SoundEvents.ARMOR_EQUIP_NETHERITE, 2, knockbackResistance, NO_REPAIR,
				ResourceKey.create(EquipmentAssets.ROOT_ID, id));
	}
}
