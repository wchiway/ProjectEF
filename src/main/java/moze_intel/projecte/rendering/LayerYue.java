package moze_intel.projecte.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class LayerYue extends RenderLayer<AvatarRenderState, PlayerModel> {

	public LayerYue(AvatarRenderer<?> renderer) {
		super(renderer);
	}

	@Override
	public void submit(@NotNull PoseStack poseStack, @NotNull SubmitNodeCollector collector, int light, @NotNull AvatarRenderState state,
			float limbSwing, float limbSwingAmount) {
		Identifier texture = ((YueRenderStateAccess) state).getProjecteYueTexture();
		if (state.isInvisible || texture == null) {
			return;
		}
		poseStack.pushPose();
		getParentModel().body.translateAndRotate(poseStack);
		double yShift = -0.498;
		if (state.isCrouching) {
			poseStack.mulPose(com.mojang.math.Axis.XN.rotation(0.5F));
			yShift = -0.44;
		}
		poseStack.mulPose(com.mojang.math.Axis.ZP.rotation(Mth.PI));
		poseStack.scale(3, 3, 3);
		poseStack.translate(-0.5, yShift, -0.5);
		RenderType renderType = PERenderType.yue(texture);
		collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> renderQuad(pose, consumer, light));
		poseStack.popPose();
	}

	static void renderQuad(PoseStack.Pose pose, VertexConsumer consumer, int light) {
		vertex(consumer, pose, 0, 0, 0, 0, light);
		vertex(consumer, pose, 0, 1, 0, 1, light);
		vertex(consumer, pose, 1, 1, 1, 1, light);
		vertex(consumer, pose, 1, 0, 1, 0, light);
	}

	private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float z, float u, float v, int light) {
		consumer.addVertex(pose, x, 0, z)
				.setUv(u, v)
				.setColor(0, 255, 0, 255)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, 0, 1, 0);
	}
}
