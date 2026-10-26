import os, re, subprocess, sys, time, io
import xml.etree.ElementTree as ET
from PIL import Image

ADB = os.path.expandvars(r"%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe")
OUT = r"C:\Users\Tidop\AppData\Roaming\warp\Warp\data\worktrees\GasolinerasKMP\r8-auditoria\docs\designs\capturas-r8"


def adb(*a, binary=False):
    r = subprocess.run([ADB, *a], capture_output=True)
    return r.stdout if binary else r.stdout.decode("utf8", "replace")


def dump():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    xml = adb("shell", "cat", "/sdcard/ui.xml")
    return ET.fromstring(xml[xml.index("<"):])


def nodes(root):
    for n in root.iter("node"):
        b = re.findall(r"\d+", n.get("bounds", ""))
        if len(b) == 4:
            x1, y1, x2, y2 = map(int, b)
            yield n, (x1, y1, x2, y2)


def find(sub, exact=False):
    root = dump()
    for n, bb in nodes(root):
        t = (n.get("text") or "") + "|" + (n.get("content-desc") or "")
        hit = any((p == sub) if exact else (sub.lower() in p.lower()) for p in t.split("|") if p)
        if hit:
            return bb
    return None


def tap(sub, exact=False, wait=1.5):
    bb = find(sub, exact)
    if not bb:
        print("NOT FOUND", sub)
        return False
    adb("shell", "input", "tap", str((bb[0] + bb[2]) // 2), str((bb[1] + bb[3]) // 2))
    time.sleep(wait)
    return True


def shot(name):
    png = adb("exec-out", "screencap", "-p", binary=True)
    im = Image.open(io.BytesIO(png)).convert("RGB")
    im = im.resize((540, 1212)) if im.width == 1080 else im
    im.save(os.path.join(OUT, name + ".jpg"), quality=80)


def texts():
    root = dump()
    out = []
    for n, bb in nodes(root):
        t = (n.get("text") or "") or (n.get("content-desc") or "")
        if t:
            out.append(f"{bb} {t}")
    return "\n".join(out)


def back():
    adb("shell", "input", "keyevent", "4")
    time.sleep(1.2)


def swipe(x1, y1, x2, y2, ms=400):
    adb("shell", "input", "swipe", str(x1), str(y1), str(x2), str(y2), str(ms))
    time.sleep(1.2)
