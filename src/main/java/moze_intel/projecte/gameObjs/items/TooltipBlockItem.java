package moze_intel.projecte.gameObjs.items;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** Block item that forwards custom tooltip lines supplied by its block. */
public class TooltipBlockItem extends BlockItem {

	private final Block block;

	public TooltipBlockItem(Block block, Item.Properties properties) {
		super(block, properties);
		this.block = block;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flags) {
		super.appendHoverText(stack, context, display, tooltip, flags);
		if (block instanceof IBlockItemTooltip tooltipProvider) {
			tooltipProvider.appendBlockItemTooltip(tooltip);
		}
	}
}
