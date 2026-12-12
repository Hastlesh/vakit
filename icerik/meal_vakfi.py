"""Kur'an sûre dosyalarındaki meali Diyanet Vakfı mealine çevirir (2026-12-12).
Sebep: meal sesi AlQuran Cloud 'tr.vakfi-audio' hazır kaydı — ekranda yazan ile okunan aynı olsun.
Kaynak: kaynak/tr_vakfi.txt (Tanzil.net, tr.vakfi; ticari olmayan kullanım). Dualar dokunulmaz (Diyanet İşleri kalır).
"""
import json, os

K = os.path.dirname(os.path.abspath(__file__))
KURAN = os.path.join(K, "..", "composeApp", "src", "commonMain", "composeResources", "files", "kuran")

meal, telif = {}, []
for satir in open(os.path.join(K, "kaynak", "tr_vakfi.txt"), encoding="utf-8"):
    satir = satir.rstrip("\n")
    if satir.startswith("#"):
        telif.append(satir); continue
    p = satir.split("|", 2)
    if len(p) == 3 and p[0].isdigit():
        meal[(int(p[0]), int(p[1]))] = p[2].strip()
assert len(meal) == 6236, len(meal)

for s in range(1, 115):
    yol = os.path.join(KURAN, f"{s:03d}.json")
    v = json.load(open(yol, encoding="utf-8"))
    for i, ayet in enumerate(v["a"], 1):
        ayet[1] = meal[(s, i)]
    with open(yol, "w", encoding="utf-8") as f:
        json.dump(v, f, ensure_ascii=False, separators=(",", ":"))

lis = os.path.join(KURAN, "LISANS.txt")
eski = open(lis, encoding="utf-8").read()
bas = eski.index("#  Quran Translation")
bas = eski.rfind("\n", 0, eski.rfind("# ----", 0, bas)) + 1
with open(lis, "w", encoding="utf-8") as f:
    f.write(eski[:bas] + "\n".join(telif).strip() + "\n")
print("tamam:", len(meal), "ayet")
