# 🎵 AuraWave
### A Modern JavaFX Desktop Music Player

**Experience your music. Visualize every beat. Control every detail.**

AuraWave is a feature-rich desktop music player built with **Java 21, JavaFX 23, and Apache Maven**. Designed with a sleek, modern interface and a powerful audio playback engine, it combines an immersive listening experience with advanced music management, customizable audio controls, and real-time visualizations.

From managing your personal music library to fine-tuning audio with a 10-band graphic equalizer, AuraWave brings everything together in one elegant desktop application.

---

## ✨ Features at a Glance

| Feature | Description |
|---|---|
| 🎧 Advanced Playback | Complete playback controls with smooth audio transitions |
| 🎚️ 10-Band Equalizer | Custom frequency adjustment with 7 built-in presets |
| 📊 Live Visualizer | Real-time 60 FPS audio spectrum visualization |
| 🎨 Modern UI | Elegant dark and light themes |
| 📚 Music Library | Import, scan, search, sort, and organize music |
| ❤️ Favorites | Save and manage your favorite tracks |
| 🎼 Custom Playlists | Create, rename, and manage personal playlists |
| 🔀 Smart Queue | Shuffle, repeat, reorder, and manage playback |
| 🎵 Mini Player | Compact floating playback interface |
| 💾 Auto Persistence | Automatically saves application settings and library data |

---

## 🖥️ Application Highlights
## Screen Shot
<img src="./image/1.png" style="height:400px">
<img src="./image/2.png" style="height:400px">
<img src="./image/3.png" style="height:400px">
<img src="./image/4.png" style="height:400px">

### 🎧 Powerful Playback Experience

Enjoy seamless music playback with a comprehensive set of controls.

- Play, pause, stop, next, and previous track.
- Interactive seek bar with drag-to-seek and click-to-jump.
- Hover timestamps and remaining-time display.
- Smooth 250ms audio fade-in and fade-out transitions.
- Logarithmic perceptual volume control.
- Mute and unmute with previous-volume memory.
- Adjustable playback speed: `0.75x`, `1.0x`, `1.25x`, and `1.5x`.
- Intelligent previous-track behavior.
- Non-destructive Fisher-Yates shuffle queue.
- Repeat modes: OFF, REPEAT ALL, and REPEAT ONE.

### 🎚️ Professional 10-Band Equalizer

Take control of your listening experience with a customizable graphic equalizer.

**Frequency bands:**

`32Hz` · `64Hz` · `125Hz` · `250Hz` · `500Hz` · `1kHz` · `2kHz` · `4kHz` · `8kHz` · `16kHz`

- Adjustable gain from `-12 dB` to `+12 dB`.
- Enable/disable equalizer processing.
- Seven built-in audio presets:
  - Flat
  - Bass Boost
  - Vocal
  - Rock
  - Electronic
  - Acoustic
  - Jazz
- Automatically reapplies equalizer settings when a new media player becomes ready.

### 📊 Real-Time Spectrum Visualizer

Bring your music to life with dynamic audio visualization.

- JavaFX `AudioSpectrumListener` integration.
- Smooth 60 FPS Canvas-based rendering.
- Dynamic frequency spectrum bars.
- Falling peak indicators.
- Visualizer integrated into both the bottom playback bar and Now Playing showcase.

### 📚 Smart Music Library

Keep your music organized with built-in library management.

- Import individual audio files:
  - MP3
  - WAV
  - M4A
  - AAC
- Recursively scan local music folders.
- Extract metadata using JavaFX Media metadata.
- Read track title, artist, album, and embedded artwork when available.
- Automatically parse filenames using the `Artist - Title` convention as a fallback.
- Generate procedural gradient cover artwork when embedded artwork is unavailable.
- Real-time search across title, artist, and album.
- Sort by:
  - Title
  - Artist
  - Duration
  - Date Added
- Manage favorite tracks.

### 🎼 Custom Playlists & Queue Management

Build and manage your personal music collection.

**Playlist management**
- Create custom playlists.
- Rename existing playlists.
- Delete playlists.
- Add and remove tracks.
- Automatically load the AuraWave Essentials playlist on first launch.

**Play Queue**
- Interactive slide-out queue drawer.
- Reorder tracks using up/down controls.
- Remove individual tracks.
- Clear the entire queue.
- Double-click a queued track to play it.
- Shuffle and repeat playback modes.

### 🎨 Modern User Interface

Designed to deliver a clean, immersive desktop experience.

- Sleek charcoal dark theme by default.
- Beautiful light theme alternative.
- Smooth view-switching fade and slide transitions.
- Animated album artwork transitions.
- Rotating vinyl indicator during playback.
- Responsive button hover and press animations.
- Non-blocking toast notifications.
- Floating mini-player with artwork, track information, transport controls, and seek bar.

### 💾 Automatic Persistence

AuraWave automatically saves your application state between sessions.

Persisted information includes:

- Music library and track metadata.
- Custom playlists.
- Favorite tracks.
- Volume and mute state.
- Playback speed.
- Last-played track.
- Selected theme.
- Equalizer settings and active preset.

**Storage location:**

`~/.javafx-music-player/state.json`

---

## 🎵 Built-in Music Library

AuraWave includes three synthesized stereo 16-bit PCM WAV tracks, allowing you to launch the application and start listening immediately without importing music.

| Track | Duration | Format |
|---|---:|---|
| Midnight Horizon | 18 seconds | Stereo 16-bit PCM WAV |
| Solar Drift | 16 seconds | Stereo 16-bit PCM WAV |
| Velvet Rain | 20 seconds | Stereo 16-bit PCM WAV |

