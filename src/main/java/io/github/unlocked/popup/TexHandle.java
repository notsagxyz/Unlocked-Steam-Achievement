package io.github.unlocked.popup;

/** A dynamic texture registered with Minecraft. The fields are version specific objects. */
public final class TexHandle {
	public final Object id;
	public final Object texture;
	public final int width;
	public final int height;

	public TexHandle(Object id, Object texture, int width, int height) {
		this.id = id;
		this.texture = texture;
		this.width = width;
		this.height = height;
	}
}
