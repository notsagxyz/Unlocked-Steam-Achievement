<p align="center">
  <img src="docs/banner.png" alt="Unlocked! - Steam Achievement Popups" width="100%">
</p>

<p align="center">
  <a href="https://github.com/notsagxyz/Unlocked-Steam-Achievement/releases/latest"><img src="https://img.shields.io/github/v/release/notsagxyz/Unlocked-Steam-Achievement?style=flat-square&color=1a9fff&label=release" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Minecraft-1.20.1%20→%2026.3-62b47a?style=flat-square" alt="Minecraft 1.20.1 to 26.3">
  <img src="https://img.shields.io/badge/loader-Fabric%20%7C%20Forge%20%7C%20NeoForge-dbd0b4?style=flat-square" alt="Fabric, Forge and NeoForge">
  <img src="https://img.shields.io/badge/side-client-ffb84e?style=flat-square" alt="Client side">
  <a href="https://modrinth.com/mod/unlocked-steam-achievement-popups-for-minecraft"><img src="https://img.shields.io/badge/Modrinth-download-1bd96a?style=flat-square&logo=modrinth&logoColor=white" alt="Modrinth"></a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/unlocked-steam-achievement-popups"><img src="https://img.shields.io/badge/CurseForge-download-f16436?style=flat-square&logo=curseforge&logoColor=white" alt="CurseForge"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/notsagxyz/Unlocked-Steam-Achievement?style=flat-square&color=8b929a" alt="MIT license"></a>
</p>

**Unlocked!** swaps Minecraft's advancement toasts for the Steam desktop achievement popup. It uses the same layout, font, slide-in timing and sound. Challenge advancements get the animated golden glow that Steam shows for rare achievements. It runs on Fabric, Forge and NeoForge, from Minecraft 1.20.1 to 26.3.

<p align="center">
  <img src="docs/demo.gif" alt="Mining diamonds and getting the Steam achievement popup" width="640">
</p>

## Features

- **Matches Steam closely.** The toast is drawn from Steam's own stylesheet: the gradient, the faded Steam logo, the shadow, the icon frame and the 300 ms slide. Steam's logo shape and glow masks come built in, so you don't need Steam installed.
- **Rare glow.** Challenge advancements (Adventuring Time, Monsters Hunted, A Balanced Diet…) get Steam's rotating gold ring around the icon.
- **Steam's sound.** It plays Steam's notification sound, built into the mod. You can switch to a softer chime or your own file.
- **Stacks like Steam.** Several unlocks stack in the corner and slide in and out together, flush to the edge of the screen.
- **In-game editor.** Open it with `/steam`, from Mod Menu on Fabric, or from the Mods list on Forge and NeoForge. Drag the popup anywhere (it snaps to edges and the center), resize it with the corner handle or the mouse wheel, then pick a background and a slide-in direction.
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

Pick the jar for your loader and Minecraft version. Every file is named `unlocked-1.1.0+<loader>-mc<version>.jar`.

| Minecraft | Fabric | Forge | NeoForge |
|---|:---:|:---:|:---:|
| 26.3 | ✓ | ✓ | ✓ |
| 26.2 | ✓ | ✓ | ✓ |
| 26.1 – 26.1.2 | ✓ | ✓ | ✓ |
| 1.21.11 | ✓ | ✓ | ✓ |
| 1.21.9 – 1.21.10 | ✓ | ✓ | ✓ |
| 1.21.6 – 1.21.8 | ✓ | ✓ | ✓ |
| 1.21.5 | ✓ | ✓ | ✓ |
| 1.21.4 | ✓ | ✓ | ✓ |
| 1.21.3 | ✓ | ✓ | ✓ |
| 1.21.2 | ✓ | | ✓ |
| 1.21 – 1.21.1 | ✓ | ✓ | ✓ |
| 1.20.6 | ✓ | ✓ | ✓ |
| 1.20.5 | ✓ | | ✓ |
| 1.20.4 | ✓ | ✓ | ✓ |
| 1.20.3 | ✓ | ✓ | |
| 1.20.2 | ✓ | ✓ | ✓ |
| 1.20 – 1.20.1 | ✓ | ✓ | |

Download from **[Modrinth](https://modrinth.com/mod/unlocked-steam-achievement-popups-for-minecraft)**, **[CurseForge](https://www.curseforge.com/minecraft/mc-mods/unlocked-steam-achievement-popups)** or **[GitHub Releases](https://github.com/notsagxyz/Unlocked-Steam-Achievement/releases/latest)**.

**Requires:**

- **Fabric:** [Fabric Loader](https://fabricmc.net/use/) 0.16+ and [Fabric API](https://modrinth.com/mod/fabric-api). [Mod Menu](https://modrinth.com/mod/modmenu) is optional and adds a config button that opens the editor.
- **Forge** or **NeoForge:** nothing else. Just the loader for your Minecraft version.

## Commands

| Command | What it does |
|---|---|
| `/steam` or `/unlocked config` | Open the HUD editor |
| `/unlocked test` / `/unlocked test rare` | Show a test popup (normal / rare) |
| `/unlocked demo` | Three popups in a row |
| `/unlocked showcase` | About 20 seconds of popups with every background, for recording clips |
| `/unlocked reload` | Reload the config, the sound and the font |
| `/unlocked sound` | Show which sound and font are in use |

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
| `useSteamSound` | `true` | Steam's sound; `false` plays the built-in chime |
| `customSoundPath` | `""` | Path to your own `.wav` or `.ogg` file |
| `fontFolder` | `""` | Folder with font files that replace the built-in Motiva Sans |

## Building

```powershell
./gradlew build release
```

```powershell
./gradlew -p multiloader build
```

The first command builds the Fabric jars, the second the Forge and NeoForge ones. Both copy them to `build/release/`. Each folder in `versions/` (Fabric) and `multiloader/targets/` (Forge, NeoForge) chooses the small version-specific source sets it needs from `src/`. The shared code lives in `src/main/java`.

## Credits and license

Made by **Notsag**. The code is under the [MIT License](LICENSE).

*Unlocked! is a fan project. It is not affiliated with or endorsed by Valve Corporation or Mojang Studios. Steam and the Steam logo are trademarks of Valve Corporation. Minecraft is a trademark of Mojang Studios.*
