# -*- coding: utf-8 -*-
"""Vakit — Kur'an-ı Kerim ve Dualar verisini hazırlar → composeApp/src/commonMain/composeResources/files/

Kaynaklar (icerik/kaynak/):
  tanzil_simple.txt : Tanzil Quran Text (Simple, v1.1) — CC BY 3.0; metin DEĞİŞTİRİLEMEZ, kaynak + tanzil.net bağlantısı zorunlu.
  tr_diyanet.txt    : Diyanet İşleri meali (Tanzil.net üzerinden) — YALNIZ TİCARİ OLMAYAN kullanım.
                      → Vakit ücretsiz ve REKLAMSIZ kaldıkça kullanılabilir. Reklam/ücret eklenirse meal çıkarılmalı ya da izin alınmalı.
Çıktı:
  files/kuran/sureler.json : [{"n":1,"ad":"Fâtiha","ayet":7}, ...]
  files/kuran/NNN.json     : {"n":1,"a":[["arapça","meal"], ...]}   (ayet sırasıyla)
  files/kuran/LISANS.txt   : Tanzil telif bloğu + meal kaynağı (Tanzil şartı: telif notu kopyalarla birlikte bulunmalı)
  files/dualar.json        : dualar (Kur'an'dan olanların Arapçası ve meali yukarıdaki veriden alınır)
Kullanım: python -I icerik/kuran_hazirla.py
"""
import json, os, sys

KOK = os.path.dirname(os.path.abspath(__file__))
CIKTI = os.path.join(os.path.dirname(KOK), "composeApp", "src", "commonMain", "composeResources", "files")

SURE_ADLARI = [
    "Fâtiha", "Bakara", "Âl-i İmrân", "Nisâ", "Mâide", "En'âm", "A'râf", "Enfâl", "Tevbe", "Yûnus",
    "Hûd", "Yûsuf", "Ra'd", "İbrâhîm", "Hicr", "Nahl", "İsrâ", "Kehf", "Meryem", "Tâhâ",
    "Enbiyâ", "Hac", "Mü'minûn", "Nûr", "Furkân", "Şuarâ", "Neml", "Kasas", "Ankebût", "Rûm",
    "Lokmân", "Secde", "Ahzâb", "Sebe'", "Fâtır", "Yâsîn", "Sâffât", "Sâd", "Zümer", "Mü'min",
    "Fussilet", "Şûrâ", "Zuhruf", "Duhân", "Câsiye", "Ahkâf", "Muhammed", "Fetih", "Hucurât", "Kâf",
    "Zâriyât", "Tûr", "Necm", "Kamer", "Rahmân", "Vâkıa", "Hadîd", "Mücâdele", "Haşr", "Mümtehine",
    "Saf", "Cuma", "Münâfikûn", "Teğâbün", "Talâk", "Tahrîm", "Mülk", "Kalem", "Hâkka", "Meâric",
    "Nûh", "Cin", "Müzzemmil", "Müddessir", "Kıyâme", "İnsân", "Mürselât", "Nebe'", "Nâziât", "Abese",
    "Tekvîr", "İnfitâr", "Mutaffifîn", "İnşikâk", "Bürûc", "Târık", "A'lâ", "Gâşiye", "Fecr", "Beled",
    "Şems", "Leyl", "Duhâ", "İnşirâh", "Tîn", "Alak", "Kadr", "Beyyine", "Zilzâl", "Âdiyât",
    "Kâria", "Tekâsür", "Asr", "Hümeze", "Fîl", "Kureyş", "Mâûn", "Kevser", "Kâfirûn", "Nasr",
    "Tebbet", "İhlâs", "Felak", "Nâs",
]

