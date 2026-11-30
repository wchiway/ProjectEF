package moze_intel.projecte.emc;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SequencedSet;
import java.util.Set;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.item_handlers.ItemStackHandler;
import moze_intel.projecte.api.world_transmutation.IWorldTransmutation;
import moze_intel.projecte.api.world_transmutation.SimpleWorldTransmutation;
import moze_intel.projecte.api.world_transmutation.WorldTransmutation;
import moze_intel.projecte.components.GemData;
import moze_intel.projecte.gameObjs.PETags;
import moze_intel.projecte.gameObjs.customRecipes.RecipesCovalenceRepair;
import moze_intel.projecte.network.packets.to_client.SyncWorldTransmutations;
import moze_intel.projecte.utils.ItemHelper;
import moze_intel.projecte.world_transmutation.WorldTransmutationManager;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;

/** Executes production logic without a game, world, config directory, or built-in holder mutations. */
public final class FeatureRegressionSmoke {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var originals = List.of(Items.DIAMOND, Items.IRON_PICKAXE, Items.GLOWSTONE_DUST);
        var bindingStates = originals.stream().map(item -> item.builtInRegistryHolder().areComponentsBound()).toList();
        var items = new MappedRegistry<Item>(Registries.ITEM, Lifecycle.stable());
        Holder.Reference<Item> diamond = own(items, Items.DIAMOND, false);
        Holder.Reference<Item> tool = own(items, Items.IRON_PICKAXE, true);
        Holder.Reference<Item> dust = own(items, Items.GLOWSTONE_DUST, false);
        items.bindTags(Map.of(PETags.Items.COVALENCE_DUST, List.of(dust)));
        items.freeze();
        var ops = new RegistryAccess.ImmutableRegistryAccess(Map.of(Registries.ITEM, items)).createSerializationContext(JsonOps.INSTANCE);
        var direct = Ingredient.CODEC.parse(ops, JsonParser.parseString("\"minecraft:glowstone_dust\"")).getOrThrow();
        // Vanilla ingredient IDs resolve built-in holders; only inspect them, never bind components.
        require(direct.acceptsItem(Items.GLOWSTONE_DUST.builtInRegistryHolder())
                && !direct.acceptsItem(Items.DIAMOND.builtInRegistryHolder()), "26.1 item ingredient changed");
        var alternatives = Ingredient.CODEC.parse(ops,
                JsonParser.parseString("[\"minecraft:diamond\",\"minecraft:glowstone_dust\"]")).getOrThrow();
        require(alternatives.acceptsItem(Items.DIAMOND.builtInRegistryHolder())
                && alternatives.acceptsItem(Items.GLOWSTONE_DUST.builtInRegistryHolder())
                && !alternatives.acceptsItem(Items.IRON_PICKAXE.builtInRegistryHolder()),
                "26.1 ingredient alternatives changed");
        require(Ingredient.CODEC.parse(ops, JsonParser.parseString("{\"item\":\"minecraft:diamond\"}")).error().isPresent(),
                "legacy ingredient check no longer demonstrates why resources require migration");
        testRemainderRegistration();
        testComponentPatch();
        testRepair(tool, dust, diamond);
        testStorage(diamond);
        testWorldTransmutations();
        EMCMappingHandler.clearEmcMap();
        for (int i = 0; i < originals.size(); i++) {
            require(originals.get(i).builtInRegistryHolder().areComponentsBound() == bindingStates.get(i),
                    "fixture modified built-in item holder");
        }
        System.out.println("PASS: remainder registration boundary, ingredient codec, covalence repair, inventory simulation/compaction, GemData copy-on-write, world rules/reset/JSON/network; built-in holders unchanged");
    }

    private static Holder.Reference<Item> own(MappedRegistry<Item> items, Item item, boolean tool) {
        var holder = items.register(item.builtInRegistryHolder().key(), item, RegistrationInfo.BUILT_IN);
        require(holder != item.builtInRegistryHolder(), "fixture must own item holder");
        var components = DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, tool ? 1 : 64);
        if (tool) components.set(DataComponents.MAX_DAMAGE, 100).set(DataComponents.DAMAGE, 0);
        holder.bindComponents(components.build());
        return holder;
    }

    private static void testRemainderRegistration() {
        // Reproduce the registration boundary using only this registry's intrusive holder.
        var items = new MappedRegistry<Item>(Registries.ITEM, Lifecycle.stable(), true);
        var holder = items.createIntrusiveHolder(Items.DIAMOND);
        require(holder != Items.DIAMOND.builtInRegistryHolder(), "remainder fixture must own its holder");
        try {
            new ItemStackTemplate(holder, 1, DataComponentPatch.EMPTY);
            throw new AssertionError("self remainder unexpectedly accepted an unregistered holder");
        } catch (IllegalStateException expected) {
            require(!holder.isBound(), "remainder fixture failed after a key was already bound");
        }
        var registered = items.register(Items.DIAMOND.builtInRegistryHolder().key(), Items.DIAMOND, RegistrationInfo.BUILT_IN);
        items.freeze();
        require(registered == holder, "registration must bind the same intrusive holder");
        var remainder = new ItemStackTemplate(holder, 1, DataComponentPatch.EMPTY);
        require(remainder.item() == holder && remainder.count() == 1 && remainder.components().isEmpty(),
                "registered self remainder must contain one item with default components");
    }

    private static void testComponentPatch() {
        // Validate the vanilla payload used by full-star recipes without Fabric's ingredient mixins.
        var json = JsonParser.parseString("""
                {"minecraft:attribute_modifiers":[],"minecraft:enchantments":{},
                 "minecraft:lore":[],"minecraft:max_stack_size":1,
                 "minecraft:rarity":"epic","minecraft:repair_cost":0}
                """);
        var codec = DataComponentPatch.CODEC;
        var decoded = codec.parse(JsonOps.INSTANCE, json).getOrThrow();
        var encoded = codec.encodeStart(JsonOps.INSTANCE, decoded).getOrThrow();
        require(!decoded.isEmpty() && codec.parse(JsonOps.INSTANCE, encoded).getOrThrow().equals(decoded),
                "26.1 recipe component payload changed");
    }

    private static void testRepair(Holder<Item> toolHolder, Holder<Item> dustHolder, Holder<Item> unrelated) {
        var values = new Object2LongOpenHashMap<ItemInfo>();
        values.put(ItemInfo.fromItem(toolHolder), 1_000L);
        values.put(ItemInfo.fromItem(dustHolder), 64L);
        EMCMappingHandler.updateEmcValues(values);
        var recipe = new RecipesCovalenceRepair(CraftingBookCategory.MISC);
        var tool = new ItemStack(toolHolder, 1);
        tool.setDamageValue(50);
        tool.set(DataComponents.CUSTOM_NAME, Component.literal("Keep this name"));
        // A crafting slot consumes one dust, regardless of the stack count in that slot.
        var dust = new ItemStack(dustHolder, 32);
        var input = CraftingInput.of(2, 1, List.of(tool, dust));
        require(recipe.matches(input, null), "valid repair rejected");
        var result = recipe.assemble(input);
        require(result.getDamageValue() == 44, "repair must floor 64 / (1000 / 100) to six durability");
        require(tool.getDamageValue() == 50 && dust.getCount() == 32, "repair mutated input");
        require(result.get(DataComponents.CUSTOM_NAME).equals(tool.get(DataComponents.CUSTOM_NAME)), "repair lost custom components");
        tool.setDamageValue(3);
        require(recipe.assemble(input).getDamageValue() == 0, "repair must stop at full durability");
        require(!recipe.matches(CraftingInput.of(1, 1, List.of(tool)), null), "repair without dust accepted");
        require(!recipe.matches(CraftingInput.of(3, 1, List.of(tool, tool.copy(), dust)), null), "multiple tools accepted");
        require(!recipe.matches(CraftingInput.of(3, 1, List.of(tool, dust, new ItemStack(unrelated, 1))), null), "unrelated ingredient accepted");
        require(recipe.assemble(CraftingInput.of(1, 1, List.of(dust))).isEmpty(), "missing tool produced output");
        values.put(ItemInfo.fromItem(dustHolder), 9L);
        require(!recipe.matches(input, null), "insufficient EMC accepted");
        tool.setDamageValue(0);
        require(!recipe.matches(input, null), "undamaged tool accepted");
    }

    private static void testStorage(Holder<Item> holder) {
        var inventory = new ItemStackHandler(4);
        var named = new ItemStack(holder, 12);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Separate components"));
        inventory.setStackInSlot(0, new ItemStack(holder, 40));
        inventory.setStackInSlot(2, new ItemStack(holder, 30));
        inventory.setStackInSlot(3, named);
        require(!ItemHelper.compactInventory(inventory), "nonempty inventory reported empty");
        require(inventory.getStackInSlot(0).getCount() == 64 && inventory.getStackInSlot(1).getCount() == 6,
                "inventory count/stack limit changed");
        require(ItemStack.matches(inventory.getStackInSlot(2), named), "different components were merged");
        require(inventory.getStackInSlot(3).isEmpty(), "compaction left extra items");
        var snapshot = ItemHelper.immutableCopy(inventory);
        inventory.extractItem(0, 10, false);
        snapshot.setStackInSlot(0, ItemStack.EMPTY);
        require(snapshot.getStackInSlot(0).getCount() == 64, "inventory snapshot aliases source or accepts writes");
        var slots = NonNullList.of(ItemStack.EMPTY, new ItemStack(holder, 60), named.copyWithCount(64));
        var incoming = new ItemStack(holder, 8);
        require(ItemHelper.simulateFit(slots, incoming) == 4, "fit simulation merged incompatible components");
        require(slots.getFirst().getCount() == 60 && incoming.getCount() == 8, "fit simulation mutated input");
        require(ItemHelper.compactInventory(new ItemStackHandler(2)), "empty inventory reported nonempty");
        var old = new GemData(true, Set.of(), List.of(new ItemStack(holder, 60))).withWhitelist(Set.of(named));
        var added = old.addConsumed(new ItemStack(holder, 10));
        require(old.consumed().getFirst().getCount() == 60, "GemData modified previous component value");
        require(added.consumed().size() == 2 && added.consumed().getFirst().getCount() == 64
                && added.consumed().get(1).getCount() == 6, "GemData merge lost counts or exceeded limit");
        require(added.whitelistMatches(named.copyWithCount(32)) && !added.whitelistMatches(incoming), "whitelist component/count identity changed");
        require(added.clearConsumed().consumed().isEmpty() && added.consumed().size() == 2, "GemData clear changed old component");
    }

    private static void testWorldTransmutations() {
        var oakY = Blocks.OAK_LOG.defaultBlockState();
        var oakX = oakY.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        var simple = new SimpleWorldTransmutation(Blocks.OAK_LOG.builtInRegistryHolder(),
                Blocks.SPRUCE_LOG.builtInRegistryHolder(), Blocks.BIRCH_LOG.builtInRegistryHolder());
        var exact = new WorldTransmutation(oakX, Blocks.DIAMOND_BLOCK.defaultBlockState(), Blocks.GOLD_BLOCK.defaultBlockState());
        require(simple.result(oakX, false).getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X, "simple rule lost shared state");
        require(simple.result(oakY, true).is(Blocks.BIRCH_LOG), "alternate result lost");
        require(exact.result(oakY, false) == null, "exact state accepted wrong axis");
        var exactJson = WorldTransmutation.CODEC.encodeStart(JsonOps.INSTANCE, exact).getOrThrow();
        require(WorldTransmutation.CODEC.parse(JsonOps.INSTANCE, exactJson).getOrThrow().equals(exact),
                "exact world rule JSON changed states/alternate");
        var simpleJson = SimpleWorldTransmutation.CODEC.encodeStart(JsonOps.INSTANCE, simple).getOrThrow();
        require(SimpleWorldTransmutation.CODEC.parse(JsonOps.INSTANCE, simpleJson).getOrThrow().equals(simple),
                "simple world rule JSON changed blocks/alternate");
        var entries = new Reference2ObjectLinkedOpenHashMap<Block, SequencedSet<IWorldTransmutation>>();
        entries.put(Blocks.OAK_LOG, new LinkedHashSet<>(List.of(exact, simple)));
        var manager = WorldTransmutationManager.INSTANCE;
        manager.setEntries(entries);
        require(manager.getWorldTransmutation(Blocks.AIR.defaultBlockState()) == null, "air should not transmute");
        require(manager.getWorldTransmutation(oakX).result(oakX, false).is(Blocks.DIAMOND_BLOCK), "exact rule lost priority");
        var range = manager.getWorldTransmutation(oakY);
        require(range.result(oakY, false).is(Blocks.SPRUCE_LOG) && range.result(oakX, true).is(Blocks.GOLD_BLOCK),
                "area conversion failed to dispatch exact state/alternate result");
        manager.removeWorldTransmutation(exact);
        require(manager.getWorldTransmutation(oakX).result(oakX, false).is(Blocks.SPRUCE_LOG), "rule removal failed");
        manager.resetWorldTransmutations();
        require(manager.getWorldTransmutation(oakX).result(oakX, false).is(Blocks.DIAMOND_BLOCK), "reset mutated base rules");
        manager.clearTransmutations();
        require(manager.getWorldTransmutation(oakY) == null, "clear retained base rules");
        manager.register(exact);
        require(manager.getWorldTransmutation(oakX) != null && manager.getWorldTransmutation(oakY) == null, "register after clear failed");
        manager.setEntries(entries);
        require(manager.getWorldTransmutation(oakY) != null, "new entries retained previous overrides");
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            SyncWorldTransmutations.STREAM_CODEC.encode(buffer, new SyncWorldTransmutations(entries));
            var decoded = SyncWorldTransmutations.STREAM_CODEC.decode(buffer);
            require(decoded.transmutations().equals(entries), "world rule network round trip changed states/order/alternate");
            require(buffer.readableBytes() == 0, "world rule packet left unread bytes");
        } finally {
            buffer.release();
        }
        manager.setEntries(new Reference2ObjectLinkedOpenHashMap<>());
    }
}
