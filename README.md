<div align="center">

<h1>Kasetto</h1>

<p><i>A retro game player for Android: your own games, a beautiful library, and controls that feel right.</i></p>

</div>

---

## Overview

Kasetto plays classic console games that you own. Point it at a folder and it builds a library with box art, shelves and a game of the day. Pick up with a controller or the on-screen pad, save anywhere, rewind a mistake and carry on where you left off.

Kasetto comes with no games. Game files are never committed to this repository.

---

## ✨ Key Features

### Systems
- **Nintendo:** NES, SNES, Game Boy, Game Boy Color and Game Boy Advance.
- **Sega:** Genesis / Mega Drive (with the 6-button pad), Master System and Game Gear.
- **Sony:** PlayStation, including multi-disc games with a disc changer.
- **Zipped Games:** Games inside zip files play as they are.

### Library
- **Folder Scanning:** Choose a folder and Kasetto finds your games, with box art.
- **Shelves & Search:** Browse by system, find any game fast, and see a game of the day.
- **Your Week:** Play time and recently played games.

### Playing
- **Controllers:** Plug in or pair a controller and it just works, with per-controller button mapping and support for more than one player.
- **Touch Controls:** An on-screen pad that hides itself when a controller is connected, with a choice of styles.
- **Saves & Save States:** In-game saves, save state slots and resume where you left off.
- **Rewind & Fast-Forward:** Rewind a mistake (hold L2) or speed through the slow parts.
- **Run-Ahead:** Less input lag, for games that need quick reactions.
- **Screen Filters:** Shaders for a sharper or more retro picture.
- **Smooth on Any Screen:** Correct speed and clean audio on 60 Hz and 120 Hz displays.

### Your Data
- **Backup & Restore:** Saves, save states and BIOS files in one backup, and your games too if you ask.

---

## Technical Architecture

```text
Language:             Kotlin, C++ (emulator frontend)
UI Framework:         Jetpack Compose (Material 3)
Architecture:         MVVM
Dependency Injection: Koin
Preferences:          DataStore
Emulation:            Libretro cores via LibretroDroid
Image Loading:        Coil
Min / Target SDK:     29 (Android 10) / 37
```

### Project Layout

```text
app/            The app: library, game screen, touch controls, settings and backup
theme/          Shared theme module (palettes, fonts, tokens)
libretrodroid/  Kasetto's copy of LibretroDroid 0.14.0, the libretro frontend (GPL-3.0)
```

### Tech Stack
* **Kotlin** - Modern, concise, and safe programming language.
* **Jetpack Compose** - Declarative UI toolkit for building native Android interfaces.
* **Material 3** - Latest Material Design system for beautiful, accessible UIs.
* **MVVM Architecture** - Separation of concerns for maintainable code.
* **LibretroDroid** - Runs libretro cores with OpenGL video, audio and input. Kasetto keeps its own copy with run-ahead and frame pacing changes.
* **Libretro Cores** - FCEUmm, Snes9x, Genesis Plus GX, Gambatte, mGBA and PCSX ReARMed.
* **DataStore** - Settings and preferences, stored on the device.
* **Koin** - Lightweight dependency injection.
* **Coil** - Box art.
* **Haze** - Glass blur effects.

---

## Setup & Installation

### Prerequisites

* Android Studio (latest version recommended)
* JDK 21
* Android NDK and CMake (installed from the SDK Manager), for the LibretroDroid module
* An arm64 or x86_64 device or emulator running Android 10 (API 29) or newer

### Steps

1. **Clone the Repository**
```bash
git clone https://github.com/MohammadAliUstad/Kasetto.git
cd Kasetto
```

2. **Build & Run**
* Open the project in Android Studio
* Sync Gradle files
* Select your target device/emulator
* Click Run ▶️

3. **Add Your Games**
* Copy games you own to a folder on the device and choose that folder in Kasetto.
* PlayStation games need a BIOS file (such as `scph5501.bin`) that you dump from your own console. Put it next to your games and Kasetto copies it to where the core looks.

---

## 🤝 Contributing

Pull requests are welcome: fork the repo, make your change on a branch, and open a pull request against `main`.

---

## 📄 License

Kasetto is free and open source software, licensed under the **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`). See [`LICENSE`](LICENSE) for the full text and [`NOTICE.md`](NOTICE.md) for the copyright notice and additional terms.

In short, you may use, study, modify and share the code. If you distribute a modified version, you must release its full source code under the same license and keep the copyright notices.


### Name and branding

The license covers the code, not the brand. The **Kasetto** name, the **Yugen Tech** name, the logo and the app icon are **not** licensed under the GPL and remain all rights reserved.

If you publish a fork, give it a different name, icon and application ID, and don't present it as an official Kasetto release. You're welcome to describe it as "based on Kasetto" and link back here. See [`NOTICE.md`](NOTICE.md) for details.

### Third-party code

The `libretrodroid/` module is [LibretroDroid](https://github.com/Swordfish90/LibretroDroid) by Filippo Scognamiglio, licensed under the GNU General Public License v3.0 (see [`libretrodroid/LICENSE`](libretrodroid/LICENSE)). The bundled emulator cores in `app/src/main/jniLibs/` come from the [libretro](https://www.libretro.com/) project and keep their own licenses.

### Contributing and licensing

By submitting a pull request, you agree that your contribution is licensed under GPL-3.0-or-later.

---

## Contact

Found a bug or have an idea? [Open an issue](https://github.com/MohammadAliUstad/Kasetto/issues) or [send an email](mailto:mohammadaliustad@gmail.com).

Kasetto is made by [Mohammad Ali Ustad](https://github.com/MohammadAliUstad) under [Yugen Tech](https://play.google.com/store/apps/developer?id=Yugen+Tech).
