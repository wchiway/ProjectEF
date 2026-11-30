package moze_intel.projecte.client;

import moze_intel.projecte.gameObjs.items.armor.GemArmorBase;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Client movement effects formerly invoked by the client-side item inventory tick. */
public final class ArmorClientTicks {

	private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private ArmorClientTicks() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null || client.isPaused()) {
				return;
			}
			for (EquipmentSlot slot : ARMOR_SLOTS) {
				ItemStack stack = client.player.getItemBySlot(slot);
				if (stack.getItem() instanceof GemArmorBase armor) {
					armor.clientTick(stack, client.player);
				}
			}
		});
	}
}
