package moze_intel.projecte.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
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
		collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
			consumer.addVertex(pose, 0, 0, 0).setUv(0, 0).setColor(0, 255, 0, 255).setLight(light);
			consumer.addVertex(pose, 0, 0, 1).setUv(0, 1).setColor(0, 255, 0, 255).setLight(light);
			consumer.addVertex(pose, 1, 0, 1).setUv(1, 1).setColor(0, 255, 0, 255).setLight(light);
			consumer.addVertex(pose, 1, 0, 0).setUv(1, 0).setColor(0, 255, 0, 255).setLight(light);
		});
		poseStack.popPose();
	}
}
