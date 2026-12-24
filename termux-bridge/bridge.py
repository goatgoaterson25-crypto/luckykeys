#!/usr/bin/env python3
# MechPhone Matrix Termux companion bridge
# Binds localhost ONLY. Token required. Explicit commands only.
import os, json, secrets, signal, subprocess, threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

HOME = Path.home()
STATE_DIR = HOME / ".mechphone"
STATE_DIR.mkdir(exist_ok=True)
TOKEN_FILE = STATE_DIR / "token"
if TOKEN_FILE.exists():
    TOKEN = TOKEN_FILE.read_text().strip()
else:
    TOKEN = secrets.token_hex(16)
    TOKEN_FILE.write_text(TOKEN)
    try: os.chmod(TOKEN_FILE, 0o600)
    except Exception: pass

cwd = str(HOME)
current = None
lock = threading.Lock()

def expand(p):
    return os.path.expanduser(p) if p else str(HOME)

class H(BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def send_json(self, code, obj):
        body = json.dumps(obj).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers(); self.wfile.write(body)
    def auth(self):
        return secrets.compare_digest(self.headers.get("X-Mech-Token",""), TOKEN)
    def do_GET(self):
        if self.path == "/health":
            return self.send_json(200, {"ok": True, "cwd": cwd})
        return self.send_json(404, {"error":"not found"})
    def do_POST(self):
        global cwd, current
        if not self.auth():
            return self.send_json(401, {"error":"bad token","stdout":"","stderr":"unauthorized","exit":401,"cwd":cwd})
        length = int(self.headers.get("Content-Length","0"))
        data = json.loads(self.rfile.read(length) or b"{}")
        if self.path == "/interrupt":
            with lock:
                if current and current.poll() is None:
                    try: os.killpg(current.pid, signal.SIGTERM)
                    except Exception: current.terminate()
            return self.send_json(200, {"ok":True,"cwd":cwd})
        if self.path != "/exec":
            return self.send_json(404, {"error":"not found"})
        cmd = (data.get("cmd") or "").strip()
        try: timeout = max(5, min(300, int(data.get("timeout") or 30)))
        except Exception: timeout = 30
        req_cwd = expand(data.get("cwd") or cwd)
        if os.path.isdir(req_cwd):
            cwd = req_cwd
        if not cmd:
            return self.send_json(400, {"stdout":"","stderr":"empty command","exit":400,"cwd":cwd})
        # Persistent cwd for plain cd
        if cmd == "cd" or cmd.startswith("cd ") and not any(op in cmd for op in ("&&", "||", ";", "|", "\n", "\r")):
            target = expand(cmd[2:].strip() or "~")
            if not os.path.isabs(target):
                target = os.path.normpath(os.path.join(cwd, target))
            if os.path.isdir(target):
                cwd = target
                return self.send_json(200, {"stdout":"","stderr":"","exit":0,"cwd":cwd})
            return self.send_json(200, {"stdout":"","stderr":f"cd: no such directory: {target}\n","exit":1,"cwd":cwd})
        shell = "/data/data/com.termux/files/usr/bin/bash"
        if not os.path.exists(shell): shell = "/bin/sh"
        try:
            with lock:
                current = subprocess.Popen(cmd, shell=True, executable=shell, cwd=cwd,
                    stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True,
                    env={**os.environ, "HOME": str(HOME)}, start_new_session=True)
            out, err = current.communicate(timeout=timeout)
            code = current.returncode
        except subprocess.TimeoutExpired:
            os.killpg(current.pid, signal.SIGKILL); out, err = current.communicate()
            return self.send_json(200, {"stdout":out,"stderr":err+f"\n[timeout {timeout}s]","exit":124,"cwd":cwd})
        finally:
            with lock: current = None
        return self.send_json(200, {"stdout":out,"stderr":err,"exit":code,"cwd":cwd})

if __name__ == "__main__":
    print("MechPhone bridge on http://127.0.0.1:47832")
    print("Token (paste into Macro Studio):", TOKEN)
    print("Working directory:", cwd)
    ThreadingHTTPServer(("127.0.0.1", 47832), H).serve_forever()
