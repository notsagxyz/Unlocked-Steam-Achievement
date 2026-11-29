package io.github.unlocked.sound;

import io.github.unlocked.UnlockedClient;
import io.github.unlocked.config.UnlockedConfig;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

/**
 * Plays the popup sound through javax.sound, so any .wav works, including the Steam file
 * on the player's own disk. Runs on its own thread so the game never stutters.
 */
public final class PopupSound {
	private static final String BUNDLED = "/assets/unlocked/sounds/unlock.wav";
	private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Unlocked sound");
		t.setDaemon(true);
		return t;
	});

	private static volatile byte[] cached;
	private static volatile String source = "not loaded";

	private PopupSound() {
	}

	/** Resolves which file to use. Called at startup and on /unlocked reload. */
	public static void reload() {
		EXECUTOR.execute(() -> {
			byte[] data = null;
			String from = "none";
			UnlockedConfig cfg = UnlockedConfig.get();
			try {
				if (!cfg.customSoundPath.isBlank() && Files.isRegularFile(Path.of(cfg.customSoundPath))) {
					data = Files.readAllBytes(Path.of(cfg.customSoundPath));
					from = "custom file " + cfg.customSoundPath;
				} else if (cfg.useSteamSound) {
					Optional<Path> steam = SteamSoundLocator.find(cfg.steamSoundFile);
					if (steam.isPresent()) {
						data = Files.readAllBytes(steam.get());
						from = "Steam " + steam.get();
					}
				}
				if (data == null) {
					try (InputStream in = PopupSound.class.getResourceAsStream(BUNDLED)) {
						if (in != null) {
							data = in.readAllBytes();
							from = "built-in chime";
						}
					}
				}
			} catch (Exception e) {
				UnlockedClient.LOGGER.warn("Could not load popup sound", e);
			}
			cached = data;
			source = from;
			UnlockedClient.LOGGER.info("Unlocked! popup sound: {}", from);
		});
	}

	public static String describeSource() {
		return source;
	}

	public static void play() {
		UnlockedConfig cfg = UnlockedConfig.get();
		if (!cfg.playSound) return;
		float master = Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.MASTER);
		float volume = cfg.volume * master;
		if (volume <= 0.001F) return;
		EXECUTOR.execute(() -> playNow(volume));
	}

	private static void playNow(float volume) {
		byte[] data = cached;
		if (data == null) return;
		try {
			AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(new ByteArrayInputStream(data)));
			Clip clip = AudioSystem.getClip();
			clip.open(audio);
			if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
				FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
				float db = (float) (20.0 * Math.log10(Math.max(volume, 0.0001F)));
				gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
			}
			clip.addLineListener(event -> {
				if (event.getType() == LineEvent.Type.STOP) clip.close();
			});
			clip.start();
		} catch (Exception e) {
			UnlockedClient.LOGGER.warn("Could not play popup sound ({})", source, e);
		}
	}
}
