package moze_intel.projecte.gameObjs.items.armor;

import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;

public abstract class PEArmor extends Item {

	protected final ArmorType type;

	protected PEArmor(ArmorMaterial material, ArmorType armorPiece, Properties props) {
		this(material, armorPiece, props, UnaryOperator.identity());
	}

	protected PEArmor(ArmorMaterial material, ArmorType armorPiece, Properties props, UnaryOperator<ItemAttributeModifiers> attributes) {
		super(props.stacksTo(1)
				.attributes(attributes.apply(material.createAttributes(armorPiece)))
				.component(DataComponents.EQUIPPABLE, Equippable.builder(armorPiece.getSlot())
						.setEquipSound(material.equipSound())
						.setAsset(material.assetId())
						.build())
				.repairable(material.repairIngredient())
				//Avoid humanoidArmor's durability(0) and enchantable(0) for these non-damageable, non-enchantable items.
				.component(DataComponents.MAX_DAMAGE, null)
				.component(DataComponents.DAMAGE, null)
				.component(DataComponents.ENCHANTABLE, null));
		this.type = armorPiece;
	}

	/**
	 * Minimum percent damage will be reduced to if the full set is worn
	 */
	public abstract float getFullSetBaseReduction();

	/**
	 * Gets the max damage that a piece of this armor in a given slot can absorb of a specific type.
	 *
	 * @apiNote A value of zero means that there is no special bonus blocking powers for that damage type, and the piece's base reduction will be get used instead by the
	 * damage calculation event.
	 */
	public abstract float getMaxDamageAbsorb(ArmorType type, DamageSource source);

	public ReductionInfo getReductionInfo(DamageSource source) {
		float maxDamageAbsorb = getMaxDamageAbsorb(type, source);
		float fullSetReduction = getFullSetBaseReduction();
		if (maxDamageAbsorb > 0 && fullSetReduction > 0) {
			float pieceEffectiveness = getPieceEffectiveness(type);
			return new ReductionInfo(fullSetReduction * pieceEffectiveness, maxDamageAbsorb * pieceEffectiveness);
		}
		return ReductionInfo.ZERO;
	}

	/**
	 * Gets the overall effectiveness of a given slots piece.
	 */
	public float getPieceEffectiveness(ArmorType type) {
		if (type == ArmorType.BOOTS || type == ArmorType.HELMET) {
			return 0.2F;
		} else if (type == ArmorType.CHESTPLATE || type == ArmorType.LEGGINGS) {
			return 0.3F;
		}
		return 0;
	}

	protected boolean isEquipped(ItemStack stack, Player player) {
		return player.getItemBySlot(type.getSlot()) == stack;
	}

	public record ReductionInfo(float percentReduced, float maxDamagedAbsorbed) {

		public static final ReductionInfo ZERO = new ReductionInfo(0, 0);

		public ReductionInfo add(ReductionInfo other) {
			if (this == ZERO) {
				return other;
			} else if (other == ZERO) {
				return this;
			}
			return new ReductionInfo(percentReduced + other.percentReduced, maxDamagedAbsorbed + other.maxDamagedAbsorbed);
		}
	}
}
