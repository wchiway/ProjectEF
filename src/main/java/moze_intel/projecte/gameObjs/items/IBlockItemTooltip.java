package moze_intel.projecte.gameObjs.items;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;

/** Supplies item tooltip lines for the BlockItem representing a block. */
public interface IBlockItemTooltip {

	void appendBlockItemTooltip(Consumer<Component> tooltip);
}
