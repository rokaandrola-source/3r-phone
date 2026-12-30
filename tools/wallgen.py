import numpy as np
from PIL import Image, ImageDraw, ImageFilter
W, H = 1080, 2400


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def sky(stops):
    ys = np.linspace(0, 1, H)
    out = np.zeros((H, W, 3), np.float32)
    for i in range(len(stops) - 1):
        p0, c0 = stops[i]
        p1, c1 = stops[i + 1]
        m = (ys >= p0) & (ys <= p1)
        t = ((ys[m] - p0) / max(p1 - p0, 1e-6))[:, None]
        for k in range(3):
            out[m, :, k] = (c0[k] + (c1[k] - c0[k]) * t)
    return out


def ridge(rng, points=257, rough=1.0):
    v = [rng.uniform(-1, 1), rng.uniform(-1, 1)]
    r = rough
    while len(v) < points:
        nv = []
        for i in range(len(v) - 1):
            nv.append(v[i])
            nv.append((v[i] + v[i + 1]) / 2 + rng.uniform(-1, 1) * r)
        nv.append(v[-1])
        v = nv
        r *= 0.52
    v = np.array(v)
    v -= v.min()
    v /= max(v.max(), 1e-6)
    return v


def layer(base, rng, top_y, amp, colour, blur, water_y=None, refl=0.0, rough=1.0):
    """One ridge, drawn onto a transparent sheet and laid over the sky."""
    sheet = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(sheet)
    v = ridge(rng, 257, rough)
    xs = np.linspace(-40, W + 40, len(v))
    pts = [(float(x), float(top_y + (1 - vv) * amp)) for x, vv in zip(xs, v)]
    d.polygon(pts + [(W + 40, H), (-40, H)], fill=colour + (255,))
    if water_y is not None and refl > 0:
        mirror = [(float(x), float(2 * water_y - y)) for x, y in pts]
        d.polygon(mirror + [(W + 40, water_y), (-40, water_y)], fill=colour + (int(255 * refl),))
    sheet = sheet.filter(ImageFilter.GaussianBlur(blur))
    base.alpha_composite(sheet)
    return base


def stars(img, rng, upto=0.55, n=170):
    d = ImageDraw.Draw(img)
    for _ in range(n):
        x = rng.uniform(0, W)
        y = rng.uniform(0, H * upto)
        s = rng.choice([1, 1, 1, 2])
        a = int(rng.uniform(40, 150))
        d.ellipse([x, y, x + s, y + s], fill=(255, 250, 235, a))
    return img


def fog(img, y, height, colour, strength):
    """A band of mist lying across the hills, the way the valley keeps the morning in it."""
    band = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(band)
    d.rectangle([-20, y, W + 20, y + height], fill=colour + (int(255 * strength),))
    img.alpha_composite(band.filter(ImageFilter.GaussianBlur(height * 0.55)))
    return img


def streaks(img, y0, y1, colour, n, rng):
    """The light lying on the water: soft, short, and never bright enough to read as a scratch."""
    sheet = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(sheet)
    for _ in range(n):
        yy = rng.uniform(y0, y0 + (y1 - y0) * 0.55)
        ln = rng.uniform(50, 260)
        x = rng.uniform(-40, W)
        a = int(rng.uniform(3, 11))
        d.line([x, yy, x + ln, yy], fill=colour + (a,), width=1)
    img.alpha_composite(sheet.filter(ImageFilter.GaussianBlur(1.4)))
    return img


def finish(img, name, rng):
    a = np.asarray(img.convert('RGB')).astype(np.float32)
    a += rng.normal(0, 2.0, a.shape).astype(np.float32)
    yy, xx = np.mgrid[0:H, 0:W]
    r = np.sqrt(((xx - W / 2) / (W / 2)) ** 2 + ((yy - H / 2) / (H / 2)) ** 2)
    a *= np.clip(1 - 0.16 * np.clip(r - 0.35, 0, None), 0, 1)[..., None]
    im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
    im.save('/downloads/wall-%s.jpg' % name, quality=93)
    im.save('/tmp/wall-%s.jpg' % name, quality=93)
    im.resize((300, 667), Image.LANCZOS).save('/downloads/_rev-%s.jpg' % name, quality=88)
    print('wall', name)


