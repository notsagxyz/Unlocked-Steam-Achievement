package io.github.unlocked.compat;

import io.github.unlocked.popup.HudEditor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** HUD editor screen for 1.21 - 1.21.8. All the logic lives in {@link HudEditor}. */
public final class HudEditorScreen extends Screen {
	private final Screen parent;
	private final HudEditor editor = new HudEditor();

	public HudEditorScreen(Screen parent) {
		super(Component.translatable("unlocked.editor.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		editor.init(this.width, this.height, this::addRenderableWidget, this::onClose);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		editor.render(new CanvasImpl(g), mouseX, mouseY, this.width, this.height);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		if (Minecraft.getInstance().level == null) {
			super.renderBackground(g, mouseX, mouseY, delta);
		} else {
			// Keep the world visible (no blur) so the toasts can be placed over the real HUD.
			g.fill(0, 0, this.width, this.height, 0x99000000);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		HudEditor.debug("click " + mouseX + "," + mouseY + " button " + button);
		if (super.mouseClicked(mouseX, mouseY, button)) return true;
		return editor.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
		HudEditor.debug("drag " + mouseX + "," + mouseY);
		if (editor.mouseDragged(mouseX, mouseY)) return true;
		return super.mouseDragged(mouseX, mouseY, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		editor.mouseReleased();
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		return editor.mouseScrolled(vertical);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		McCompat.openScreen(parent);
	}

	/** Called whenever this screen is replaced, however it was closed: save and clean up. */
	@Override
	public void removed() {
		editor.close();
		super.removed();
	}
}
