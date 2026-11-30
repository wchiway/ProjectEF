package moze_intel.projecte.gameObjs;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;

public interface IMatterType {

	float getChargeModifier();

	int getMatterTier();

	int getUses();

	float getSpeed();

	float getAttackDamageBonus();

	TagKey<Block> getIncorrectBlocksForDrops();

	int getEnchantmentValue();

	default ToolMaterial getToolMaterial() {
		return new ToolMaterial(getIncorrectBlocksForDrops(), getUses(), getSpeed(), getAttackDamageBonus(), getEnchantmentValue(),
				PETags.Items.REPAIRS_MATTER_TOOLS);
	}
}
