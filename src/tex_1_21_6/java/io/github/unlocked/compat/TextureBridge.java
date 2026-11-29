package io.github.unlocked.compat;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.unlocked.popup.TexHandle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.RenderPipelines;

/** Dynamic textures for Minecraft 1.21.6 - 1.21.10. */
public final class TextureBridge {
	private TextureBridge() {
	}

	public static TexHandle create(String path, int width, int height) {
		NativeImage image = new NativeImage(width, height, false);
		DynamicTexture texture = new DynamicTexture(() -> "unlocked", image);
		ResourceLocation id = ResourceLocation.fromNamespaceAndPath("unlocked", path);
		Minecraft.getInstance().getTextureManager().register(id, texture);
		return new TexHandle(id, texture, width, height);
	}

	/** Copies ARGB pixels (row major) into the texture and sends it to the GPU. */
	public static void upload(TexHandle handle, int[] argb) {
		DynamicTexture texture = (DynamicTexture) handle.texture;
		NativeImage image = texture.getPixels();
		int w = handle.width;
		for (int y = 0; y < handle.height; y++) {
			for (int x = 0; x < w; x++) {
				int c = argb[y * w + x];
				image.setPixel(x, y, c);
			}
		}
		texture.upload();
	}

	public static void release(TexHandle handle) {
		Minecraft.getInstance().getTextureManager().release((ResourceLocation) handle.id);
	}

	public static void blit(GuiGraphics g, TexHandle t, int x, int y, int w, int h) {
		g.blit(RenderPipelines.GUI_TEXTURED, (ResourceLocation) t.id, x, y, 0.0F, 0.0F, w, h, t.width, t.height, t.width, t.height);
	}
}
