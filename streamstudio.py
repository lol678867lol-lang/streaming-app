"""Stream Studio - Streaming-App, die du aus Minecraft heraus steuerst."""
import asyncio
import json
import subprocess
import sys
import time
from pathlib import Path

import websockets

BASE = Path(sys.executable).parent if getattr(sys, "frozen", False) else Path(__file__).parent
_cfg_file = BASE / "config.local.json"
if not _cfg_file.exists():
    _cfg_file = BASE / "config.json"
cfg = json.loads(_cfg_file.read_text(encoding="utf-8"))
# Liegt ffmpeg.exe neben der Anwendung, wird sie automatisch benutzt
_local_ffmpeg = BASE / "ffmpeg.exe"
if cfg.get("ffmpeg_path", "ffmpeg") == "ffmpeg" and _local_ffmpeg.exists():
    cfg["ffmpeg_path"] = str(_local_ffmpeg)

procs = {"stream": None, "record": None}
expected = {"stream": False, "record": False}
clients = set()
message = ""


def running(name):
    p = procs[name]
    return p is not None and p.poll() is None


def status():
    return json.dumps({
        "type": "status",
        "live": running("stream"),
        "recording": running("record"),
        "message": message,
    })


async def broadcast():
    if clients:
        websockets.broadcast(clients, status())


def build_cmd(output, mode):
    w, h = cfg["resolution"].split("x")
    audio = cfg.get("audio_device", "").strip()
    cmd = [cfg["ffmpeg_path"], "-y", "-f", "gdigrab",
           "-framerate", str(cfg["fps"]), "-i", "desktop"]
    if audio:
        cmd += ["-f", "dshow", "-i", f"audio={audio}"]
    cmd += ["-vf", f"scale={w}:{h}"]
    if cfg["encoder"] == "h264_nvenc":
        cmd += ["-c:v", "h264_nvenc", "-preset", "p4"]
    else:
        cmd += ["-c:v", "libx264", "-preset", "veryfast"]
    br = int(cfg["bitrate_kbps"])
    cmd += ["-b:v", f"{br}k", "-maxrate", f"{br}k", "-bufsize", f"{br * 2}k",
            "-pix_fmt", "yuv420p", "-g", str(int(cfg["fps"]) * 2)]
    if audio:
        cmd += ["-c:a", "aac", "-b:a", "160k"]
    if mode == "stream":
        cmd += ["-f", "flv", output]
    else:
        cmd += ["-movflags", "+faststart", output]
    return cmd


def start_proc(mode):
    if mode == "stream":
        key = cfg.get("twitch_stream_key", "")
        if not key or key == "DEIN_STREAM_KEY":
            raise RuntimeError("Stream-Key fehlt in config.json")
        out = f"{cfg['rtmp_url'].rstrip('/')}/{key}"
    else:
        folder = Path(cfg["record_folder"]).expanduser()
        folder.mkdir(parents=True, exist_ok=True)
        out = str(folder / f"minecraft_{time.strftime('%Y-%m-%d_%H-%M-%S')}.mp4")
    return subprocess.Popen(build_cmd(out, mode), stdin=subprocess.PIPE,
                            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def stop_proc(p):
    try:
        p.stdin.write(b"q")
        p.stdin.flush()
    except Exception:
        pass
    try:
        p.wait(timeout=15)
    except subprocess.TimeoutExpired:
        p.kill()


async def handle(cmd):
    global message
    message = ""
    try:
        for name, label in (("stream", "Stream"), ("record", "Aufnahme")):
            if cmd == f"start_{name}" and not running(name):
                procs[name] = start_proc(name)
                expected[name] = True
                message = f"{label} gestartet"
            elif cmd == f"stop_{name}" and running(name):
                expected[name] = False
                await asyncio.to_thread(stop_proc, procs[name])
                message = f"{label} beendet"
    except FileNotFoundError:
        message = "FFmpeg nicht gefunden (ffmpeg_path in config.json)"
    except RuntimeError as e:
        message = str(e)
    await broadcast()


async def handler(ws):
    clients.add(ws)
    try:
        await ws.send(status())
        async for raw in ws:
            try:
                cmd = json.loads(raw).get("cmd", "")
            except json.JSONDecodeError:
                continue
            await handle(cmd)
    finally:
        clients.discard(ws)


async def watcher():
    global message
    while True:
        await asyncio.sleep(1)
        for name in procs:
            if expected[name] and not running(name):
                expected[name] = False
                message = "FFmpeg beendet - Key/Audio/Pfad pruefen"
                await broadcast()


async def main():
    async with websockets.serve(handler, "127.0.0.1", 8765):
        print("Stream Studio laeuft auf ws://127.0.0.1:8765 - Minecraft kann sich verbinden.")
        await watcher()


if __name__ == "__main__":
    try:
        asyncio.run(main())
    except KeyboardInterrupt:
        pass
    finally:
        for n, p in procs.items():
            if running(n):
                stop_proc(p)
