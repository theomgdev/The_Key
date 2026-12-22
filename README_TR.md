<div align="center">

<img src="docs/assets/logo.svg" alt="The Key logosu" width="112" height="112">

# The Key

**Hedeflediğin hayatın anahtarı.**

Android için sakin, ücretsiz ve açık kaynaklı bir hedef ve yapılacaklar uygulaması. Jim Rohn'un hedef belirleme yöntemi ve davranış biliminin iş bitirme konusunda gerçekten söyledikleri üzerine kurulu.

[![CI](https://github.com/theomgdev/The_Key/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/theomgdev/The_Key/actions/workflows/ci.yml)
[![Son sürüm](https://img.shields.io/github/v/release/theomgdev/The_Key?display_name=tag&sort=semver&color=E0B04A&label=s%C3%BCr%C3%BCm)](https://github.com/theomgdev/The_Key/releases/latest)
[![Lisans: MIT](https://img.shields.io/badge/lisans-MIT-3CC6B0)](LICENSE)
[![minSdk 14](https://img.shields.io/badge/minSdk-14%20(Android%204.0)-7AA2F7)](#boyut-ve-uyumluluk)
[![APK bütçesi](https://img.shields.io/badge/APK%20b%C3%BCt%C3%A7esi-%3C%20300%20KB-B69CFF)](#boyut-ve-uyumluluk)
[![Reklam ve izleyici yok](https://img.shields.io/badge/reklam%20%26%20izleyici-yok-F0715F)](PRIVACY.md)

[🇬🇧 English](README.md) · [İndir](https://github.com/theomgdev/The_Key/releases/latest) · [Wiki](https://github.com/theomgdev/The_Key/wiki) · [Tartışmalar](https://github.com/theomgdev/The_Key/discussions) · [Arkasındaki psikoloji](docs/research/PSYCHOLOGY.md)

</div>

> [!NOTE]
> **2.0 sürümü sıfırdan yeniden yazılıyor ve aktif olarak geliştiriliyor.** Aşağıdaki özellik listesi 2.0 planıdır; özellikler sürüm sürüm geliyor. Neyin yayınlandığını en doğru [CHANGELOG](CHANGELOG.md) söyler.

---

## The Key neden var?

Çoğu yapılacaklar uygulaması iş toplamakta iyidir ama hangisinin önemli olduğuna karar vermekte yardım etmez. Çoğu hedef uygulaması da bir hafta ilham verir, sonra bir suçluluk listesine dönüşür.

The Key bu boşluğu kapatmaya çalışır:

1. **Gelen kutusundan değil, istediğin hayattan başla.** Önce hedefler gelir (1, 3, 5 ve 10 yıllık ufuklar); her birinin bir *nedeni* ve bir *kim olacağım* alanı vardır. Görevler hedeflere bağlanır.
2. **Bugünü apaçık yap.** Bir *Anahtar görev*, kısa bir odak listesi; geri kalan her şey sen isteyene kadar gözden uzak.
3. **Nazik kal.** Affedici seriler, yeni başlangıçlar, utandırma yok, karanlık desen (dark pattern) yok. Uygulamayı kapattığında yargılanmış değil, hafiflemiş hissetmelisin.

Aynı zamanda bir mühendislik duruşu: birkaç yüz kilobaytlık, **sıfır üçüncü taraf çalışma zamanı bağımlılığı** olan ve **2011'den beri üretilmiş neredeyse her Android telefonda** çalışan tam donanımlı bir uygulama.

## Öne çıkanlar

| | |
|---|---|
| 🔑 **Anahtar görev** | Her günün, diğer her şeyi kolaylaştıran bir işi vardır. *Bugün* ekranının en üstünde hafif pirinç rengi bir parıltıyla durur. |
| 🎯 **Ufka göre hedefler** | Hayat alanlarına yayılan 1 / 3 / 5 / 10 yıllık hedefler; *Neden*, *Kim olacağım*, S.M.A.R.T. alanları ve ölçülebilir ilerleme ile. |
| ⚡ **Hızlı ekleme** | Türkçe ve İngilizce doğal dil: `annemi ara yarın 18:00 #aile !2 ~15dk`. |
| 🧭 **Pusula listeleri** | Beni açanlar, beni kapatanlar ve kendime kurallarım; ilk uygulamadan taşındı. |
| 🏆 **Sessiz ödüller** | Yalnızca gerçek ilerleme için puanlar, *kapılar* ve 40 başarım; akşamları günün kazanımlarını gösteren bir *hasat*. Uygulamayı açmaya ödül yok, kaybedecek bir şey yok, yönetecek bir şey yok. |
| 🌱 **Affedici alışkanlıklar** | Seni sıfıra döndürmek yerine "iki kez üst üste kaçırma" kuralını izleyen seriler. |
| 🤖 **İsteğe bağlı yapay zekâ, senin anahtarınla** | Görevi S.M.A.R.T. yap, adımlara böl, *istediğin herhangi bir ölçüte* göre sırala. Kendi anahtarını getirirsin; hiçbir şey bizim sunucumuzdan geçmez (sunucumuz yok). |
| 🔒 **Baştan gizlilik** | Hesap yok, analiz yok, reklam yok. Veriler cihazında, dışa aktarabileceğin düz JSON olarak durur. |
| 🪶 **Minicik** | Hedef 300 KB'ın epey altı (2023 sürümü 3,2 MB idi). |

## Ekran görüntüleri

Ekran görüntüleri `master` dalındaki her değişiklikte gerçek bir emülatörde **CI tarafından üretilir** ve [`screenshots`](https://github.com/theomgdev/The_Key/tree/screenshots) dalına yüklenir. İlk çalışma bitene kadar aşağıdaki görseller henüz açılmayabilir.

| | Bugün | Hedefler | Matris | Yapay zekâ |
|---|---|---|---|---|
| **Koyu** (Midnight Brass) | <img src="https://raw.githubusercontent.com/theomgdev/The_Key/screenshots/docs/screenshots/today-dark-tr.png" width="160" alt="Bugün, koyu"> | <img src="https://raw.githubusercontent.com/theomgdev/The_Key/screenshots/docs/screenshots/goals-dark-en.png" width="160" alt="Hedefler, koyu"> | <img src="https://raw.githubusercontent.com/theomgdev/The_Key/screenshots/docs/screenshots/matrix-dark-en.png" width="160" alt="Eisenhower matrisi, koyu"> | <img src="https://raw.githubusercontent.com/theomgdev/The_Key/screenshots/docs/screenshots/ai-dark-en.png" width="160" alt="Yapay zekâ asistanı, koyu"> |
| **Açık** (Parchment) | <img src="https://raw.githubusercontent.com/theomgdev/The_Key/screenshots/docs/screenshots/today-light-tr.png" width="160" alt="Bugün, açık"> | <img src="https://raw.githubusercontent.com/theomgdev/The_Key/screenshots/docs/screenshots/goals-light-en.png" width="160" alt="Hedefler, açık"> | <img src="https://raw.githubusercontent.com/theomgdev/The_Key/screenshots/docs/screenshots/matrix-light-en.png" width="160" alt="Eisenhower matrisi, açık"> | <img src="https://raw.githubusercontent.com/theomgdev/The_Key/screenshots/docs/screenshots/ai-light-en.png" width="160" alt="Yapay zekâ asistanı, açık"> |

Her ekran ayrıca Android 4.4'ten Android 16'ya (API 19 → 36) kadar çekilir; API 16 (Android 4.1) çalıştırmasında uygulama kurulup gezilir, ama o emülatör ekran görüntülerini boş döndürür. `screenshots` dalındaki `api<N>/` klasörlerine bakabilirsin. *Bugün* ekranı Türkçe olarak da çekilir; diğer ekranlar şimdilik İngilizce.

## Özellik turu

### Bugün ve görevler

| Özellik | Ne yapar |
|---|---|
| Bugün ekranı | Anahtar görev, kısa bir odak listesi ve vadesi gelenler. Sen istemedikçe başka bir şey yok. |
| Hızlı ekleme | Tek satır, ayrıştırılmış: tarih, saat, `#alan`, `!öncelik`, `~süre`. Türkçe ve İngilizce. |
| Adımlar ve alt görevler | Her şeyi kendi ilerlemesi olan küçük sonraki adımlara böl. |
| Odak zamanlayıcısı | Önündeki iş için basit bir zaman kutusu. |
| Hatırlatıcılar | Görev başına, ayrıca akşamları "yarını bu akşamdan planla" dürtüsü. |
| Anahtar çevirme | Bir işi bitirdiğinde kısa, tatmin edici bir kutlama. |
| Ana ekran widget'ı | Bugünün Anahtar görevi ve odak listesi, bir dokunuş uzağında. |
| Solan görevler *(isteğe bağlı)* | İhmal edilen görevler yavaş yavaş solar ve sonunda göz atabileceğin bir *mezarlığa* taşınır. Varsayılan olarak kapalı. |

### Hedefler ve Jim Rohn yöntemi

| Özellik | Ne yapar |
|---|---|
| Ufuklar | Ufuklar arasında dengelenmiş 1, 3, 5 ve 10 yıllık hedefler. |
| Hayat alanları | Dokuz alan: sağlık, para, ev ve eşya, beceriler, insanlar, gelişim, iş, katkı ve keyif. |
| Neden | Önce nedenler gelir. Nedeni olmayan hedef bir hevestir. |
| Kim olacağım | Oraya varmak için olman gereken kişi. |
| S.M.A.R.T. alanları | Belirli, ölçülebilir, ulaşılabilir, anlamlı, zamana bağlı; ölçülebilir bir ilerleme değeriyle. |
| WOOP ve eğer-ise planları | Dilek, sonuç, engel, plan; ve "X olduğunda Y yapacağım" uygulama niyetleri. |
| Haftalık gözden geçirme | Geriye ve ileriye rehberli bir bakış, ayrıca doğal yeni başlangıçlarda "yeni sayfa" hatırlatmaları. |

### Görünümler ve sıralama

| Görünüm | Ne gösterir |
|---|---|
| Akıllı | Şeffaf bir puan; her iş neden üstte olduğunu söyler. |
| Güne göre | Önümüzdeki her güne planlananlar. |
| Eisenhower matrisi | Acil × önemli. |
| Hedefe / alana göre | Her görevin nereye çıktığı. |
| Sıralama | En kısa önce, en çok ilerleyen, en uzak ufuk ya da eklediğin sıra gibi 14 hazır düzen. |
| Yapay zekâ ile sıralama *(isteğe bağlı)* | Düz cümleyle herhangi bir ölçüt: "en prestijli önce", "getirisi en yüksek", "en kolay önce". |

### Alışkanlıklar

**Affedici serilerle** günlük ve haftalık alışkanlıklar: bir günü kaçırmak sıfırlama değil, bir moladır ("iki kez üst üste kaçırma").

### Ödüller

| Özellik | Ne yapar |
|---|---|
| Puanlar | Yalnızca gerçek ilerlemeyle kazanılır: görevler, Anahtar görevler, alışkanlık işaretleri, hedef ilerlemesi, yarını bu akşamdan planlamak, haftalık bakış, odak süresi ve bir hedefin *nedeni*. Geri alma yalnızca geri aldığını götürür. |
| Kapılar | Seviyelerin adı kapı: biten her adım bir sonrakini açar. Her kapı öncekinden biraz daha fazlasını ister; yol boyunca unvanlar gelir. |
| Başarımlar | 40 başarım: ilk adımlar, ritim (7, 21, 66 ve 100 günlük seriler, "asla iki kez kaçırma"), ufuklara ve hayat alanlarına yayılan hedefler, düşünme. |
| Günün hasadı | Akşamları *Bugün* ekranındaki kart günün kazanımlarını, kazandırdıkları puanlarla ve sonraki kapıya ne kaldığıyla açar, ardından yarını planlamaya geçirir. |
| Küçük anlar | Yükselen bir "+10", kısa bir bildirim şeridi, açılan bir kapı, hafif konfeti ve minik sentezlenmiş sesler. Hepsi kısa, hepsi isteğe bağlı; sesler sessiz ve titreşim modunda çalmaz. |

### Görünüm ve diller

Midnight Brass (koyu), Parchment (açık), AMOLED siyah ve Android 12+ için Material You vurgu renkleri. Türkçe ve İngilizce; yeni dillere kapımız açık ([çeviri rehberi](CONTRIBUTING.md#translations)).

## Arkasındaki psikoloji

Her özellik, arkasında araştırma olan bir ilkeye dayanır ve o araştırmanın ne kadar güçlü olduğunu dürüstçe söyleriz.

| İlke | Uygulamada |
|---|---|
| Plan yapmak, bitmemiş hedeflerin zihinde dırdırını susturur (Masicampo ve Baumeister, 2011) | Hızlıca yakala, sonra bir sonraki adım ekle |
| Uygulama niyetleri, 94 çalışmada d ≈ 0,65 (Gollwitzer ve Sheeran, 2006) | "X olduğunda Y yapacağım" planları |
| Zihinsel karşıtlık + plan (WOOP), küçük-orta etki (Wang ve ark., 2021) | Hedeflerde WOOP alanları |
| İlerlemeyi izlemek, kayda geçirildiğinde en iyi sonucu verir (Harkin ve ark., 2016) | Ölçülebilir hedef ilerlemesi |
| Hedef eğimi etkisi (Kivetz ve ark., 2006) | "En çok ilerleyen" sıralaması, adım ilerlemesi |
| Yeni başlangıç etkisi (Dai, Milkman ve Riis, 2014) | Pazartesi ve ay başı hatırlatmaları |
| Bilgi veren ödüller işe yarar, kontrol eden ödüller ters teper (Deci, Koestner ve Ryan, 1999); oyunlaştırmanın küçük-orta etkisi var (Sailer ve Homner, 2020) | Yalnızca gerçek ilerlemeye puan ve başarım, kaybedecek bir şey yok |
| Alışkanlık ortalama ~66 günde oturur; bir kaçırma onu bozmaz (Lally ve ark., 2010) | Affedici seriler |
| Kendini affetmek sonraki ertelemeyi azaltır (Wohl ve ark., 2010) | Bir aksamadan sonra utandırma yok |

Kaynaklar, kanıt gücü ve etik sınırlarla birlikte tam metin (İngilizce): **[docs/research/PSYCHOLOGY.md](docs/research/PSYCHOLOGY.md)**. Hedef yöntemi: **[docs/research/JIM_ROHN.md](docs/research/JIM_ROHN.md)**.

## İsteğe bağlı yapay zekâ (kendi anahtarını getir)

Yapay zekâ **varsayılan olarak kapalıdır** ve uygulama onsuz da eksiksizdir. Açtığında anahtarın yalnızca cihazında saklanır ve istekler **telefonundan doğrudan seçtiğin sağlayıcıya** gider. Sen dokunmadan hiçbir şey değişmez: sohbette önerilen değişiklikler onayını bekler, tek dokunuşluk yardımcılar (görevleri hayat alanlarına yerleştirmek gibi) Geri al ile gelir.

| Sağlayıcı | Tür | Anahtar nereden alınır |
|---|---|---|
| OpenAI | Bulut | platform.openai.com |
| Anthropic Claude | Bulut | console.anthropic.com |
| Google Gemini | Bulut | aistudio.google.com |
| OpenRouter | Bulut (birçok model) | openrouter.ai |
| Groq | Bulut | console.groq.com |
| Mistral | Bulut | console.mistral.ai |
| DeepSeek | Bulut | platform.deepseek.com |
| xAI | Bulut | console.x.ai |
| Together | Bulut | api.together.ai |
| Perplexity | Bulut | perplexity.ai (API ayarları) |
| Ollama / LM Studio | **Yerel**, kendi ağında | Anahtar gerekmez |
| OpenAI uyumlu herhangi bir API | Özel temel URL | Servise göre değişir |

Her sağlayıcı için adım adım kurulum: **[Wiki → AI Setup](https://github.com/theomgdev/The_Key/wiki/AI-Setup)**.

## Boyut ve uyumluluk

| | |
|---|---|
| APK boyutu | Hedef **300 KB'ın epey altı**; bütçeyi aşan derlemeyi CI başarısız sayar. 2023 sürümü 3,2 MB idi. |
| Çalışma zamanı bağımlılıkları | **Sıfır.** Saf Java, kodla çizilen arayüz, AndroidX yok, kütüphane yok. |
| Android sürümleri | **Android 4.0 (API 14) → Android 16 (API 36)** |
| Test edildiği yer | `master` dalındaki her değişiklikte API 16, 19, 21, 24, 28, 30, 33, 35, 36 emülatörleri |
| Ağ | Gerekmez. Yalnızca senin ayarladığın yapay zekâ sağlayıcısı için kullanılır. |
| Depolama | Atomik yazma ve dönüşümlü yedeklerle JSON; istediğin an dışa / içe aktar |
| Diller | English, Türkçe |

## Gizlilik

- Hesap yok, kayıt yok, analiz yok, çökme raporu gönderimi yok, reklam yok.
- Görevlerin ve hedeflerin, **sen** dışa aktarmadıkça ya da **sen** yapay zekâyı açmadıkça cihazından çıkmaz.
- Yapay zekâ açıkken, yalnızca istediğin işlem için gereken metin **senin** seçtiğin sağlayıcıya gönderilir.

Ayrıntılar: [PRIVACY.md](PRIVACY.md).

## Kurulum

1. En son `TheKey-<sürüm>.apk` dosyasını **[GitHub Releases](https://github.com/theomgdev/The_Key/releases/latest)** sayfasından indir.
2. Telefonunda aç; Android sorarsa tarayıcına ya da dosya yöneticine yükleme izni ver.
3. İstersen dosyayı yanındaki `.sha256` ile doğrula.

**[Obtainium](https://github.com/ImranR98/Obtainium) ile otomatik güncel kal:** kaynak olarak `https://github.com/theomgdev/The_Key` adresini ekle. Sürümler her seferinde aynı anahtarla imzalanır ve tam olarak bir APK içerir; Obtainium ek filtre gerekmeden onu bulur.

## Kaynaktan derleme

```bash
git clone https://github.com/theomgdev/The_Key.git
cd The_Key
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # birim testleri
./gradlew lintDebug              # Android lint
./gradlew assembleRelease        # sürüm APK'sı (anahtar vermezsen debug imzasıyla)
```

Gerekenler: JDK 17 veya 21 ve platform 36 kurulu Android SDK. Tam rehber: **[Wiki → Building from Source](https://github.com/theomgdev/The_Key/wiki/Building-from-Source)** , [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/UML.md](docs/UML.md) ve son [QA raporu](docs/qa/QA-2026-12-19.md).

## Katkı

Fikirler, hata bildirimleri, çeviriler ve kod; hepsi memnuniyetle karşılanır.

- **[CONTRIBUTING.md](CONTRIBUTING.md)** dosyasını oku: boyut bütçesi, sıfır bağımlılık, minSdk 14 kuralları, Conventional Commits.
- Sorularını ve fikirlerini **[Tartışmalar](https://github.com/theomgdev/The_Key/discussions)** bölümünde paylaş.
- Hataları [issue formlarıyla](https://github.com/theomgdev/The_Key/issues/new/choose) bildir.
- Lütfen [Davranış Kuralları](CODE_OF_CONDUCT.md)'na uy. Güvenlik sorunları için: [SECURITY.md](SECURITY.md).

Katkı belgeleri İngilizcedir; ama Türkçe yazılmış bir issue ya da tartışma da memnuniyetle okunur.

## Lisans

[MIT](LICENSE) © 2023-2026 Cahit Karahan ([@theomgdev](https://github.com/theomgdev)).

The Key ücretsiz ve açık kaynaklıdır; reklamı ve ücretli bir katmanı yoktur. Jim Rohn'un adı yalnızca uygulamaya ilham veren fikirlerin hakkını vermek için anılır; proje Jim Rohn International ile bağlantılı değildir ve onun tarafından onaylanmamıştır.
