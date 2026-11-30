package moze_intel.projecte.rendering;

import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/** Access to ProjectE's per-frame player-layer texture stored on an avatar render state. */
public interface YueRenderStateAccess {

	@Nullable
	Identifier getProjecteYueTexture();

	void setProjecteYueTexture(@Nullable Identifier texture);
}
