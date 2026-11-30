package moze_intel.projecte.client;

import moze_intel.projecte.gameObjs.items.ItemPE;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Dispatches client inventory effects that the server-only item tick no longer invokes. */
public final class InventoryClientTicks {

	private InventoryClientTicks() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null || client.isPaused()) {
				return;
			}
			for (ItemStack stack : client.player.getInventory().getNonEquipmentItems()) {
				tick(stack, client.player);
			}
			tick(client.player.getOffhandItem(), client.player);
		});
	}

	private static void tick(ItemStack stack, Player player) {
		if (!stack.isEmpty() && stack.getItem() instanceof ItemPE item) {
			item.clientTick(stack, player);
		}
	}
}
