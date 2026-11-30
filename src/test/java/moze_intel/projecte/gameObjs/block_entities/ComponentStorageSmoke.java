package moze_intel.projecte.gameObjs.block_entities;

import com.mojang.serialization.Lifecycle;
import io.netty.buffer.Unpooled;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import moze_intel.projecte.api.item_handlers.ItemStackHandler;
import moze_intel.projecte.components.GemData;
import net.minecraft.SharedConstants;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueOutput;

/** Uses a test-owned item registry; the built-in item holders are never modified. */
public final class ComponentStorageSmoke {

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        boolean originallyBound = Items.DIAMOND.builtInRegistryHolder().areComponentsBound();
        var items = new MappedRegistry<Item>(Registries.ITEM, Lifecycle.stable());
        var diamond = items.register(Items.DIAMOND.builtInRegistryHolder().key(), Items.DIAMOND, RegistrationInfo.BUILT_IN);
        require(diamond != Items.DIAMOND.builtInRegistryHolder(), "fixture must own its holder");
        diamond.bindComponents(DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, 64).build());
        items.freeze();
        var registryMap = new HashMap<ResourceKey<? extends Registry<?>>, Registry<?>>();
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY).registries()
                .forEach(entry -> registryMap.put(entry.key(), entry.value()));
        registryMap.put(Registries.ITEM, items);
        RegistryAccess registries = new RegistryAccess.ImmutableRegistryAccess(registryMap);
        ItemStack named = new ItemStack(diamond, 7);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Stored component"));

        ItemStackHandler original = new ItemStackHandler(4);
        original.setStackInSlot(2, named);
        var legacy = original.serializeNBT(registries);
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        BlockEntitySerialization.saveInline(output, original);
        require(output.buildResult().equals(legacy), "new save must match legacy inventory NBT including count and components");
        // Item.CODEC resolves NBT against the built-in registry, ignoring the test registry.
        // NBT decoding requires world-loaded component prototypes; verify legacy encoding here.
        GemData data = new GemData(true, Set.of(named.copyWithCount(1)), List.of(named));
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        var tag = (CompoundTag) GemData.CODEC.encodeStart(ops, data).getOrThrow();
        require(tag.getBooleanOr("isWhitelist", false), "whitelist mode changed");
        CompoundTag whitelistTag = tag.getListOrEmpty("whitelist").getCompoundOrEmpty(0);
        CompoundTag expectedWhitelist = (CompoundTag) ItemStack.CODEC.encodeStart(ops, named.copyWithCount(1)).getOrThrow();
        require(whitelistTag.getStringOr("id", "").equals(expectedWhitelist.getStringOr("id", ""))
                && whitelistTag.getIntOr("count", 1) == 1
                && whitelistTag.getCompoundOrEmpty("components").equals(expectedWhitelist.getCompoundOrEmpty("components")),
                "whitelist identity/count/components changed: " + whitelistTag);
        require(tag.getListOrEmpty("consumed").getCompoundOrEmpty(0).equals(
                ItemStack.CODEC.encodeStart(ops, named).getOrThrow()), "consumed count/components encoding changed");
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            GemData.STREAM_CODEC.encode(buffer, data);
            GemData network = GemData.STREAM_CODEC.decode(buffer);
            require(ItemStack.matches(named, network.consumed().getFirst()), "network consumed count/components changed");
            require(network.whitelistMatches(named), "network whitelist no longer ignores item count");
            require(buffer.readableBytes() == 0, "gem packet decoder left unread bytes");
        } finally {
            buffer.release();
        }
        require(Items.DIAMOND.builtInRegistryHolder().areComponentsBound() == originallyBound, "fixture modified a built-in holder");
        System.out.println("PASS: legacy inventory and GemData NBT encoding with count/components, GemData network round trip, built-in holders unchanged");
    }
}