# Kur'an'dan dualar: Arapça + meal veriden gelir (ayetler: [(sure, ilk, son), ...]); okunuşu biz yazdık.
KURAN_DUALAR = [
    {"ad": "Fâtiha Sûresi", "kat": "Namaz", "ayetler": [(1, 1, 7)],
     "okunus": "Bismillâhirrahmânirrahîm. Elhamdü lillâhi rabbil'âlemîn. Errahmânirrahîm. Mâliki yevmiddîn. İyyâke na'büdü ve iyyâke neste'în. İhdinessırâtal müstakîm. Sırâtallezîne en'amte aleyhim ğayril mağdûbi aleyhim ve leddâllîn."},
    {"ad": "Âyetü'l-Kürsî", "kat": "Kur'an'dan", "ayetler": [(2, 255, 255)],
     "okunus": "Allâhü lâ ilâhe illâ hüvel hayyül kayyûm. Lâ te'huzühû sinetün ve lâ nevm. Lehû mâ fissemâvâti ve mâ fil'ard. Menzellezî yeşfeu indehû illâ bi'iznih. Ya'lemü mâ beyne eydîhim ve mâ halfehüm. Ve lâ yuhîtûne bi şey'in min ilmihî illâ bimâ şâ'. Vesia kürsiyyühüssemâvâti vel'ard. Ve lâ yeûdühû hıfzuhümâ ve hüvel aliyyül azîm."},
    {"ad": "Âmenerrasûlü", "kat": "Kur'an'dan", "ayetler": [(2, 285, 286)],
     "okunus": "Âmenerrasûlü bimâ ünzile ileyhi min rabbihî vel mü'minûn. Küllün âmene billâhi ve melâiketihî ve kütübihî ve rusülih. Lâ nüferriku beyne ehadin min rusülih. Ve kâlû semi'nâ ve eta'nâ ğufrâneke rabbenâ ve ileykel masîr. Lâ yükellifullâhü nefsen illâ vüs'ahâ. Lehâ mâ kesebet ve aleyhâ mektesebet. Rabbenâ lâ tüâhiznâ in nesînâ ev ahta'nâ. Rabbenâ ve lâ tahmil aleynâ isran kemâ hameltehû alellezîne min kablinâ. Rabbenâ ve lâ tühammilnâ mâ lâ tâkate lenâ bih. Va'fü annâ, vağfir lenâ, verhamnâ, ente mevlânâ fensurnâ alel kavmil kâfirîn."},
    {"ad": "Rabbenâ Duaları (namazda)", "kat": "Namaz", "ayetler": [(2, 201, 201), (14, 41, 41)],
     "okunus": "Rabbenâ âtinâ fiddünyâ haseneten ve fil âhireti haseneten ve kınâ azâbennâr. Rabbenağfirlî ve li vâlideyye ve lil mü'minîne yevme yekûmül hisâb."},
    {"ad": "İhlâs Sûresi", "kat": "Kur'an'dan", "ayetler": [(112, 1, 4)],
     "okunus": "Kul hüvallâhü ehad. Allâhüssamed. Lem yelid ve lem yûled. Ve lem yekün lehû küfüven ehad."},
    {"ad": "Felak Sûresi", "kat": "Kur'an'dan", "ayetler": [(113, 1, 5)],
     "okunus": "Kul eûzü birabbil felak. Min şerri mâ halak. Ve min şerri ğâsikın izâ vekab. Ve min şerrin neffâsâti fil ukad. Ve min şerri hâsidin izâ hased."},
    {"ad": "Nâs Sûresi", "kat": "Kur'an'dan", "ayetler": [(114, 1, 6)],
     "okunus": "Kul eûzü birabbinnâs. Melikinnâs. İlâhinnâs. Min şerril vesvâsil hannâs. Ellezî yüvesvisü fî sudûrinnâs. Minel cinneti vennâs."},
    {"ad": "Yolculuk Duası", "kat": "Günlük", "ayetler": [(43, 13, 14)],
     "okunus": "...Sübhânellezî sehhara lenâ hâzâ ve mâ künnâ lehû mukrinîn. Ve innâ ilâ rabbinâ lemünkalibûn."},
]

