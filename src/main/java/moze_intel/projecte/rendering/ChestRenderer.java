package moze_intel.projecte.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import moze_intel.projecte.gameObjs.block_entities.EmcChestBlockEntity;
import moze_intel.projecte.gameObjs.registration.impl.BlockRegistryObject;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.NotNull;

// Only used on the client. Adapted from the vanilla chest renderer.
public class ChestRenderer implements BlockEntityRenderer<EmcChestBlockEntity, ChestRenderer.State> {

	public static final class State extends BlockEntityRenderState {
		private float facingRotation;
		private float lidRotation;
	}

	private final net.minecraft.client.model.geom.ModelPart lid;
	private final net.minecraft.client.model.geom.ModelPart bottom;
	private final net.minecraft.client.model.geom.ModelPart lock;
	private final BlockRegistryObject<?, ?> type;
	private final Identifier texture;

	public ChestRenderer(BlockEntityRendererProvider.Context context, Identifier texture, BlockRegistryObject<?, ?> type) {
		this.texture = texture;
		this.type = type;
		net.minecraft.client.model.geom.ModelPart model = context.bakeLayer(net.minecraft.client.model.geom.ModelLayers.CHEST);
		this.bottom = model.getChild("bottom");
		this.lid = model.getChild("lid");
		this.lock = model.getChild("lock");
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(EmcChestBlockEntity chest, State state, float partialTick, net.minecraft.world.phys.Vec3 cameraPosition,
			net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay breakProgress) {
		BlockEntityRenderState.extractBase(chest, state, breakProgress);
		state.facingRotation = 0;
		if (chest.getLevel() != null && !chest.isRemoved()) {
			BlockState blockState = chest.getLevel().getBlockState(chest.getBlockPos());
			if (blockState.is(type.getBlock())) {
				Direction facing = blockState.getValue(BlockStateProperties.HORIZONTAL_FACING);
				state.facingRotation = -facing.toYRot();
			}
		}
		float openness = 1.0F - chest.getOpenNess(partialTick);
		state.lidRotation = -(1.0F - openness * openness * openness) * Mth.HALF_PI;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
		poseStack.pushPose();
		poseStack.translate(0.5, 0.5, 0.5);
		poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(state.facingRotation));
		poseStack.translate(-0.5, -0.5, -0.5);
		lid.xRot = state.lidRotation;
		lock.xRot = state.lidRotation;
		var renderType = RenderTypes.entityCutout(texture);
		collector.submitModelPart(lid, poseStack, renderType, state.lightCoords, 0, null, 0, state.breakProgress);
		collector.submitModelPart(lock, poseStack, renderType, state.lightCoords, 0, null, 0, state.breakProgress);
		collector.submitModelPart(bottom, poseStack, renderType, state.lightCoords, 0, null, 0, state.breakProgress);
		poseStack.popPose();
	}
}
