package moze_intel.projecte.integration;

import moze_intel.projecte.api.item_handlers.IItemHandler;
import moze_intel.projecte.integration.avaritia.AvaritiaIntegration;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

public class IntegrationHelper {

	public static final String TRINKETS_MODID = "trinkets";
	public static final String EMI_MODID = "emi";
	public static final String JEI_MODID = "jei";
	public static final String REI_MODID = "roughlyenoughitems";

	/**
	 * Called during common mod init to hook up any loaded optional integrations.
	 * <p>
	 * Trinkets support is temporarily disabled pending a Minecraft 26.1 release.
	 * Avaritia's additional recipes are supplied by an automatically enabled data pack.
	 */
	public static void init() {
		if (FabricLoader.getInstance().isModLoaded(AvaritiaIntegration.MODID)) {
			AvaritiaIntegration.registerRecipePack();
		}
	}

	/**
	 * Returns null while Trinkets support is unavailable on Minecraft 26.1.
	 */
	@Nullable
	public static IItemHandler getCuriosInventory(Player player) {
		return null;
	}

	/**
	 * Retains the registration hook for future Trinkets support; currently a no-op.
	 */
	public static void registerCuriosCapability(Item item) {
	}
}
