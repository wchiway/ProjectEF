package moze_intel.projecte.gameObjs.registration.impl;

import java.util.function.Function;
import java.util.function.Supplier;
import moze_intel.projecte.gameObjs.items.IBlockItemTooltip;
import moze_intel.projecte.gameObjs.items.TooltipBlockItem;
import moze_intel.projecte.gameObjs.registration.DoubleDeferredRegister;
import moze_intel.projecte.gameObjs.registration.PEDeferredHolder;
import moze_intel.projecte.gameObjs.registration.impl.BlockRegistryObject.WallOrFloorBlockRegistryObject;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class BlockDeferredRegister extends DoubleDeferredRegister<Block, Item> {

	public BlockDeferredRegister(String modid) {
		super(Registries.BLOCK, new ItemDeferredRegister(modid), modid);
	}

	public BlockRegistryObject<Block, BlockItem> register(String name, BlockBehaviour.Properties properties) {
		return register(name, () -> new Block(properties.setId(blockKey(name))));
	}

	public <BLOCK extends Block> BlockRegistryObject<BLOCK, BlockItem> register(String name, Function<BlockBehaviour.Properties, BLOCK> blockFactory) {
		return register(name, blockFactory, block -> createBlockItem(block, itemProperties(block)));
	}

	public <BLOCK extends Block, ITEM extends BlockItem> BlockRegistryObject<BLOCK, ITEM> register(String name,
			Function<BlockBehaviour.Properties, BLOCK> blockFactory, Function<BLOCK, ITEM> itemCreator) {
		return register(name, () -> blockFactory.apply(BlockBehaviour.Properties.of().setId(blockKey(name))), itemCreator);
	}

	public <BLOCK extends Block> BlockRegistryObject<BLOCK, BlockItem> register(String name, Supplier<? extends BLOCK> blockSupplier) {
		return register(name, blockSupplier, block -> createBlockItem(block, itemProperties(block)));
	}

	/** Creates keyed block item properties after the corresponding block has been registered. */
	public Item.Properties itemProperties(Block block) {
		ResourceKey<Block> blockKey = BuiltInRegistries.BLOCK.getResourceKey(block).orElseThrow();
		return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, blockKey.identifier())).useBlockDescriptionPrefix();
	}

	/** Creates the appropriate block item while preserving standard item properties. */
	public BlockItem createBlockItem(Block block, Item.Properties properties) {
		return block instanceof IBlockItemTooltip ? new TooltipBlockItem(block, properties) : new BlockItem(block, properties);
	}

	private ResourceKey<Block> blockKey(String name) {
		return ResourceKey.create(Registries.BLOCK, net.minecraft.resources.Identifier.fromNamespaceAndPath(primaryRegister.getNamespace(), name));
	}

	public <BLOCK extends Block, WALL_BLOCK extends Block> WallOrFloorBlockRegistryObject<BLOCK, WALL_BLOCK, StandingAndWallBlockItem> registerWallOrFloorItem(String name,
			Function<BlockBehaviour.Properties, BLOCK> blockSupplier, Function<BlockBehaviour.Properties, WALL_BLOCK> wallBlockSupplier,
			BlockBehaviour.Properties baseProperties) {
		PEDeferredHolder<Block, BLOCK> primaryObject = primaryRegister.register(name, () -> blockSupplier.apply(baseProperties.setId(blockKey(name))));
		// Copy the registered floor properties; the wall has its own ID but uses the floor's loot table.
		PEDeferredHolder<Block, WALL_BLOCK> wallObject = primaryRegister.register("wall_" + name, () -> wallBlockSupplier.apply(
				BlockBehaviour.Properties.ofFullCopy(primaryObject.get()).setId(blockKey("wall_" + name)).overrideLootTable(primaryObject.get().getLootTable())));
		return new WallOrFloorBlockRegistryObject<>(primaryObject, wallObject, secondaryRegister.register(name, () -> new StandingAndWallBlockItem(primaryObject.get(), wallObject.get(),
				Direction.DOWN, itemProperties(primaryObject.get()))));
	}

	public <BLOCK extends Block, ITEM extends BlockItem> BlockRegistryObject<BLOCK, ITEM> register(String name, Supplier<? extends BLOCK> blockSupplier,
			Function<BLOCK, ITEM> itemCreator) {
		return register(name, blockSupplier, itemCreator, BlockRegistryObject::new);
	}
}
