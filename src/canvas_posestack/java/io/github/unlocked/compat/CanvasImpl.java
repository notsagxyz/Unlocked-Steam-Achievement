package io.github.unlocked.compat;

import io.github.unlocked.popup.Canvas;
import io.github.unlocked.popup.TexHandle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** Minecraft 1.21 - 1.21.5: GuiGraphics with a 3D PoseStack. */
public final class CanvasImpl implements Canvas {
	private final GuiGraphics g;

	public CanvasImpl(GuiGraphics g) {
		this.g = g;
	}

	@Override public int width() { return g.guiWidth(); }
	@Override public int height() { return g.guiHeight(); }
	@Override public void beginLayer() { g.pose().pushPose(); g.pose().translate(0.0F, 0.0F, 950.0F); }
	@Override public void endLayer() { g.pose().popPose(); }
	@Override public void raise() { g.pose().translate(0.0F, 0.0F, 600.0F); }
	@Override public void push() { g.pose().pushPose(); }
	@Override public void pop() { g.pose().popPose(); }
	@Override public void translate(float x, float y) { g.pose().translate(x, y, 0.0F); }
	@Override public void scale(float s) { g.pose().scale(s, s, 1.0F); }
	@Override public void rotate(float degrees) { g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(degrees)); }
	@Override public void item(ItemStack stack, int x, int y) { g.renderItem(stack, x, y); }
	@Override public void fill(int x0, int y0, int x1, int y1, int argb) { g.fill(x0, y0, x1, y1, argb); }
	@Override public void text(String s, int x, int y, int argb) { g.drawString(Minecraft.getInstance().font, s, x, y, argb, true); }
	@Override public int textWidth(String s) { return Minecraft.getInstance().font.width(s); }
	@Override public void blit(TexHandle tex, int x, int y, int w, int h) { TextureBridge.blit(g, tex, x, y, w, h); }
	@Override public void scissor(int x0, int y0, int x1, int y1) { g.enableScissor(x0, y0, x1, y1); }
	@Override public void endScissor() { g.disableScissor(); }
}
