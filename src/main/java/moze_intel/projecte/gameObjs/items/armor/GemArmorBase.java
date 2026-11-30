package moze_intel.projecte.gameObjs.items.armor;

import java.util.function.UnaryOperator;
import moze_intel.projecte.gameObjs.registries.PEArmorMaterials;
import moze_intel.projecte.gameObjs.registries.PEItems;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;

public abstract class GemArmorBase extends PEArmor {

	public GemArmorBase(ArmorType armorType, Properties props) {
		super(PEArmorMaterials.GEM_ARMOR.get(), armorType, props);
	}

	protected GemArmorBase(ArmorType armorType, Properties props, UnaryOperator<ItemAttributeModifiers> attributes) {
		super(PEArmorMaterials.GEM_ARMOR.get(), armorType, props, attributes);
	}

	/**
	 * Called by the client player tick hook for equipped armor, as Item.inventoryTick is server-only.
	 */
	public void clientTick(ItemStack stack, Player player) {
	}

	@Override
	public float getFullSetBaseReduction() {
		return 0.9F;
	}

	@Override
	public float getMaxDamageAbsorb(ArmorType type, DamageSource source) {
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			return 750;
		}
		if (type == ArmorType.BOOTS && source.is(DamageTypeTags.IS_FALL)) {
			return 15 / getPieceEffectiveness(type);
		} else if (type == ArmorType.HELMET && source.is(DamageTypeTags.IS_DROWNING)) {
			return 15 / getPieceEffectiveness(type);
		}
		if (source.is(DamageTypeTags.BYPASSES_ARMOR)) {
			return 0;
		}
		//If the source is not unblockable, allow our piece to block a certain amount of damage
		if (type == ArmorType.HELMET || type == ArmorType.BOOTS) {
			return 400;
		}
		return 500;
	}

	public static boolean hasAnyPiece(Player player) {
		return player.getItemBySlot(EquipmentSlot.HEAD).is(PEItems.GEM_HELMET.get()) ||
			   player.getItemBySlot(EquipmentSlot.CHEST).is(PEItems.GEM_CHESTPLATE.get()) ||
			   player.getItemBySlot(EquipmentSlot.LEGS).is(PEItems.GEM_LEGGINGS.get()) ||
			   player.getItemBySlot(EquipmentSlot.FEET).is(PEItems.GEM_BOOTS.get());
	}

	public static boolean hasFullSet(Player player) {
		return player.getItemBySlot(EquipmentSlot.HEAD).is(PEItems.GEM_HELMET.get()) &&
			   player.getItemBySlot(EquipmentSlot.CHEST).is(PEItems.GEM_CHESTPLATE.get()) &&
			   player.getItemBySlot(EquipmentSlot.LEGS).is(PEItems.GEM_LEGGINGS.get()) &&
			   player.getItemBySlot(EquipmentSlot.FEET).is(PEItems.GEM_BOOTS.get());
	}
}
