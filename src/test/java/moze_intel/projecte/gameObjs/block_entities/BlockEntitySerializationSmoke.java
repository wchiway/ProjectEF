package moze_intel.projecte.gameObjs.block_entities;

import moze_intel.projecte.api.item_handlers.ItemStackHandler;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** Storage-layout and lifecycle checks that never rebind built-in item components. */
public final class BlockEntitySerializationSmoke {

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        HolderLookup.Provider registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        LoadedHandler handler = new LoadedHandler(4);

        CompoundTag legacy = new CompoundTag();
        legacy.putInt("Size", 6);
        legacy.put("Items", new ListTag());
        BlockEntitySerialization.loadInline(TagValueInput.create(ProblemReporter.DISCARDING, registries, legacy), handler);
        require(handler.getSlots() == 6, "legacy size was not restored");
        require(handler.loads == 1, "load must notify the handler once");

        TagValueOutput inline = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        BlockEntitySerialization.saveInline(inline, handler);
        require(inline.buildResult().equals(legacy), "inline inventory layout changed");

        TagValueOutput nested = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        BlockEntitySerialization.saveNested(nested, "input", handler);
        CompoundTag nestedTag = nested.buildResult();
        require(nestedTag.getCompoundOrEmpty("input").equals(legacy), "nested inventory layout changed");
        LoadedHandler restored = new LoadedHandler(1);
        BlockEntitySerialization.loadNested(TagValueInput.create(ProblemReporter.DISCARDING, registries, nestedTag), "input", restored);
        require(restored.getSlots() == 6 && restored.loads == 1, "nested load lost size or lifecycle callback");

        BlockEntitySerialization.loadNested(TagValueInput.create(ProblemReporter.DISCARDING, registries, new CompoundTag()), "missing", restored);
        require(restored.getSlots() == 6 && restored.loads == 2, "missing child must preserve capacity and notify load");

        ListTag invalidEntries = new ListTag();
        for (int slot : new int[]{-1, 6, 2}) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", "missing:unknown_item");
            entry.putInt("count", 7);
            entry.putInt("Slot", slot);
            invalidEntries.add(entry);
        }
        CompoundTag missingSlot = new CompoundTag();
        missingSlot.putString("id", "missing:unknown_item");
        invalidEntries.add(missingSlot);
        legacy.put("Items", invalidEntries);
        BlockEntitySerialization.loadInline(TagValueInput.create(ProblemReporter.DISCARDING, registries, legacy), restored);
        require(restored.loads == 3, "invalid entries must not suppress the load callback");
        for (int slot = 0; slot < restored.getSlots(); slot++) {
            require(restored.getStackInSlot(slot).isEmpty(), "invalid entry populated a slot");
        }
        System.out.println("PASS: legacy inline/nested layout, size, missing child, invalid entries, onLoad callback");
    }

    private static final class LoadedHandler extends ItemStackHandler {
        private int loads;

        private LoadedHandler(int size) {
            super(size);
        }

        @Override
        protected void onLoad() {
            loads++;
        }
    }
}
