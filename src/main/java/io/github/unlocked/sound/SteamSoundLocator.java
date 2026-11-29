package io.github.unlocked.sound;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Finds the Steam installation on the player's computer so we can play the notification
 * sound that is already there. Nothing from Steam is ever shipped inside the mod jar.
 */
public final class SteamSoundLocator {
	private SteamSoundLocator() {
	}

	public static Optional<Path> find(String fileName) {
		for (Path root : candidateRoots()) {
			Path sound = root.resolve("steamui").resolve("sounds").resolve(fileName);
			if (Files.isRegularFile(sound)) {
				return Optional.of(sound);
			}
		}
		return Optional.empty();
	}

	static List<Path> candidateRoots() {
		Set<Path> roots = new LinkedHashSet<>();
		String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
		String home = System.getProperty("user.home", "");

		if (os.contains("win")) {
			registrySteamPath().ifPresent(roots::add);
			addEnv(roots, "ProgramFiles(x86)");
			addEnv(roots, "ProgramFiles");
			roots.add(Path.of("C:\\Program Files (x86)\\Steam"));
		} else if (os.contains("mac")) {
			roots.add(Path.of(home, "Library", "Application Support", "Steam", "Steam.AppBundle", "Steam", "Contents", "MacOS"));
			roots.add(Path.of(home, "Library", "Application Support", "Steam"));
		} else {
			roots.add(Path.of(home, ".steam", "steam"));
			roots.add(Path.of(home, ".steam", "root"));
			roots.add(Path.of(home, ".local", "share", "Steam"));
			roots.add(Path.of(home, ".var", "app", "com.valvesoftware.Steam", ".local", "share", "Steam"));
			roots.add(Path.of(home, "snap", "steam", "common", ".local", "share", "Steam"));
		}
		return new ArrayList<>(roots);
	}

	private static void addEnv(Set<Path> roots, String env) {
		String value = System.getenv(env);
		if (value != null && !value.isBlank()) {
			roots.add(Path.of(value, "Steam"));
		}
	}

	/** Reads HKCU\Software\Valve\Steam\SteamPath, where Steam records its install folder. */
	private static Optional<Path> registrySteamPath() {
		try {
			Process process = new ProcessBuilder("reg", "query", "HKCU\\Software\\Valve\\Steam", "/v", "SteamPath")
				.redirectErrorStream(true)
				.start();
			StringBuilder out = new StringBuilder();
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
				String line;
				while ((line = reader.readLine()) != null) out.append(line).append('\n');
			}
			if (!process.waitFor(3, TimeUnit.SECONDS)) {
				process.destroyForcibly();
				return Optional.empty();
			}
			for (String line : out.toString().split("\n")) {
				int idx = line.indexOf("REG_SZ");
				if (line.contains("SteamPath") && idx >= 0) {
					String value = line.substring(idx + "REG_SZ".length()).trim();
					if (!value.isEmpty()) return Optional.of(Path.of(value.replace('/', '\\')));
				}
			}
		} catch (Exception ignored) {
			// No registry access: fall back to the usual folders.
		}
		return Optional.empty();
	}
}
