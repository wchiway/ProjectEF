package moze_intel.projecte.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Object2ReferenceMap;
import java.util.ArrayList;
import java.util.List;
import moze_intel.projecte.config.ProjectEConfig;
import moze_intel.projecte.gameObjs.items.PhilosophersStone;
import moze_intel.projecte.gameObjs.items.PhilosophersStone.PhilosophersStoneMode;
import moze_intel.projecte.gameObjs.registries.PEItems;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Preview and world highlight for the philosopher's stone. */
public class TransmutationRenderingOverlay {

	private record ShapeRenderData(BlockPos pos, VoxelShape shape) {
	}

	private record OverlayRenderState(List<ShapeRenderData> shapes, float alpha) {
	}

	private final Minecraft mc = Minecraft.getInstance();
	@Nullable
	private Block transmutationResult;
	@Nullable
	private OverlayRenderState overlayRenderState;
	private long lastGameTime;

	public void onHudRender(@NotNull GuiGraphicsExtractor graphics, @NotNull DeltaTracker delta) {
		if (mc.options.hideGui || transmutationResult == null) {
			return;
		}
		if (transmutationResult instanceof LiquidBlock) {
			BlockState state = transmutationResult.defaultBlockState();
			var fluidState = state.getFluidState();
			var fluidModel = mc.getModelManager().getFluidStateModelSet().get(fluidState);
			var sprite = fluidModel.stillMaterial().sprite();
			int atlasWidth = Math.round(sprite.contents().width() / (sprite.getU1() - sprite.getU0()));
			int atlasHeight = Math.round(sprite.contents().height() / (sprite.getV1() - sprite.getV0()));
			int tint = fluidModel.tintSource() == null ? 0xFFFFFFFF : 0xFF000000 | fluidModel.tintSource().color(state);
			graphics.blit(RenderPipelines.GUI_TEXTURED, sprite.atlasLocation(), 1, 1, sprite.getX(), sprite.getY(), 16, 16,
					sprite.contents().width(), sprite.contents().height(), atlasWidth, atlasHeight, tint);
		} else {
			// Render as an item: rendering its block model directly breaks blocks such as glass panes.
			graphics.item(new ItemStack(transmutationResult), 1, 1);
		}
		long gameTime = mc.level == null ? 0 : mc.level.getGameTime();
		if (lastGameTime != gameTime) {
			transmutationResult = null;
			lastGameTime = gameTime;
		}
	}

	/** Extracts the transmutation preview and its world shapes after vanilla has extracted the outline state. */
	public void extractBlockOutline(@NotNull LevelExtractionContext context, @NotNull HitResult hitResult) {
		Player player = mc.player;
		if (player == null || player.level() != context.level()) {
			clearPreview(context.level().getGameTime());
			return;
		}
		Level level = context.level();
		lastGameTime = level.getGameTime();
		ItemStack stack = player.getMainHandItem();
		if (stack.isEmpty()) {
			stack = player.getOffhandItem();
		}
		if (stack.isEmpty() || !stack.is(PEItems.PHILOSOPHERS_STONE.get())) {
			clearPreview(lastGameTime);
			return;
		}
		boolean isSneaking = player.isSecondaryUseActive();
		PhilosophersStone philoStone = (PhilosophersStone) stack.getItem();
		BlockHitResult hit = philoStone.getHitBlock(level, player, isSneaking);
		if (hit.getType() != HitResult.Type.BLOCK) {
			clearPreview(lastGameTime);
			return;
		}
		int charge = philoStone.getCharge(stack);
		PhilosophersStoneMode mode = philoStone.getMode(stack);
		Object2ReferenceMap<BlockPos, BlockState> changes = PhilosophersStone.getChanges(level, hit.getBlockPos(), hit.getDirection(), player.getDirection(),
				isSneaking, mode, charge);
		if (changes.isEmpty()) {
			clearPreview(lastGameTime);
			return;
		}
		transmutationResult = changes.values().iterator().next().getBlock();
		List<ShapeRenderData> shapes = new ArrayList<>(changes.size());
		CollisionContext selectionContext = CollisionContext.of(player);
		for (BlockPos pos : changes.keySet()) {
			BlockState state = level.getBlockState(pos);
			if (!state.isAir()) {
				VoxelShape shape = state.getShape(level, pos, selectionContext);
				if (!shape.isEmpty()) {
					shapes.add(new ShapeRenderData(pos.immutable(), shape));
				}
			}
		}
		float alpha = ProjectEConfig.client.pulsatingOverlay.get() ? getPulseProportion() * 0.60F : 0.35F;
		overlayRenderState = new OverlayRenderState(List.copyOf(shapes), alpha);
	}

	/** Submits the extracted world overlay before vanilla submits the block outline. */
	public boolean submitBlockOutline(@NotNull LevelRenderContext context, @Nullable BlockOutlineRenderState outlineState) {
		OverlayRenderState state = overlayRenderState;
		if (state == null) {
			return true;
		}
		Vec3 cameraPosition = context.levelState().cameraRenderState.pos;
		PoseStack poseStack = context.poseStack();
		SubmitNodeCollector collector = context.submitNodeCollector();
		for (ShapeRenderData shapeData : state.shapes()) {
			BlockPos pos = shapeData.pos();
			double offsetX = pos.getX() - cameraPosition.x;
			double offsetY = pos.getY() - cameraPosition.y;
			double offsetZ = pos.getZ() - cameraPosition.z;
			VoxelShape shape = shapeData.shape();
			collector.submitCustomGeometry(poseStack, RenderTypes.debugFilledBox(), (pose, consumer) -> shape.forAllBoxes(
					(minX, minY, minZ, maxX, maxY, maxZ) -> drawBox(pose, consumer,
							offsetX + minX, offsetY + minY, offsetZ + minZ, offsetX + maxX, offsetY + maxY, offsetZ + maxZ, state.alpha())));
		}
		return true;
	}

	private void clearPreview(long gameTime) {
		transmutationResult = null;
		overlayRenderState = null;
		lastGameTime = gameTime;
	}

	private static void drawBox(Pose pose, VertexConsumer consumer, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float alpha) {
		int alphaByte = (int) (alpha * 255);
		face(pose, consumer, alphaByte, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ);
		face(pose, consumer, alphaByte, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ);
		face(pose, consumer, alphaByte, maxX, minY, minZ, minX, minY, minZ, minX, minY, maxZ, maxX, minY, maxZ);
		face(pose, consumer, alphaByte, minX, maxY, maxZ, minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ);
		face(pose, consumer, alphaByte, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ);
		face(pose, consumer, alphaByte, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ);
	}

	private static void face(Pose pose, VertexConsumer consumer, int alpha, double... xyz) {
		for (int i = 0; i < xyz.length; i += 3) {
			consumer.addVertex(pose, (float) xyz[i], (float) xyz[i + 1], (float) xyz[i + 2]).setColor(255, 255, 255, alpha);
		}
	}

	private float getPulseProportion() {
		return (float) (0.5F * Math.sin(System.currentTimeMillis() / 350.0) + 0.5F);
	}
}
