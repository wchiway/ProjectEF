package moze_intel.projecte.mixin.client;

import moze_intel.projecte.rendering.YueRenderStateAccess;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class AvatarRenderStateMixin implements YueRenderStateAccess {

	@Unique
	@Nullable
	private Identifier projecte$yueTexture;

	@Override
	@Nullable
	public Identifier getProjecteYueTexture() {
		return projecte$yueTexture;
	}

	@Override
	public void setProjecteYueTexture(@Nullable Identifier texture) {
		projecte$yueTexture = texture;
	}
}
