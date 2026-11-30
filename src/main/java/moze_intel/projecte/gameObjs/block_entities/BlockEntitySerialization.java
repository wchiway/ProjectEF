package moze_intel.projecte.gameObjs.block_entities;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import moze_intel.projecte.api.item_handlers.ItemStackHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Helpers for preserving the legacy item-handler NBT layout through 26.1 value views. */
final class BlockEntitySerialization {

	private static final Codec<SlotStack> SLOT_STACK_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ItemStack.MAP_CODEC.forGetter(SlotStack::stack),
			Codec.INT.fieldOf("Slot").forGetter(SlotStack::slot)
	).apply(instance, (stack, slot) -> new SlotStack(slot, stack)));

	private BlockEntitySerialization() {
	}

	static void loadNested(ValueInput input, String key, ItemStackHandler handler) {
		loadInline(input.childOrEmpty(key), handler);
	}

	static void saveNested(ValueOutput output, String key, ItemStackHandler handler) {
		saveInline(output.child(key), handler);
	}

	static void loadInline(ValueInput input, ItemStackHandler handler) {
		CompoundTag legacyTag = new CompoundTag();
		legacyTag.putInt("Size", input.getIntOr("Size", handler.getSlots()));
		ListTag items = new ListTag();
		for (CompoundTag itemTag : input.listOrEmpty("Items", CompoundTag.CODEC)) {
			items.add(itemTag);
		}
		legacyTag.put("Items", items);
		handler.deserializeNBT(input.lookup(), legacyTag);
	}

	static void saveInline(ValueOutput output, ItemStackHandler handler) {
		output.putInt("Size", handler.getSlots());
		ValueOutput.TypedOutputList<SlotStack> items = output.list("Items", SLOT_STACK_CODEC);
		for (int slot = 0; slot < handler.getSlots(); slot++) {
			ItemStack stack = handler.getStackInSlot(slot);
			if (!stack.isEmpty()) {
				items.add(new SlotStack(slot, stack));
			}
		}
	}

	private record SlotStack(int slot, ItemStack stack) {
	}
}