All three tracks are automatically loaded into the **AuraWave Essentials** playlist on first launch.

You can also regenerate the bundled audio files using the included audio generator.

---

## 🛠️ Technology Stack

AuraWave is built using modern Java technologies.

| Technology | Version / Purpose |
|---|---|
| Java | 21+ |
| JavaFX | 23.0.2 |
| JavaFX Controls | UI components |
| JavaFX Media | Audio playback and spectrum analysis |
| JavaFX Graphics | Canvas and visual rendering |
| Apache Maven | 3.8+ |
| Gson | 2.11.0 |
| JavaFX Maven Plugin | 0.0.8 |

---

## 📂 Project Structure

```text
AuraWave/
│
├── pom.xml
│
└── src/
    └── main/
        │
        ├── java/
        │   └── com/
        │       └── musicplayer/
        │           │
        │           ├── App.java
        │           │
        │           ├── model/
        │           │   ├── AppState.java
        │           │   ├── Playlist.java
        │           │   ├── RepeatMode.java
        │           │   └── Track.java
        │           │
        │           ├── service/
        │           │   ├── AudioPlayerService.java
        │           │   ├── DefaultAudioGenerator.java
        │           │   ├── LibraryScannerService.java
        │           │   └── PersistenceService.java
        │           │
        │           └── ui/
        │               ├── EqualizerView.java
        │               ├── MainView.java
        │               ├── MiniPlayerView.java
        │               ├── NowPlayingBar.java
        │               ├── QueueDrawer.java
        │               ├── SidebarView.java
        │               ├── SpectrumVisualizer.java
        │               ├── TrackTableView.java
        │               └── TransitionHelper.java
        │
        └── resources/
            ├── styles.css
            │
            └── audio/
                ├── midnight_horizon.wav
                ├── solar_drift.wav
                └── velvet_rain.wav
```

### Architecture Overview

| Package | Responsibility |
|---|---|
| `model` | Application state, tracks, playlists, and repeat modes |
| `service` | Audio playback, library scanning, WAV generation, and persistence |
| `ui` | JavaFX interface, visualizer, equalizer, queue, and animations |
| `resources` | Stylesheets and bundled audio assets |

---

## 🚀 Getting Started

### Prerequisites

Before running AuraWave, make sure you have:

- **JDK 21 or newer**
- **Apache Maven 3.8 or newer**
- A configured Java environment (`JAVA_HOME` and `PATH`).

Verify your installations:

```bash
java -version
mvn -version
```

### 1. Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/AuraWave.git
```

### 2. Navigate to the Project

```bash
cd AuraWave
```

### 3. Compile the Project

```bash
mvn clean compile
```

### 4. Launch AuraWave

```bash
mvn javafx:run
```

That's it! AuraWave will launch with the built-in **AuraWave Essentials** playlist ready to play.

### Optional: Regenerate Default Audio

To regenerate the three bundled WAV tracks:

```bash
java -cp target/classes com.musicplayer.service.DefaultAudioGenerator
```

The generated files will be saved in:

```text
src/main/resources/audio/
```

---

## ⌨️ Keyboard Shortcuts

Control your listening experience without leaving the keyboard.

| Shortcut | Action |
|---|---|
| `Space` | Play / Pause |
| `←` Left Arrow | Seek backward 5 seconds |
| `→` Right Arrow | Seek forward 5 seconds |
| `↑` Up Arrow | Increase volume by 5% |
| `↓` Down Arrow | Decrease volume by 5% |
| `M` | Mute / Unmute |
| `N` | Play next track |
| `P` | Play previous track |
| `S` | Toggle shuffle |
| `R` | Cycle repeat modes |

**Note:** The Space shortcut is ignored while typing in search fields or text inputs. Previous-track behavior follows the playback position: it restarts the current track when more than 3 seconds have elapsed; otherwise, it selects the previous track.

---

## ⚙️ Application Data & Configuration

AuraWave stores its persistent application state in your home directory.

```text
~/
└── .javafx-music-player/
    └── state.json
```

This JSON file contains the saved library, playlists, favorites, playback preferences, theme, and equalizer configuration.

Your music files remain on your local filesystem.

---

## 🎯 Project Goals

AuraWave was designed around a few core principles:

- **Simplicity:** An intuitive interface that makes music playback effortless.
- **Customization:** Complete control over audio, playlists, themes, and playback preferences.
- **Performance:** Smooth animations and real-time visualization.
- **Persistence:** A consistent experience across application restarts.
- **Extensibility:** A modular architecture that makes future improvements easier.

---

## 🔮 Future Enhancements

Potential areas for future development include:

- Gapless playback.
- Crossfade between tracks.
- Advanced audio effects.
- Album and artist browsing views.
- Lyrics synchronization.
- Additional visualization styles.
- More equalizer presets.
- Improved playlist import and export.

---

## 🤝 Contributing

Contributions, suggestions, and bug reports are welcome!

If you'd like to contribute:

1. Fork the repository.
2. Create a feature branch.
3. Implement your changes.
4. Test your implementation.
5. Submit a pull request.

For major changes, consider opening an issue first to discuss your ideas.

---

## 📜 License

Choose and add an appropriate open-source license before distributing the project.

---

## ❤️ Acknowledgements

Built with **Java 21, JavaFX, and Apache Maven**, with a focus on modern desktop design, smooth audio playback, and an immersive music experience.

---

<div align="center">

# 🎵 AuraWave

**Feel the rhythm. See the sound. Own your music.**

*Crafted for music lovers. Powered by Java.*

</div>
