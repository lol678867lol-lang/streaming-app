# Stream Studio (App)

The streaming program for your PC. It records your screen and streams to Twitch
or saves a video. You control it from Minecraft with the Stream Studio mod (key **K**).

## Easiest: ready-made folder (nothing to install)
1. Push this folder to a **private** GitHub repo.
2. Under **Actions > Build EXE** download `StreamStudio-komplett` and unzip it.
   It contains `StreamStudio.exe`, `ffmpeg.exe` and `config.json`.
3. Put your Twitch stream key into `config.json`.
4. Double-click `StreamStudio.exe` and keep the window open.

## Alternative: with Python
Install Python 3 and FFmpeg (`winget install Gyan.FFmpeg`), then double-click `start.bat`.

## config.json
- `audio_device`: list devices with `ffmpeg -list_devices true -f dshow -i dummy`
- `encoder`: `libx264` or `h264_nvenc` (NVIDIA)
- `resolution`, `fps`, `bitrate_kbps`, `record_folder`