def build(name, sky_stops, mist, near, layers, water=None, starry=False, sun=None, seed=1,
          fogs=(), water_streaks=0):
    rng = np.random.default_rng(seed)
    img = Image.fromarray(np.clip(sky(sky_stops), 0, 255).astype(np.uint8)).convert('RGBA')
    if starry:
        img = stars(img, rng)
    if sun:
        sx, sy, sr, scol = sun
        disc = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        ImageDraw.Draw(disc).ellipse([sx - sr, sy - sr, sx + sr, sy + sr], fill=scol + (255,))
        img.alpha_composite(disc.filter(ImageFilter.GaussianBlur(sr * 0.22)))
    horizon = water if water is not None else H * 1.1
    for i, (top_y, amp, blur, rough) in enumerate(layers):
        t = i / max(len(layers) - 1, 1)
        colour = lerp(mist, near, t ** 0.85)
        img = layer(img, rng, top_y, amp, colour, blur, water_y=horizon if water else None,
                    refl=0.35 if water else 0.0, rough=rough)
    for (fy, fh, fstrength) in fogs:
        img = fog(img, fy, fh, mist, fstrength)
    if water:
        # the water itself: the sky pulled down and darkened, with the ridge's own reflection over it
        wtop = int(water)
        strip = img.crop((0, 0, W, H)).convert('RGBA')
        band = Image.new('RGBA', (W, H - wtop), (0, 0, 0, 0))
        mirror = strip.crop((0, 0, W, H - wtop)).transpose(Image.FLIP_TOP_BOTTOM)
        mirror = mirror.filter(ImageFilter.GaussianBlur(3))
        band.alpha_composite(mirror)
        img.alpha_composite(band, (0, wtop))
        veil = Image.new('RGBA', (W, H - wtop), tuple(int(c * 0.86) for c in near) + (120,))
        img.alpha_composite(veil, (0, wtop))
        if water_streaks:
            img = streaks(img, wtop + 20, H - 40, (238, 244, 244), water_streaks, rng)
        # the water darkens as it comes towards you, the way it does at dusk
        deep = Image.new('RGBA', (W, H - wtop), (0, 0, 0, 0))
        dd = ImageDraw.Draw(deep)
        for i in range(H - wtop):
            t = i / max(H - wtop - 1, 1)
            dd.line([0, i, W, i], fill=tuple(int(c * 0.55) for c in near) + (int(90 * t),))
        img.alpha_composite(deep, (0, wtop))
    finish(img, name, rng)


# 1 fjord dawn: cool blue, mist in the valley, water
build('1-fjord',
      [(0, (44, 62, 74)), (0.30, (92, 116, 126)), (0.52, (176, 190, 190)), (1, (206, 214, 210))],
      mist=(150, 168, 172), near=(30, 44, 52),
      layers=[(980, 260, 16, 1.0), (1180, 300, 10, 0.9), (1330, 280, 5, 0.8)],
      water=1450, seed=11, fogs=((1150, 260, 0.55), (1300, 200, 0.35)), water_streaks=120)

# 2 sage valley: green mist over soft hills
build('2-sage',
      [(0, (108, 144, 134)), (0.34, (152, 180, 168)), (0.62, (214, 224, 214)), (1, (238, 240, 234))],
      mist=(206, 218, 208), near=(62, 92, 82),
      layers=[(1120, 240, 18, 1.0), (1330, 300, 11, 0.9), (1560, 340, 6, 0.85)],
      seed=22, fogs=((1240, 300, 0.55), (1420, 240, 0.4)))

# 3 sand dunes: warm, dune curves, no water
build('3-dune',
      [(0, (198, 178, 150)), (0.36, (228, 214, 190)), (0.62, (238, 226, 204)), (1, (214, 186, 150))],
      mist=(232, 216, 190), near=(150, 112, 80),
      layers=[(1250, 170, 22, 0.55), (1470, 220, 14, 0.5), (1700, 260, 8, 0.45)],
      seed=33, fogs=((1330, 220, 0.35),))

# 4 night gold: dark navy, a low gold glow, stars
build('4-night',
      [(0, (10, 16, 28)), (0.34, (16, 26, 42)), (0.56, (34, 42, 54)), (0.62, (58, 52, 46)), (1, (16, 18, 24))],
      mist=(52, 50, 46), near=(8, 10, 16),
      layers=[(1120, 220, 14, 1.0), (1300, 260, 8, 0.9), (1500, 300, 4, 0.85)],
      starry=True, sun=(W * 0.5, 1180, 240, (196, 158, 92)), seed=44, fogs=((1230, 200, 0.3),))

# 5 stone hills: grey-green, layered ridges in mist
build('5-stone',
      [(0, (104, 118, 112)), (0.32, (146, 160, 152)), (0.58, (196, 204, 196)), (1, (176, 188, 178))],
      mist=(196, 206, 198), near=(54, 68, 62),
      layers=[(1080, 230, 16, 1.0), (1260, 290, 10, 0.9), (1450, 330, 5, 0.85), (1660, 300, 3, 0.8)],
      seed=55, fogs=((1180, 240, 0.5), (1400, 220, 0.35)))

# 6 dusk rose: rose to cream, a pale sun, one ridge and water
build('6-dusk',
      [(0, (128, 100, 104)), (0.30, (176, 140, 134)), (0.55, (222, 198, 184)), (1, (244, 234, 222))],
      mist=(232, 214, 202), near=(96, 72, 76),
      layers=[(1180, 220, 12, 1.0), (1360, 240, 6, 0.9)],
      water=1500, sun=(W * 0.62, 1290, 150, (255, 246, 230)), seed=66,
      fogs=((1300, 200, 0.3),), water_streaks=100)
