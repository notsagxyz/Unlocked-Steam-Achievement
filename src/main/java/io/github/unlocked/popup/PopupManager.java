package io.github.unlocked.popup;

import io.github.unlocked.config.UnlockedConfig;
import io.github.unlocked.sound.PopupSound;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/** Queue of popups waiting to be shown and the ones currently on screen. Render thread only. */
public final class PopupManager {
	private static final List<Popup> PENDING = new ArrayList<>();
	private static final List<Popup> ACTIVE = new ArrayList<>();

	private PopupManager() {
	}

	public static void push(Popup popup) {
		push(popup, 0L);
	}

	public static void push(Popup popup, long delayMs) {
		popup.notBefore = System.currentTimeMillis() + delayMs;
		PENDING.add(popup);
	}

	public static void clear() {
		PENDING.clear();
		ACTIVE.forEach(Popup::dispose);
		ACTIVE.clear();
	}

	static long displayMs() {
		return (long) (UnlockedConfig.get().displaySeconds * 1000F);
	}

	static List<Popup> tick(long now) {
		long display = displayMs();
		ACTIVE.removeIf(p -> {
			boolean done = p.age(now) >= p.lifetime(display);
			if (done) p.dispose();
			return done;
		});

		boolean playedSound = false;
		int max = UnlockedConfig.get().maxVisible;
		Iterator<Popup> it = PENDING.iterator();
		while (it.hasNext() && ACTIVE.size() < max) {
			Popup popup = it.next();
			if (popup.notBefore > now) continue;
			it.remove();
			popup.shownAt = now;
			ACTIVE.add(popup);
			if (!playedSound) {
				PopupSound.play();
				playedSound = true;
			}
		}
		return Collections.unmodifiableList(ACTIVE);
	}
}