# Hadislerde geçen dualar: Arapça, okunuş ve anlam (anlam bizim sade Türkçe ifademiz)
HADIS_DUALAR = [
    {"ad": "Sübhâneke", "kat": "Namaz",
     "ar": "سُبْحَانَكَ اللّٰهُمَّ وَبِحَمْدِكَ وَتَبَارَكَ اسْمُكَ وَتَعَالٰى جَدُّكَ وَجَلَّ ثَنَاؤُكَ وَلَا اِلٰهَ غَيْرُكَ",
     "okunus": "Sübhânekellâhümme ve bi hamdik ve tebârekesmük ve teâlâ ceddük ve celle senâük ve lâ ilâhe ğayrük.",
     "anlam": "Allah'ım! Seni her türlü eksiklikten uzak tutar, seni hamd ile anarım. Adın mübarektir, şanın yücedir, övgün büyüktür. Senden başka ilah yoktur.",
     "kaynak": "Ebû Dâvûd, Tirmizî"},
    {"ad": "Ettehiyyâtü", "kat": "Namaz",
     "ar": "اَلتَّحِيَّاتُ لِلّٰهِ وَالصَّلَوَاتُ وَالطَّيِّبَاتُ اَلسَّلَامُ عَلَيْكَ اَيُّهَا النَّبِيُّ وَرَحْمَةُ اللّٰهِ وَبَرَكَاتُهُ اَلسَّلَامُ عَلَيْنَا وَعَلٰى عِبَادِ اللّٰهِ الصَّالِحِينَ اَشْهَدُ اَنْ لَا اِلٰهَ اِلَّا اللّٰهُ وَاَشْهَدُ اَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ",
     "okunus": "Ettehiyyâtü lillâhi vessalevâtü vettayyibât. Esselâmü aleyke eyyühen-nebiyyü ve rahmetullâhi ve berekâtüh. Esselâmü aleynâ ve alâ ibâdillâhis-sâlihîn. Eşhedü en lâ ilâhe illallâh ve eşhedü enne Muhammeden abdühû ve rasûlüh.",
     "anlam": "Bütün selamlar, dualar ve güzel sözler Allah'a aittir. Ey Peygamber! Selam, Allah'ın rahmeti ve bereketi senin üzerine olsun. Selam bizim ve Allah'ın salih kullarının üzerine olsun. Şahitlik ederim ki Allah'tan başka ilah yoktur ve yine şahitlik ederim ki Muhammed O'nun kulu ve elçisidir.",
     "kaynak": "Buhârî, Müslim"},
    {"ad": "Allâhümme Salli", "kat": "Namaz",
     "ar": "اَللّٰهُمَّ صَلِّ عَلٰى مُحَمَّدٍ وَعَلٰى اٰلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلٰى اِبْرَاهِيمَ وَعَلٰى اٰلِ اِبْرَاهِيمَ اِنَّكَ حَمِيدٌ مَجِيدٌ",
     "okunus": "Allâhümme salli alâ Muhammedin ve alâ âli Muhammed. Kemâ salleyte alâ İbrâhîme ve alâ âli İbrâhîm. İnneke hamîdün mecîd.",
     "anlam": "Allah'ım! İbrahim'e ve ailesine rahmet ettiğin gibi Muhammed'e ve ailesine de rahmet et. Şüphesiz sen övülmeye layıksın, şanı yücesin.",
     "kaynak": "Buhârî, Müslim"},
    {"ad": "Allâhümme Bârik", "kat": "Namaz",
     "ar": "اَللّٰهُمَّ بَارِكْ عَلٰى مُحَمَّدٍ وَعَلٰى اٰلِ مُحَمَّدٍ كَمَا بَارَكْتَ عَلٰى اِبْرَاهِيمَ وَعَلٰى اٰلِ اِبْرَاهِيمَ اِنَّكَ حَمِيدٌ مَجِيدٌ",
     "okunus": "Allâhümme bârik alâ Muhammedin ve alâ âli Muhammed. Kemâ bârekte alâ İbrâhîme ve alâ âli İbrâhîm. İnneke hamîdün mecîd.",
     "anlam": "Allah'ım! İbrahim'e ve ailesine bereket verdiğin gibi Muhammed'e ve ailesine de bereket ver. Şüphesiz sen övülmeye layıksın, şanı yücesin.",
     "kaynak": "Buhârî, Müslim"},
    {"ad": "Kunut Duası 1", "kat": "Namaz",
     "ar": "اَللّٰهُمَّ اِنَّا نَسْتَعِينُكَ وَنَسْتَغْفِرُكَ وَنَسْتَهْدِيكَ وَنُؤْمِنُ بِكَ وَنَتُوبُ اِلَيْكَ وَنَتَوَكَّلُ عَلَيْكَ وَنُثْنِى عَلَيْكَ الْخَيْرَ كُلَّهُ نَشْكُرُكَ وَلَا نَكْفُرُكَ وَنَخْلَعُ وَنَتْرُكُ مَنْ يَفْجُرُكَ",
     "okunus": "Allâhümme innâ nesteînüke ve nestağfiruke ve nestehdîk. Ve nü'minü bike ve netûbü ileyk. Ve netevekkelü aleyke ve nüsnî aleykel hayra küllehû neşkürük. Ve lâ nekfürüke ve nahleu ve netrükü men yefcürük.",
     "anlam": "Allah'ım! Senden yardım ister, bağışlanma diler, doğru yolu sorarız. Sana inanır, sana yönelir, sana dayanırız. Bütün iyilikleri sana yakıştırarak seni överiz; sana şükreder, nankörlük etmeyiz. Sana karşı gelenden uzaklaşır, onu bırakırız.",
     "kaynak": "Vitir namazında okunur"},
    {"ad": "Kunut Duası 2", "kat": "Namaz",
     "ar": "اَللّٰهُمَّ اِيَّاكَ نَعْبُدُ وَلَكَ نُصَلِّى وَنَسْجُدُ وَاِلَيْكَ نَسْعٰى وَنَحْفِدُ نَرْجُو رَحْمَتَكَ وَنَخْشٰى عَذَابَكَ اِنَّ عَذَابَكَ بِالْكُفَّارِ مُلْحِقٌ",
     "okunus": "Allâhümme iyyâke na'büdü ve leke nüsallî ve nescüdü ve ileyke nes'â ve nahfidü. Nercû rahmeteke ve nahşâ azâbeke. İnne azâbeke bil küffâri mülhık.",
     "anlam": "Allah'ım! Yalnız sana kulluk eder, senin için namaz kılar, sana secde ederiz. Sana koşar, sana yöneliriz. Rahmetini umar, azabından korkarız. Şüphesiz senin azabın inkâr edenlere ulaşır.",
     "kaynak": "Vitir namazında okunur"},
    {"ad": "Namazdan Sonra", "kat": "Namaz",
     "ar": "اَللّٰهُمَّ اَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْاِكْرَامِ",
     "okunus": "Allâhümme entesselâmü ve minkesselâm. Tebârekte yâ zel celâli vel ikrâm.",
     "anlam": "Allah'ım! Sen esenliksin, esenlik ancak sendendir. Ey celal ve ikram sahibi, sen ne yücesin!",
     "kaynak": "Müslim"},
    {"ad": "Tesbihattan Sonra", "kat": "Namaz",
     "ar": "لَا اِلٰهَ اِلَّا اللّٰهُ وَحْدَهُ لَا شَرِيكَ لَهُ لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلٰى كُلِّ شَيْءٍ قَدِيرٌ",
     "okunus": "Lâ ilâhe illallâhü vahdehû lâ şerîke leh. Lehül mülkü ve lehül hamdü ve hüve alâ külli şey'in kadîr.",
     "anlam": "Allah'tan başka ilah yoktur; O tektir, ortağı yoktur. Mülk O'nundur, övgü O'nadır. O her şeye gücü yetendir. (33 Sübhânallah, 33 Elhamdülillah, 33 Allâhü ekber'den sonra okunur.)",
     "kaynak": "Müslim"},
    {"ad": "Kelime-i Tevhîd", "kat": "İman",
     "ar": "لَا اِلٰهَ اِلَّا اللّٰهُ مُحَمَّدٌ رَسُولُ اللّٰهِ",
     "okunus": "Lâ ilâhe illallâh Muhammedün rasûlullâh.",
     "anlam": "Allah'tan başka ilah yoktur, Muhammed Allah'ın elçisidir.",
     "kaynak": ""},
    {"ad": "Kelime-i Şehâdet", "kat": "İman",
     "ar": "اَشْهَدُ اَنْ لَا اِلٰهَ اِلَّا اللّٰهُ وَاَشْهَدُ اَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ",
     "okunus": "Eşhedü en lâ ilâhe illallâh ve eşhedü enne Muhammeden abdühû ve rasûlüh.",
     "anlam": "Şahitlik ederim ki Allah'tan başka ilah yoktur ve yine şahitlik ederim ki Muhammed O'nun kulu ve elçisidir.",
     "kaynak": ""},
    {"ad": "Seyyidü'l-İstiğfâr", "kat": "Günlük",
     "ar": "اَللّٰهُمَّ اَنْتَ رَبِّى لَا اِلٰهَ اِلَّا اَنْتَ خَلَقْتَنِى وَاَنَا عَبْدُكَ وَاَنَا عَلٰى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ اَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ اَبُوءُ لَكَ بِنِعْمَتِكَ عَلَىَّ وَاَبُوءُ بِذَنْبِى فَاغْفِرْ لِى فَاِنَّهُ لَا يَغْفِرُ الذُّنُوبَ اِلَّا اَنْتَ",
     "okunus": "Allâhümme ente rabbî lâ ilâhe illâ ente halaktenî ve ene abdüke ve ene alâ ahdike ve va'dike mesteta'tü. Eûzü bike min şerri mâ sana'tü. Ebûü leke bi ni'metike aleyye ve ebûü bi zenbî fağfir lî. Fe innehû lâ yağfiruz-zünûbe illâ ente.",
     "anlam": "Allah'ım! Sen benim Rabbimsin, senden başka ilah yoktur. Beni sen yarattın, ben senin kulunum. Gücüm yettiğince sana verdiğim söze bağlıyım. Yaptıklarımın kötülüğünden sana sığınırım. Bana verdiğin nimetleri ve günahımı itiraf ederim; beni bağışla. Çünkü günahları ancak sen bağışlarsın.",
     "kaynak": "Buhârî"},
    {"ad": "Ezandan Sonra", "kat": "Günlük",
     "ar": "اَللّٰهُمَّ رَبَّ هٰذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلَاةِ الْقَائِمَةِ اٰتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِى وَعَدْتَهُ",
     "okunus": "Allâhümme rabbe hâzihid-da'vetit-tâmmeti ves-salâtil kâimeh. Âti Muhammedenil vesîlete vel fadîleh. Veb'ashü makâmen mahmûdenillezî vaadteh.",
     "anlam": "Ey bu eksiksiz çağrının ve kılınacak namazın Rabbi Allah'ım! Muhammed'e vesileyi ve üstünlüğü ver; onu, vaat ettiğin övülmüş makama ulaştır.",
     "kaynak": "Buhârî"},
    {"ad": "Yemekten Sonra", "kat": "Günlük",
     "ar": "اَلْحَمْدُ لِلّٰهِ الَّذِى اَطْعَمَنَا وَسَقَانَا وَجَعَلَنَا مِنَ الْمُسْلِمِينَ",
     "okunus": "Elhamdü lillâhillezî at'amenâ ve sekânâ ve cealenâ minel müslimîn.",
     "anlam": "Bizi yediren, içiren ve bizi Müslümanlardan kılan Allah'a hamd olsun.",
     "kaynak": "Ebû Dâvûd, Tirmizî"},
    {"ad": "Evden Çıkarken", "kat": "Günlük",
     "ar": "بِسْمِ اللّٰهِ تَوَكَّلْتُ عَلَى اللّٰهِ وَلَا حَوْلَ وَلَا قُوَّةَ اِلَّا بِاللّٰهِ",
     "okunus": "Bismillâhi tevekkeltü alallâh. Ve lâ havle ve lâ kuvvete illâ billâh.",
     "anlam": "Allah'ın adıyla, Allah'a dayandım. Güç ve kuvvet ancak Allah'tandır.",
     "kaynak": "Ebû Dâvûd, Tirmizî"},
    {"ad": "Uyumadan Önce", "kat": "Günlük",
     "ar": "بِاسْمِكَ اللّٰهُمَّ اَمُوتُ وَاَحْيَا",
     "okunus": "Bismikellâhümme emûtü ve ahyâ.",
     "anlam": "Allah'ım! Senin adınla ölür (uyur) ve dirilirim (uyanırım).",
     "kaynak": "Buhârî"},
    {"ad": "Uyanınca", "kat": "Günlük",
     "ar": "اَلْحَمْدُ لِلّٰهِ الَّذِى اَحْيَانَا بَعْدَ مَا اَمَاتَنَا وَاِلَيْهِ النُّشُورُ",
     "okunus": "Elhamdü lillâhillezî ahyânâ ba'de mâ emâtenâ ve ileyhin-nüşûr.",
     "anlam": "Bizi öldürdükten (uyuttuktan) sonra dirilten (uyandıran) Allah'a hamd olsun. Dönüş O'nadır.",
     "kaynak": "Buhârî"},
]


