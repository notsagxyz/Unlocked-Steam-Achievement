package io.github.unlocked.popup;

import net.minecraft.world.item.ItemStack;

/**
 * The handful of drawing calls the popup needs. Every Minecraft version family provides its
 * own implementation (GuiGraphics with PoseStack, GuiGraphics with Matrix3x2f, or the 26.x
 * GuiGraphicsExtractor), so the toast itself is written once.
 */
public interface Canvas {
	/** GUI width in GUI units. */
	int width();

	/** GUI height in GUI units. */
	int height();

	/** Called once before the popups are drawn, to put them above everything else. */
	void beginLayer();

	void endLayer();

	/** Makes everything drawn after this call appear on top of what was drawn before. */
	void raise();

	void push();

	void pop();

	void translate(float x, float y);

	void scale(float s);

	/** Clockwise rotation around the current origin. */
	void rotate(float degrees);

	void item(ItemStack stack, int x, int y);

	void fill(int x0, int y0, int x1, int y1, int argb);

	/** Minecraft font with shadow, for the HUD editor labels. */
	void text(String text, int x, int y, int argb);

	int textWidth(String text);

	/** Draws the whole texture stretched over the given rectangle. */
	void blit(TexHandle texture, int x, int y, int w, int h);

	/** Clips to a rectangle given in absolute GUI units. */
	void scissor(int x0, int y0, int x1, int y1);

	void endScissor();
}
