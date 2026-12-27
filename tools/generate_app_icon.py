from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(r"D:\Yifangtimetable")
RES = ROOT / "app" / "src" / "main" / "res"
OUT = ROOT / "screenshots"

BLUE_TOP = (61, 123, 255)
BLUE_BOTTOM = (31, 78, 214)
HEADER = (30, 78, 216)
CELL = (217, 230, 255)
GREEN = (31, 157, 107)
WHITE = (255, 255, 255)


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def make_icon(size, shape="rounded"):
    ss = 4
    w = size * ss
    u = w / 108.0

    # vertical gradient background
    grad = Image.new("RGBA", (w, w))
    px = grad.load()
    for y in range(w):
        c = lerp(BLUE_TOP, BLUE_BOTTOM, y / max(1, w - 1))
        for x in range(w):
            px[x, y] = c + (255,)

    if shape == "circle":
        mask = Image.new("L", (w, w), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, w - 1, w - 1), fill=255)
    else:
        mask = Image.new("L", (w, w), 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, w - 1), radius=24 * u, fill=255)
    grad.putalpha(mask)

    d = ImageDraw.Draw(grad)

    def rr(x0, y0, x1, y1, r, fill):
        d.rounded_rectangle((x0 * u, y0 * u, x1 * u, y1 * u), radius=r * u, fill=fill)

    # calendar sheet
    rr(31, 30, 77, 78, 7, WHITE)
    # blue header band
    d.rounded_rectangle((31 * u, 30 * u, 77 * u, 51 * u), radius=7 * u, fill=HEADER)
    d.rectangle((31 * u, 44 * u, 77 * u, 45 * u), fill=HEADER)
    # binder rings
    rr(41.5, 25.5, 45, 36.5, 1.75, WHITE)
    rr(63, 25.5, 66.5, 36.5, 1.75, WHITE)
    # 2x2 schedule cells
    rr(38, 49, 52, 60, 2, CELL)
    rr(56, 49, 70, 60, 2, CELL)
    rr(38, 64, 52, 75, 2, CELL)
    rr(56, 64, 70, 75, 2, GREEN)
    # check mark in green cell
    pts = [(59.6 * u, 69.8 * u), (61.9 * u, 72.1 * u), (66.1 * u, 67.4 * u)]
    d.line(pts, fill=WHITE, width=round(2.2 * u), joint="curve")
    for x, y in (pts[0], pts[-1]):
        r = 1.1 * u
        d.ellipse((x - r, y - r, x + r, y + r), fill=WHITE)

    return grad.resize((size, size), Image.Resampling.LANCZOS)


# legacy mipmaps
DENSITIES = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}
for density, size in DENSITIES.items():
    folder = RES / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    make_icon(size, "rounded").save(folder / "ic_launcher.png")
    make_icon(size, "circle").save(folder / "ic_launcher_round.png")

# preview for submission form
OUT.mkdir(parents=True, exist_ok=True)
make_icon(512, "rounded").save(OUT / "yifang_icon_512.png")
make_icon(1024, "rounded").save(OUT / "yifang_icon_1024.png")
print("icon assets generated")