package moze_intel.projecte.gameObjs.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class PEContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

	public boolean switchingToJEI;

	public PEContainerScreen(T container, Inventory invPlayer, Component title) {
		super(container, invPlayer, title);
	}

	public PEContainerScreen(T container, Inventory invPlayer, Component title, int imageWidth, int imageHeight) {
		super(container, invPlayer, title, imageWidth, imageHeight);
	}

	@Override
	public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		extractBackgroundTexture(graphics, mouseX, mouseY, partialTick);
		super.extractContents(graphics, mouseX, mouseY, partialTick);
	}

	protected void extractBackgroundTexture(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
	}

	@Override
	public void removed() {
		if (!switchingToJEI) {
			//If we are not switching to JEI then run the super close method
			// which will exit the container. We don't want to mark the
			// container as exited if it will be revived when leaving JEI
			super.removed();
		}
	}

	@Override
	public void init() {
		//Mark that we are not switching to JEI if we start being initialized again
		switchingToJEI = false;
		super.init();
	}
}
