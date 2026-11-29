<p align="center">
  <img src="docs/banner.png" alt="Unlocked! - Steam Achievement Popups" width="100%">
</p>

<p align="center">
  <a href="https://github.com/notsagxyz/Unlocked-Steam-Achievement/releases/latest"><img src="https://img.shields.io/github/v/release/notsagxyz/Unlocked-Steam-Achievement?style=flat-square&color=1a9fff&label=release" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Minecraft-1.21.1%20→%2026.3-62b47a?style=flat-square" alt="Minecraft 1.21.1 to 26.3">
  <img src="https://img.shields.io/badge/loader-Fabric-dbd0b4?style=flat-square" alt="Fabric">
  <img src="https://img.shields.io/badge/side-client-ffb84e?style=flat-square" alt="Client side">
  <a href="LICENSE"><img src="https://img.shields.io/github/license/notsagxyz/Unlocked-Steam-Achievement?style=flat-square&color=8b929a" alt="MIT license"></a>
</p>

**Unlocked!** swaps Minecraft's advancement toasts for the Steam desktop achievement popup. It uses the same layout, font, slide-in timing and sound. Challenge advancements get the animated golden glow that Steam shows for rare achievements.

<p align="center">
  <img src="docs/demo.gif" alt="Mining diamonds and getting the Steam achievement popup" width="640">
</p>

## Features

- **Matches Steam closely.** The toast is drawn from Steam's own stylesheet: the gradient, the faded Steam logo, the shadow, the icon frame and the 300 ms slide. The mod reads these from your local Steam install, so they follow Steam's own files.
- **Rare glow.** Challenge advancements (Adventuring Time, Monsters Hunted, A Balanced Diet…) get Steam's rotating gold ring around the icon.
- **Steam's sound.** It plays Steam's real notification sound when it can find Steam, and falls back to a built-in chime when it can't.
- **Stacks like Steam.** Several unlocks stack in the corner and slide in and out together, flush to the edge of the screen.
- **In-game editor.** Open it with `/steam` or from Mod Menu. Drag the popup anywhere (it snaps to edges and the center), resize it with the corner handle or the mouse wheel, then pick a background and a slide-in direction.
- **Three backgrounds:** the Steam logo (default), the advancement's item, or none.
- **Slide-in direction:** *Auto* picks the nearest screen edge, like Steam. You can also force bottom, top, left or right.
- **Client only.** It works on any server, because nothing is needed on the server side.

| Steam logo | Item icon | Rare glow |
|:---:|:---:|:---:|
| <img src="docs/toast-steam-logo.png" width="270"> | <img src="docs/toast-item-icon.png" width="270"> | <img src="docs/toast-rare.png" width="270"> |

<p align="center">
  <img src="docs/editor.png" alt="The in-game HUD editor" width="720">
</p>

## Download

| Minecraft | File |
|---|---|
| 26.3 | `unlocked-1.0.0+mc26.3.jar` |
| 26.2 | `unlocked-1.0.0+mc26.2.jar` |
| 26.1 – 26.1.2 | `unlocked-1.0.0+mc26.1.2.jar` |
| 1.21.11 | `unlocked-1.0.0+mc1.21.11.jar` |
| 1.21.9 – 1.21.10 | `unlocked-1.0.0+mc1.21.10.jar` |
| 1.21.6 – 1.21.8 | `unlocked-1.0.0+mc1.21.8.jar` |
| 1.21.5 | `unlocked-1.0.0+mc1.21.5.jar` |
| 1.21.2 – 1.21.4 | `unlocked-1.0.0+mc1.21.4.jar` |
| 1.21 – 1.21.1 | `unlocked-1.0.0+mc1.21.1.jar` |

Download from **[GitHub Releases](https://github.com/notsagxyz/Unlocked-Steam-Achievement/releases/latest)**. Modrinth and CurseForge pages are coming soon.

**Requires:** [Fabric Loader](https://fabricmc.net/use/) 0.16+ and [Fabric API](https://modrinth.com/mod/fabric-api). **Optional:** [Mod Menu](https://modrinth.com/mod/modmenu), which adds a config button that opens the editor.

## Commands

| Command | What it does |
|---|---|
| `/steam` or `/unlocked config` | Open the HUD editor |
| `/unlocked test` / `/unlocked test rare` | Show a test popup (normal / rare) |
| `/unlocked demo` | Three popups in a row |
| `/unlocked showcase` | About 20 seconds of popups with every background, for recording clips |
| `/unlocked reload` | Reload the config, the sound and the Steam assets |
| `/unlocked sound` | Show which sound, font and Steam files are in use |

## Configuration

Everything in the editor is saved to `config/unlocked.json`. That file also holds a few more options:

| Option | Default | |
|---|---|---|
| `enabled` | `true` | Turns the mod on or off |
| `displaySeconds` | `5` | How long each popup stays on screen |
| `maxVisible` | `3` | How many popups can stack at once |
| `showDescription` | `true` | Shows the advancement's description line |
| `rareEffects` | `true` | Gold glow on challenge advancements |
| `playSound` / `volume` | `true` / `0.8` | Popup sound |
| `useSteamSound` | `true` | Uses Steam's sound when Steam is installed |
| `customSoundPath` | `""` | Path to your own `.wav` or `.ogg` file |
| `fontFolder` | `""` | Folder that holds the Motiva Sans font files (see below) |

## Steam files and the font

The mod **doesn't ship any Steam files**. When the game starts, it looks for your Steam install (the registry on Windows, then the usual folders on Windows, macOS and Linux) and reads these from it:

- the notification sound (`steamui/sounds/desktop_toast_default.wav`),
- the Steam logo shape and the glow masks from Steam's UI files.

If Steam isn't installed, the popup still works. It uses the built-in chime and a plain background.

Steam's UI font is **Motiva Sans**, which is a commercial font, so it isn't included. If you own it, put the `.otf`/`.ttf` files in `config/unlocked/fonts/` (or install them on your system) and the mod picks them up. Without it, the popup uses Arial, which is the next font in Steam's own CSS.

## Building

```powershell
./gradlew build release
```

This builds every Minecraft version at once and copies the jars to `build/release/`. Each version folder in `versions/` chooses the small version-specific source sets it needs from `src/`. The shared code lives in `src/main/java`.

## Credits and license

Made by **Notsag**. The code is under the [MIT License](LICENSE).

*Unlocked! is a fan project. It is not affiliated with or endorsed by Valve Corporation or Mojang Studios. Steam and the Steam logo are trademarks of Valve Corporation. Minecraft is a trademark of Mojang Studios.*