def oku(ad):
    v = {}
    for l in open(os.path.join(KOK, "kaynak", ad), encoding="utf-8"):
        l = l.rstrip("\n")
        if not l or l.startswith("#"):
            continue
        s, a, t = l.split("|", 2)
        v[(int(s), int(a))] = t
    return v


def telif_blogu(ad):
    return "\n".join(l.rstrip("\n") for l in open(os.path.join(KOK, "kaynak", ad), encoding="utf-8") if l.startswith("#"))


def main():
    ar, tr = oku("tanzil_simple.txt"), oku("tr_diyanet.txt")
    assert len(ar) == len(tr) == 6236, (len(ar), len(tr))
    assert len(SURE_ADLARI) == 114
    os.makedirs(os.path.join(CIKTI, "kuran"), exist_ok=True)
    sureler = []
    for n in range(1, 115):
        ayetler = sorted(a for (s, a) in ar if s == n)
        assert ayetler == list(range(1, len(ayetler) + 1)), n
        veri = {"n": n, "a": [[ar[(n, a)], tr[(n, a)]] for a in ayetler]}
        with open(os.path.join(CIKTI, "kuran", f"{n:03d}.json"), "w", encoding="utf-8") as f:
            json.dump(veri, f, ensure_ascii=False, separators=(",", ":"))
        sureler.append({"n": n, "ad": SURE_ADLARI[n - 1], "ayet": len(ayetler)})
    with open(os.path.join(CIKTI, "kuran", "sureler.json"), "w", encoding="utf-8") as f:
        json.dump(sureler, f, ensure_ascii=False, separators=(",", ":"))
    with open(os.path.join(CIKTI, "kuran", "LISANS.txt"), "w", encoding="utf-8") as f:
        f.write(telif_blogu("tanzil_simple.txt") + "\n\n" + telif_blogu("tr_diyanet.txt") + "\n")

    dualar = []
    for d in KURAN_DUALAR:
        a_ar, a_tr, ref = [], [], []
        for s, i, j in d["ayetler"]:
            for k in range(i, j + 1):
                a_ar.append(f"{ar[(s, k)]} ﴿{k}﴾")
                a_tr.append(tr[(s, k)])
            ref.append(f"{SURE_ADLARI[s - 1]} {i}" + (f"-{j}" if j > i else ""))
        dualar.append({"ad": d["ad"], "kat": d["kat"], "ar": " ".join(a_ar), "okunus": d["okunus"],
                       "anlam": " ".join(a_tr), "kaynak": "Kur'an, " + ", ".join(ref) + " (meal: Diyanet İşleri)"})
    for d in HADIS_DUALAR:
        dualar.append({k: d[k] for k in ("ad", "kat", "ar", "okunus", "anlam", "kaynak")})
    with open(os.path.join(CIKTI, "dualar.json"), "w", encoding="utf-8") as f:
        json.dump(dualar, f, ensure_ascii=False, separators=(",", ":"))

    boyut = sum(os.path.getsize(os.path.join(CIKTI, "kuran", x)) for x in os.listdir(os.path.join(CIKTI, "kuran")))
    print(f"114 sure, 6236 ayet ({boyut / 1e6:.1f} MB), {len(dualar)} dua")


if __name__ == "__main__":
    main()
