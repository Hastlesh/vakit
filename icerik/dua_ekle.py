# -*- coding: utf-8 -*-
"""Kur'an'daki dua ayetlerini dualar.json'a ekler.
Arapça: Tanzil Simple (DEĞİŞTİRİLMEDEN), anlam: Diyanet meali — ikisi de kaynak/ dosyalarından birebir alınır.
Okunuş boş bırakılır (yanlış okunuş vermemek için); uygulama boşsa "Okunuşu" başlığını göstermez.
Aynı adla bir dua zaten varsa tekrar eklenmez. Çalıştır: python -I dua_ekle.py
"""
import json, os

KOK = os.path.dirname(os.path.abspath(__file__))
DUALAR = os.path.join(KOK, "..", "composeApp", "src", "commonMain", "composeResources", "files", "dualar.json")
SURELER = os.path.join(KOK, "..", "composeApp", "src", "commonMain", "composeResources", "files", "kuran", "sureler.json")

def oku(ad):
    d = {}
    with open(os.path.join(KOK, "kaynak", ad), encoding="utf-8") as f:
        for satir in f:
            p = satir.rstrip("\n").split("|", 2)
            if len(p) == 3 and p[0].isdigit():
                d[(int(p[0]), int(p[1]))] = p[2].strip()
    return d

AR, TR = oku("tanzil_simple.txt"), oku("tr_diyanet.txt")
SURE_AD = {s["n"]: s["ad"] for s in json.load(open(SURELER, encoding="utf-8"))}

# (ad, kategori, sure, [ayetler])
YENI = [
    ("Kabul Duası (Hz. İbrâhîm)", "Kur'an'dan", 2, [127, 128]),
    ("Sabır ve Zafer Duası", "Kur'an'dan", 2, [250]),
    ("Kalplerin Sebatı İçin", "Kur'an'dan", 3, [8]),
    ("Bağışlanma Duası (Âl-i İmrân 16)", "Kur'an'dan", 3, [16]),
    ("Hayırlı Evlat Duası (Hz. Zekeriyyâ)", "Kur'an'dan", 3, [38]),
    ("Günahların Bağışlanması İçin", "Kur'an'dan", 3, [147]),
    ("Akıl Sahiplerinin Duası", "Kur'an'dan", 3, [193, 194]),
    ("Tövbe Duası (Hz. Âdem)", "Kur'an'dan", 7, [23]),
    ("Müslüman Olarak Ölmek İçin", "Kur'an'dan", 7, [126]),
    ("Zalimlerden Korunmak İçin", "Kur'an'dan", 10, [85, 86]),
    ("Namaz ve Aile İçin (Hz. İbrâhîm)", "Kur'an'dan", 14, [40]),
    ("Anne Baba İçin Dua", "Kur'an'dan", 17, [24]),
    ("Doğruluk Üzere Girip Çıkmak İçin", "Kur'an'dan", 17, [80]),
    ("Rahmet ve Doğru Yol İçin (Ashâb-ı Kehf)", "Kur'an'dan", 18, [10]),
    ("Gönül Ferahlığı Duası (Hz. Mûsâ)", "Kur'an'dan", 20, [25, 26, 27, 28]),
    ("İlim Duası", "Kur'an'dan", 20, [114]),
    ("Şifa Duası (Hz. Eyyûb)", "Kur'an'dan", 21, [83]),
    ("Sıkıntıdan Kurtuluş Duası (Hz. Yûnus)", "Kur'an'dan", 21, [87]),
    ("Yalnız Bırakma Duası (Hz. Zekeriyyâ)", "Kur'an'dan", 21, [89]),
    ("Şeytandan Korunma Duası", "Kur'an'dan", 23, [97, 98]),
    ("Bağışlanma ve Merhamet Duası", "Kur'an'dan", 23, [118]),
    ("Eş ve Çocuklar İçin Dua", "Kur'an'dan", 25, [74]),
    ("Şükür Duası (Hz. Süleymân)", "Kur'an'dan", 27, [19]),
    ("Rızık Duası (Hz. Mûsâ)", "Kur'an'dan", 28, [24]),
    ("Şükür ve Salih Evlat Duası", "Kur'an'dan", 46, [15]),
    ("Mümin Kardeşler İçin Dua", "Kur'an'dan", 59, [10]),
    ("Nurun Tamamlanması Duası", "Kur'an'dan", 66, [8]),
    ("Anne Baba ve Müminler İçin (Hz. Nûh)", "Kur'an'dan", 71, [28]),
    ("Kalbin Arınması İçin (Hz. İbrâhîm)", "Kur'an'dan", 26, [83, 84, 85]),
    ("Hesap Günü Duası (Hz. İbrâhîm)", "Kur'an'dan", 14, [41]),
]

dualar = json.load(open(DUALAR, encoding="utf-8"))
var = {d["ad"] for d in dualar}
eklenen = 0
for ad, kat, s, ayetler in YENI:
    if ad in var:
        continue
    ar = " ".join(AR[(s, a)] for a in ayetler)
    tr = " ".join(TR[(s, a)] for a in ayetler)
    yer = f"{ayetler[0]}" if len(ayetler) == 1 else f"{ayetler[0]}-{ayetler[-1]}"
    dualar.append({"ad": ad, "kat": kat, "ar": ar, "okunus": "", "anlam": tr,
                   "kaynak": f"Kur'an, {SURE_AD[s]} {yer} (Arapça: Tanzil, meal: Diyanet İşleri)", "sure": s, "ayet": ayetler[0]})
    eklenen += 1

json.dump(dualar, open(DUALAR, "w", encoding="utf-8"), ensure_ascii=False, indent=0)
print("eklenen:", eklenen, "toplam:", len(dualar))
