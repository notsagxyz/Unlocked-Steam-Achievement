package io.github.unlocked.compat;

import io.github.unlocked.popup.HudEditor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.MouseButtonEvent;

/** HUD editor screen for 26.x. All the logic lives in {@link HudEditor}. */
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
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		editor.render(new CanvasImpl(g), mouseX, mouseY, this.width, this.height);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		if (Minecraft.getInstance().level == null) {
			super.extractBackground(g, mouseX, mouseY, delta);
		} else {
			// Keep the world visible (no blur) so the toasts can be placed over the real HUD.
			g.fill(0, 0, this.width, this.height, 0x99000000);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		HudEditor.debug("click " + event.x() + "," + event.y() + " button " + event.button());
		if (super.mouseClicked(event, doubleClick)) {
			HudEditor.debug("  consumed by vanilla screen");
			return true;
		}
		return editor.mouseClicked(event.x(), event.y(), event.button());
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		HudEditor.debug("drag " + event.x() + "," + event.y());
		if (editor.mouseDragged(event.x(), event.y())) return true;
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		editor.mouseReleased();
		return super.mouseReleased(event);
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
