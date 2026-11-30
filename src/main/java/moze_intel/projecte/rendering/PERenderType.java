package moze_intel.projecte.rendering;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Small wrappers around the public 26.1 render types used by ProjectE geometry. */
public final class PERenderType {

	private PERenderType() {
	}

	public static RenderType sprite(Identifier texture) {
		return RenderTypes.entityCutout(texture);
	}

	public static RenderType yue(Identifier texture) {
		return RenderTypes.entityTranslucent(texture);
	}

	public static RenderType transmutationOverlay() {
		return RenderTypes.debugFilledBox();
	}
}
