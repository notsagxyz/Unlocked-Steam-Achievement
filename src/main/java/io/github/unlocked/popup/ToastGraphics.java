package io.github.unlocked.popup;

import io.github.unlocked.compat.TextureBridge;
import io.github.unlocked.steam.SteamToastPainter;

/**
 * The GPU textures of one toast. The three backgrounds (Top / Middle / Bottom logo offsets)
 * are shared by every toast; the text is painted once; the icon area is repainted every frame
 * while a rare glow is animating.
 */
final class ToastGraphics {
	static final int TOP = 0;
	static final int MIDDLE = 1;
	static final int BOTTOM = 2;
	/** Background without logo, for the item icon and no-art modes. */
	static final int PLAIN = 3;
	/** PLAIN at 90%, drawn over the big item so it shows through at 10%. */
	static final int PLAIN_OVERLAY = 4;
	static final float ITEM_OPACITY = 0.10F;
	private static final int[] LOGO_TOPS = {
		SteamToastPainter.LOGO_TOP, SteamToastPainter.LOGO_MIDDLE, SteamToastPainter.LOGO_BOTTOM,
	};

	private static final TexHandle[] BACKGROUNDS = new TexHandle[5];
	private static float backgroundK = -1F;
	private static int logoVersion = -1;
	private static int counter;

	private final SteamToastPainter.IconAreaCache iconCache = new SteamToastPainter.IconAreaCache();
	private TexHandle text;
	private TexHandle iconArea;
	private float k = -1F;
	private boolean iconPainted;

	static TexHandle background(int variant) {
		return BACKGROUNDS[variant];
	}

	TexHandle text() {
		return text;
	}

	TexHandle iconArea() {
		return iconArea;
	}

	/** Makes sure every texture exists for this scale, and animates the glow. */
	void prepare(Popup popup, float k, boolean rare, boolean showDescription, long now) {
		int logo = io.github.unlocked.steam.SteamAssets.steamLogo().size();
		if (backgroundK != k || logoVersion != logo || BACKGROUNDS[0] == null) {
			releaseShared();
			int w = SteamToastPainter.px(SteamToastPainter.W, k);
			int h = SteamToastPainter.px(SteamToastPainter.H, k);
			for (int i = 0; i < 5; i++) {
				BACKGROUNDS[i] = TextureBridge.create("toast/background_" + i, w, h);
				int[] pixels = i < 3 ? SteamToastPainter.background(k, LOGO_TOPS[i])
					: SteamToastPainter.plainBackground(k, i == PLAIN ? 255 : Math.round(255 * (1F - ITEM_OPACITY)));
				TextureBridge.upload(BACKGROUNDS[i], pixels);
			}
			backgroundK = k;
			logoVersion = logo;
		}
		if (this.k != k || text == null) {
			release();
			this.k = k;
			int id = counter++;
			int w = SteamToastPainter.px(SteamToastPainter.W, k);
			int h = SteamToastPainter.px(SteamToastPainter.H, k);
			text = TextureBridge.create("toast/text_" + id, w, h);
			String description = showDescription ? popup.description.getString() : "";
			TextureBridge.upload(text, SteamToastPainter.text(k, popup.title.getString(), description));
			iconArea = TextureBridge.create("toast/icon_" + id,
				SteamToastPainter.px(SteamToastPainter.PATCH_W, k), h);
			iconPainted = false;
		}
		if (rare || !iconPainted) {
			TextureBridge.upload(iconArea, SteamToastPainter.iconArea(k, rare, now - popup.shownAt, iconCache));
			iconPainted = true;
		}
	}

	void release() {
		if (text != null) TextureBridge.release(text);
		if (iconArea != null) TextureBridge.release(iconArea);
		text = null;
		iconArea = null;
	}

	private static void releaseShared() {
		for (int i = 0; i < BACKGROUNDS.length; i++) {
			if (BACKGROUNDS[i] != null) TextureBridge.release(BACKGROUNDS[i]);
			BACKGROUNDS[i] = null;
		}
	}
}
