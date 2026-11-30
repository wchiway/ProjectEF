package moze_intel.projecte.mixin.client;

import java.util.UUID;
import moze_intel.projecte.rendering.YueRenderStateAccess;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {

	@Unique
	private static final UUID PROJECTE_SIN_UUID = UUID.fromString("5f86012c-ca4b-451a-989c-8fab167af647");
	@Unique
	private static final UUID PROJECTE_CLAR_UUID = UUID.fromString("e5c59746-9cf7-4940-a849-d09e1f1efc13");
	@Unique
	private static final Identifier PROJECTE_HEART_TEXTURE = Identifier.fromNamespaceAndPath("projecte", "textures/models/heartcircle.png");
	@Unique
	private static final Identifier PROJECTE_YUE_TEXTURE = Identifier.fromNamespaceAndPath("projecte", "textures/models/yuecircle.png");

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void projecte$extractYueRenderData(Avatar avatar, AvatarRenderState renderState, float partialTick, CallbackInfo ci) {
		Identifier texture = null;
		if (avatar instanceof Player player) {
			UUID playerId = player.getUUID();
			if (FabricLoader.getInstance().isDevelopmentEnvironment() || PROJECTE_SIN_UUID.equals(playerId) || PROJECTE_CLAR_UUID.equals(playerId)) {
				texture = PROJECTE_CLAR_UUID.equals(playerId) ? PROJECTE_HEART_TEXTURE : PROJECTE_YUE_TEXTURE;
			}
		}
		((YueRenderStateAccess) (Object) renderState).setProjecteYueTexture(texture);
	}
}
