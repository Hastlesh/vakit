"""Play Store görselleri: tanıtım görseli (1024x500) + telefon ekran görüntüleri (en fazla 2:1 oran).
Kullanım: python play_gorselleri.py <simülatör_ekranları_klasörü>
Çıktı: ../magaza/play/
"""
import glob, os, sys
from PIL import Image, ImageDraw, ImageFont

KOK = os.path.dirname(os.path.abspath(__file__))
CIKTI = os.path.join(KOK, "..", "magaza", "play")
os.makedirs(CIKTI, exist_ok=True)
FONT = "C:/Windows/Fonts/"


def yazi_tipi(ad, boy):
    for f in (ad, "segoeuib.ttf", "arialbd.ttf"):
        try:
            return ImageFont.truetype(FONT + f, boy)
        except OSError:
            pass
    return ImageFont.load_default()


# 1) Tanıtım görseli: zümrüt degrade, solda simge, sağda başlık
W, H = 1024, 500
g = Image.new("RGB", (W, H))
p = g.load()
for x in range(W):
    for y in range(H):
        t = (x / W) * 0.7 + (y / H) * 0.3
        p[x, y] = (int(14 + (7 - 14) * t), int(107 + (51 - 107) * t), int(87 + (42 - 87) * t))
ikon = Image.open(os.path.join(KOK, "ikon-512.png")).convert("RGBA").resize((300, 300), Image.LANCZOS)
maske = Image.new("L", (300, 300), 0)
ImageDraw.Draw(maske).rounded_rectangle((0, 0, 299, 299), 66, fill=255)
g.paste(ikon, (80, 100), maske)
d = ImageDraw.Draw(g)
d.text((430, 130), "Vakit", font=yazi_tipi("segoeuib.ttf", 112), fill=(255, 255, 255))
d.text((436, 272), "Namaz vakitleri · Ezan bildirimi", font=yazi_tipi("segoeui.ttf", 36), fill=(233, 217, 166))
d.text((436, 322), "İmsakiye · Kıble · Tesbih · Esmâ", font=yazi_tipi("segoeui.ttf", 36), fill=(233, 217, 166))
g.save(os.path.join(CIKTI, "tanitim_1024x500.png"))

# 2) Ekran görüntüleri: 1320x2868 → üst durum çubuğu ve alt çizgi kırpılır → 1320x2640 (tam 2:1)
for f in sorted(glob.glob(os.path.join(sys.argv[1], "**", "*.png"), recursive=True)):
    im = Image.open(f).convert("RGB")
    ust = 180
    alt = im.height - (im.height - ust - im.width * 2)
    im.crop((0, ust, im.width, ust + im.width * 2)).save(os.path.join(CIKTI, os.path.basename(f)))
print(sorted(os.listdir(CIKTI)))
