package com.example.data.remote

/**
 * Ready-to-run Python companion server for Windows, macOS, and Linux laptops.
 * Users can copy or share this directly from the Connect screen inside KeyLink PC.
 */
object CompanionScript {
    const val DEFAULT_PORT = 5055

    val PYTHON_SCRIPT: String = """
# KeyLink PC Companion Server (Wi-Fi Mode)
# Install once:  pip install pyautogui
# Run on laptop: python keylink_pc_server.py

import json
import socket
import pyautogui

pyautogui.FAILSAFE = False
HOST = "0.0.0.0"
PORT = $DEFAULT_PORT

KEY_MAP = {
    "esc": "escape", "backspace": "backspace", "enter": "enter",
    "tab": "tab", "space": "space", "capslock": "capslock",
    "printscreen": "printscreen", "insert": "insert", "delete": "delete",
    "home": "home", "end": "end", "pageup": "pageup", "pagedown": "pagedown",
    "up": "up", "down": "down", "left": "left", "right": "right",
    "vol_up": "volumeup", "vol_down": "volumedown", "mute": "volumemute",
    "prev": "prevtrack", "play_pause": "playpause", "next": "nexttrack",
}

MOD_MAP = {"ctrl": "ctrl", "alt": "alt", "shift": "shift", "win": "win"}

def get_local_ip():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        return s.getsockname()[0]
    except Exception:
        return "127.0.0.1"
    finally:
        s.close()

def handle_event(evt):
    kind = evt.get("t")
    if kind == "move":
        pyautogui.moveRel(int(evt.get("dx", 0)), int(evt.get("dy", 0)))
    elif kind == "click":
        pyautogui.click(button=evt.get("b", "left"))
    elif kind == "scroll":
        pyautogui.scroll(int(evt.get("dy", 0)) * 40)
    elif kind == "text":
        pyautogui.write(str(evt.get("v", "")), interval=0.01)
    elif kind == "media":
        k = KEY_MAP.get(evt.get("k", ""))
        if k:
            pyautogui.press(k)
    elif kind == "key":
        raw_k = str(evt.get("k", "")).lower()
        key = KEY_MAP.get(raw_k, raw_k)
        mods = [MOD_MAP[m] for m in evt.get("m", []) if m in MOD_MAP]
        if mods:
            pyautogui.hotkey(*mods, key)
        else:
            pyautogui.press(key)

def main():
    ip = get_local_ip()
    print(f"KeyLink PC Server listening on {ip}:{PORT}")
    srv = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    srv.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    srv.bind((HOST, PORT))
    srv.listen(1)
    while True:
        conn, addr = srv.accept()
        print("Connected:", addr)
        buf = ""
        with conn:
            while True:
                data = conn.recv(4096)
                if not data:
                    break
                buf += data.decode("utf-8", errors="ignore")
                while "\n" in buf:
                    line, buf = buf.split("\n", 1)
                    if line.strip():
                        try:
                            handle_event(json.loads(line))
                        except Exception as err:
                            print("Event error:", err)
        print("Disconnected:", addr)

if __name__ == "__main__":
    main()
""".trimIndent()
}
