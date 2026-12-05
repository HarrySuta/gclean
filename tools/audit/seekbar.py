# -*- coding: utf-8 -*-
"""测截图里进度条（橙色）的填充比例。
用法: py -3.12 tools/audit/seekbar.py <png>...
在底部区域找橙/红色像素横条，输出填充比例 0~1。
"""
import struct
import sys
import io
import zlib

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")


def read_png(path):
    data = open(path, "rb").read()
    assert data[:8] == b"\x89PNG\r\n\x1a\n", "not png"
    pos = 8
    w = h = ctype = None
    idat = b""
    while pos < len(data):
        ln = struct.unpack(">I", data[pos:pos + 4])[0]
        typ = data[pos + 4:pos + 8]
        chunk = data[pos + 8:pos + 8 + ln]
        if typ == b"IHDR":
            w, h, bit, ctype = struct.unpack(">IIBB", chunk[:10])
            assert bit == 8 and ctype in (2, 6), "unsupported png"
        elif typ == b"IDAT":
            idat += chunk
        pos += 12 + ln
    raw = zlib.decompress(idat)
    bpp = 4 if ctype == 6 else 3
    stride = w * bpp
    out = bytearray(h * stride)
    prev = bytearray(stride)
    p = 0
    for y in range(h):
        f = raw[p]
        p += 1
        line = bytearray(raw[p:p + stride])
        p += stride
        if f == 1:
            for i in range(bpp, stride):
                line[i] = (line[i] + line[i - bpp]) & 0xFF
        elif f == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 0xFF
        elif f == 3:
            for i in range(stride):
                a = line[i - bpp] if i >= bpp else 0
                line[i] = (line[i] + ((a + prev[i]) >> 1)) & 0xFF
        elif f == 4:
            for i in range(stride):
                a = line[i - bpp] if i >= bpp else 0
                b = prev[i]
                c = prev[i - bpp] if i >= bpp else 0
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pr) & 0xFF
        out[y * stride:(y + 1) * stride] = line
        prev = line
    return w, h, bpp, bytes(out)


def measure(path):
    w, h, bpp, px = read_png(path)
    rows = []
    for y in range(int(h * 0.80), int(h * 0.95)):
        filled = 0
        total = 0
        for x in range(int(w * 0.03), int(w * 0.97)):
            i = (y * w + x) * bpp
            r, g, b = px[i], px[i + 1], px[i + 2]
            is_orange = r > 170 and 30 < g < 190 and b < 150 and (r - b) > 60
            is_gray = abs(r - g) < 30 and abs(g - b) < 30 and 70 < r < 210
            if is_orange:
                filled += 1
                total += 1
            elif is_gray:
                total += 1
        if filled > 20:
            rows.append((filled, y, total))
    rows.sort(reverse=True)
    shown = 0
    for filled, y, total in rows:
        ratio = filled / total if total else 0
        if 0.02 < ratio < 0.98 and shown < 8:
            print("  row=%d orange=%d track=%d ratio=%.3f" % (y, filled, total, ratio))
            shown += 1
    part = [(f, y, t) for f, y, t in rows if t and 0.02 < f / t < 0.98]
    if part:
        best = part[0]
        print("file=%s partial orange=%d @row=%d ratio=%.4f"
              % (path.split("\\")[-1], best[0], best[1], best[0] / best[2]))
    else:
        print("file=%s no-partial-row" % path.split("\\")[-1])


if __name__ == "__main__":
    for p in sys.argv[1:]:
        measure(p)
