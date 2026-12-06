# Stream Studio

Go live on Twitch or record your screen from Minecraft Java 1.21.11 (Fabric). Press **K** in game.

Two parts in one repo:
- **Mod** (Java files in the root): the remote control inside Minecraft.
- **App** (`app/`): the streaming program on your PC (records the screen with FFmpeg).

## Download after the build (GitHub > Actions)
- **Build Mod** > artifact `streamstudio-jar`: put the `.jar` into your `mods` folder
  (Fabric Loader 0.18+ and Fabric API for 1.21.11).
- **Build App** > artifact `StreamStudio-App`: unzip, put your Twitch stream key into `config.json`,
  start `StreamStudio.exe` and keep it open. FFmpeg is already included.

## Playing
1. Start `StreamStudio.exe`.
2. Start Minecraft with the mod and press **K**.
3. **Go live** or **Record video**.

Keep this repo **private** and never commit your real stream key.
