package moze_intel.projecte.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import moze_intel.projecte.rendering.PERenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/** Based on the vanilla DragonFireballRenderer. */
public class EntitySpriteRenderer<ENTITY extends Entity> extends EntityRenderer<ENTITY, EntityRenderState> {

	private final Identifier texture;
	private final RenderType renderType;

	public EntitySpriteRenderer(EntityRendererProvider.Context context, Identifier texture) {
		super(context);
		this.texture = texture;
		this.renderType = PERenderType.sprite(texture);
	}

	@Override
	protected int getBlockLightLevel(ENTITY entity, BlockPos pos) {
		return 15;
	}

	@Override
	public EntityRenderState createRenderState() {
		return new EntityRenderState();
	}

	@Override
	public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
		poseStack.pushPose();
		poseStack.scale(0.5F, 0.5F, 0.5F);
		poseStack.mulPose(cameraState.orientation);
		collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> renderQuad(pose, consumer, state.lightCoords));
		poseStack.popPose();
	}

	static void renderQuad(PoseStack.Pose pose, VertexConsumer consumer, int light) {
		vertex(consumer, pose, 0, 0, 0, 1, light);
		vertex(consumer, pose, 1, 0, 1, 1, light);
		vertex(consumer, pose, 1, 1, 1, 0, light);
		vertex(consumer, pose, 0, 1, 0, 0, light);
	}

	private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float u, float v, int light) {
		consumer.addVertex(pose, x - 0.5F, y, 0)
				.setColor(255, 255, 255, 255)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, 0, 1, 0);
	}
}
