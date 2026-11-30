package moze_intel.projecte.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import moze_intel.projecte.gameObjs.block_entities.DMPedestalBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class PedestalRenderer implements BlockEntityRenderer<DMPedestalBlockEntity, PedestalRenderer.State> {

	public static final class State extends BlockEntityRenderState {
		private final ItemStackRenderState renderedItem = new ItemStackRenderState();
		private float rotation;
	}

	private final BlockEntityRendererProvider.Context context;

	public PedestalRenderer(BlockEntityRendererProvider.Context context) {
		this.context = context;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(DMPedestalBlockEntity pedestal, State state, float partialTick, net.minecraft.world.phys.Vec3 cameraPosition,
			net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay breakProgress) {
		BlockEntityRenderState.extractBase(pedestal, state, breakProgress);
		ItemStack stack = pedestal.getInventory().getStackInSlot(0);
		state.renderedItem.clear();
		if (!stack.isEmpty()) {
			context.itemModelResolver().updateForNonLiving(state.renderedItem, stack, ItemDisplayContext.FIXED, null);
			long gameTime = pedestal.getLevel() != null ? pedestal.getLevel().getGameTime() : 0;
			state.rotation = (gameTime % 80) / 80.0F * 360.0F;
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
		if (state.renderedItem.isEmpty()) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.5, 1.0, 0.5);
		poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(state.rotation));
		poseStack.scale(0.6F, 0.6F, 0.6F);
		state.renderedItem.submit(poseStack, collector, state.lightCoords, 0, 0);
		poseStack.popPose();
	}
}
