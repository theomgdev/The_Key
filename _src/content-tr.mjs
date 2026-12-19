// Turkish content for the website. Written for Turkish readers, not translated word for word.
export default {
  lang: 'tr',
  locale: 'tr_TR',
  other: { lang: 'en', label: 'EN', name: 'English' },
  home: {
    title: 'The Key: Android için ücretsiz, açık kaynak hedef ve yapılacaklar uygulaması',
    description: 'Büyük hayallerini bugünün tek işine dönüştür. Jim Rohn’un hedef yönteminden ilham alan ücretsiz, açık kaynak Android uygulaması: S.M.A.R.T. hedefler, alışkanlıklar. 300 KB altı.',
  },
  builderPage: {
    title: 'S.M.A.R.T. hedef oluşturucu: nedeniyle birlikte hedef yaz · The Key',
    description: 'Tarayıcında çalışan ücretsiz S.M.A.R.T. hedef oluşturucu. Bir hedefi belirgin, ölçülebilir, ulaşılabilir, anlamlı ve tarihli hâle getir; nedenini ve kim olacağını ekle, kartı kopyala.',
    crumb: 'Hedef oluşturucu',
  },
  privacyPage: {
    title: 'Gizlilik politikası · The Key',
    description: 'The Key hiçbir veri toplamaz: hesap yok, analiz yok, reklam yok. Hedeflerin ve görevlerin telefonunda kalır. İsteğe bağlı yapay zekâ yalnızca istediğini, seçtiğin sağlayıcıya doğrudan gönderir.',
    crumb: 'Gizlilik',
    eyebrow: 'Gizlilik politikası',
    h1: 'The Key hiçbir veri toplamaz.',
    lead: 'Hedeflerin, görevlerin ve alışkanlıkların telefonunda kalır. Cihazından bir şeyin çıktığı tek durum, bir dosyayı <b>senin</b> dışa aktarman ya da isteğe bağlı yapay zekâ özelliklerini kendi anahtarınla <b>senin</b> açmandır.',
    updated: 'Son güncelleme: 19 Aralık 2026. GitHub, Google Play ya da başka bir kaynaktan edinilen The Key 2.0 ve sonrası için geçerlidir.',
    sections: [
      ['Ne topluyoruz?', `<p>Hiçbir şey. The Key’de hesap ya da kayıt yok; analiz ya da telemetri yok; çökme raporlama servisi yok; reklam ya da izleme SDK’sı yok; uygulamada üçüncü taraf kütüphane yok; projenin işlettiği bir sunucu da yok.</p>
<p>Geliştirici görevlerini, hedeflerini, alışkanlıklarını, ayarlarını ya da anahtarlarını göremez; görmesinin bir yolu da yoktur.</p>`],
      ['Verilerin nerede?', `<ul>
<li>Görevler, hedefler, alışkanlıklar, bakışlar ve ayarlar cihazında, uygulamanın özel depolama alanında JSON olarak, dönüşümlü yerel yedeklerle saklanır.</li>
<li><b>Dışa aktar</b>, dosyayı senin seçtiğin yere yazar. Dosyanın sonrasında ne olacağı sana ve onu koyduğun servise kalmıştır. <b>İçe aktar</b>, senin seçtiğin dosyayı okur.</li>
<li>Uygulamayı kaldırmak ya da verilerini temizlemek, yapay zekâ anahtarları dahil her şeyi siler.</li>
<li>Android’in kendi cihaz yedeği, telefonunun ayarlarına göre uygulama verilerini (yapay zekâ anahtarların asla) içerebilir. Bunu The Key değil, cihazın ve Google ya da üretici hesabın yönetir.</li>
</ul>`],
      ['İzinler', `<table>
<thead><tr><th scope="col">İzin</th><th scope="col">Neden</th><th scope="col">Ne zaman</th></tr></thead>
<tbody>
<tr><td>Bildirimler (Android 13+)</td><td>Hatırlatıcılar ve akşamki “yarını planla” dürtüsü</td><td>Yalnızca hatırlatıcıları açtığında sorulur</td></tr>
<tr><td>Açılışta çalışma</td><td>Yeniden başlatma, saat değişikliği ya da güncellemeden sonra hatırlatıcıları yeniden kurmak</td><td>Otomatik, hiçbir veri kullanılmaz</td></tr>
<tr><td>Titreşim</td><td>Odak zamanlayıcısı bitince iki kısa titreşim</td><td>Yalnızca odak oturumunda</td></tr>
<tr><td>İnternet</td><td>Yalnızca senin ayarladığın yapay zekâ sağlayıcısı için</td><td>Yalnızca yapay zekâ açıkken ve bir yapay zekâ işlemi başlattığında</td></tr>
</tbody></table>
<p>The Key konumunu, kişilerini, kamerayı, mikrofonu, fotoğraflarını, dosyalarını (dışa ya da içe aktarmak için seçtiğin dosya dışında), hesaplarını ya da reklam kimliğini kullanmaz.</p>`],
      ['İsteğe bağlı yapay zekâ', `<p>Yapay zekâ <b>varsayılan olarak kapalıdır</b>. Açarsan:</p>
<ul>
<li><b>Sağlayıcıyı sen seçersin</b>: OpenAI, Anthropic, Google, OpenRouter, Groq, Mistral, DeepSeek, xAI, Together, Perplexity, yerel bir Ollama ya da LM Studio sunucusu veya OpenAI uyumlu herhangi bir adres.</li>
<li><b>API anahtarın yalnızca cihazında saklanır.</b> Dışa aktarılan dosyalara asla girmez, kayda geçmez ve o sağlayıcı dışında hiçbir yere gönderilmez.</li>
<li><b>İstekler telefonundan doğrudan sağlayıcıya gider.</b> Arada vekil sunucu ya da başka bir sunucu yoktur.</li>
<li><b>Yalnızca işlemin gerektirdiği gönderilir.</b> “Bu görevi S.M.A.R.T. yap” o görevi; “görevlerimi … göre sırala” sıralanan görevleri; sohbet ise mesajını ve yanıt için gereken görevleri gönderir. Tüm veritabanın yüklenmez. Ayarlardaki <i>Yapay zekâyla daha az paylaş</i> seçeneği bunu başlıklarla sınırlar.</li>
<li><b>Aktarımda şifreleme.</b> Hazır bulut sağlayıcılarına HTTPS ile bağlanılır. Kendin yazdığın düz bir <code>http://</code> adresi, örneğin kendi ağındaki yerel bir sunucu, şifrelenmez.</li>
<li><b>Yapay zekâ kendi başına hiçbir şeyi değiştiremez.</b> Sohbette önerilen değişiklikler ancak sen onaylarsan uygulanır; tek dokunuşluk yardımcılar dokunduğunda uygulanır ve Geri al sunar.</li>
<li><b>Sağlayıcının verilerle ne yaptığı</b>, onun gizlilik politikasına ve onunla yaptığın anlaşmaya bağlıdır. Hiçbir şeyin ağından çıkmasını istemiyorsan yerel bir model kullan.</li>
</ul>`],
      ['Uygulamayı nereden edindin?', `<ul>
<li><b>GitHub Releases ya da Obtainium:</b> GitHub, indirmeleri sayar ve GitHub gizlilik bildirimi kapsamında standart sunucu kayıtları tutar.</li>
<li><b>Google Play:</b> Kurulumu ve güncellemeleri Google, kendi gizlilik politikası kapsamında yürütür. Telefonunda izin verdiysen Android, çökme ve “uygulama yanıt vermiyor” tanılama bilgilerini de Google’a gönderir; geliştirici bunlardan yalnızca toplu istatistikleri ve hata izlerini görür, görevlerini ya da hedeflerini asla. Uygulamada Google ya da Firebase kütüphanesi yoktur.</li>
<li><b>Bu web sitesi</b> çerez kullanmaz ve başka sunuculardan hiçbir şey yüklemez. Yalnızca tema tercihin, kendi tarayıcında saklanır. Siteyi barındıran GitHub Pages standart sunucu kayıtları tutabilir.</li>
</ul>`],
      ['Çocuklar', '<p>The Key genel kitleye yönelik bir verimlilik aracıdır. Çocuklar dahil hiç kimseden veri toplamaz.</p>'],
      ['Değişiklikler ve iletişim', `<p>Bu politikadaki değişiklikler herkesin önünde, <a href="https://github.com/theomgdev/The_Key/blob/master/PRIVACY.md">PRIVACY.md</a> dosyasında yapılır ve <a href="https://github.com/theomgdev/The_Key/blob/master/CHANGELOG.md">değişiklik günlüğünde</a> listelenir.</p>
<p>Soruların için <a href="https://github.com/theomgdev/The_Key/discussions/categories/q-a">Tartışmalar → Soru-Cevap</a> bölümünde bir konu aç. Güvenlik ya da gizlilik sorunlarını <a href="https://github.com/theomgdev/The_Key/blob/master/SECURITY.md">SECURITY.md</a> dosyasında anlatıldığı gibi gizlice bildir.</p>`],
    ],
  },
  ui: {
    skip: 'İçeriğe geç',
    nav: [['#method', 'Yöntem'], ['#science', 'Bilim'], ['#features', 'Özellikler'], ['#ai', 'Yapay zekâ'], ['#builder', 'Hedef oluşturucu'], ['#faq', 'SSS']],
    navLabel: 'Ana menü',
    theme: 'Açık ya da koyu temaya geç',
    download: 'İndir',
    home: 'Ana sayfa',
    langSwitch: 'Read this page in English',
  },
  hero: {
    eyebrow: 'Sürüm 2.0 · <span lang="en">Android</span> hedef ve yapılacaklar uygulaması',
    h1: 'Hedeflediğin hayatın <span class="se">anahtarı.</span>',
    lead: 'The Key, on yıllık bir hayali bugün yapmaya değer tek işe indirger. Jim Rohn’un hedef belirleme yöntemi ve davranış biliminin “sonuna kadar götürmek” hakkında bildikleri üzerine kurulu, sakin bir hedef ve yapılacaklar uygulaması.',
    cta: 'APK’yı indir',
    cta2: 'Kaynak koda bak',
    note: 'Ücretsiz ve açık kaynak · 300 KB altı · Android 4.0–16',
    obtainium: 'İpucu: depoyu <a href="https://github.com/ImranR98/Obtainium">Obtainium</a>’a eklersen güncellemeler kendiliğinden gelir.',
    phoneLabel: 'Bugün ekranının çizimi: anahtar görev “3. bölümün taslağı”, kısa bir odak listesi, bir alışkanlık serisi ve hızlı ekleme çubuğu.',
  },
  strip: ['Hesap yok', 'Reklam yok', 'Takip yok', 'Çevrimdışı çalışır', 'Türkçe & English'],
  method: {
    eyebrow: '01 · Yöntem',
    h2: 'Önce <span class="se">kim olmak istediğin.</span>',
    lead: 'Jim Rohn hedef koymak için basit bir sıra öğretirdi. The Key seni bu sırada yavaşça, her seferinde bir kapı açarak gezdirir. İstediğini atla; hazır olunca dön.',
    steps: [
      ['Değerlendir, düşün', 'Bugün nerede durduğuna dürüstçe bak: sağlık, para, iş, insanlar, gelişim. Yargı yok, sadece bir başlangıç noktası.'],
      ['Dört ufukta hayal kur', '<b>1, 3, 5 ve 10 yıl</b> sonrası için ne istediğini serbestçe yaz. Büyük, küçük; sahip olmak, yapmak, öğrenmek istediklerin.'],
      ['Nedenini bul', 'Önce nedenler gelir. Güçlü bir neden, motivasyonun gelmediği günlerde seni taşır.'],
      ['Kim olacağına karar ver', 'Her hedef seni büyütür. Yolda dönüşeceğin insanı adıyla yaz. Kalıcı olan o.'],
      ['S.M.A.R.T. hâle getir', 'Belirgin, ölçülebilir, ulaşılabilir, anlamlı, tarihli. Dilek, başlanabilir bir işe dönüşür.'],
      ['Yarını bu akşam planla', 'Günü, yarının tek anahtar görevini seçerek kapat. Sabah nereden başlayacağını bilerek uyan.'],
      ['Hesap ver', 'Görebildiğin ölçülebilir ilerleme ve seni dürüst tutan ortağınla tek dokunuşla paylaşma.'],
      ['Gözden geçir, düzelt', 'Kısa bir haftalık değerlendirme: ne ilerledi, ne takıldı, ne bırakılmalı. Planlar değişir; yön kalır.'],
    ],
    disclaimer: 'The Key bağımsız bir projedir; Jim Rohn ya da mirasıyla bir bağı yoktur.',
  },
  science: {
    eyebrow: '02 · Bilim',
    h2: 'Küçük dokunuşlar, <span class="se">arkasında araştırma.</span>',
    lead: 'Aşağıdaki her fikir çok çalışılmış bir etki. The Key her birini sessizce işe koşar.',
    label: 'The Key’de',
    cards: [
      ['Uygulama niyetleri', 'Gollwitzer, 1999', '“Saat 7 olunca koşarım”, “daha çok koşacağım”dan iyidir. Ne zaman ve nerede yapacağına karar vermek, işi yapma ihtimalini belirgin biçimde artırır.', 'Bir adıma saat ve yer ver. Hatırlatma “bir ara” değil, tam o anda gelir.'],
      ['Zihinsel karşıtlık (WOOP)', 'Oettingen, 2014', 'Yalnızca hayal kurmak enerjiyi tüketebilir. Dileği gerçek engelle ve bir planla eşleştirmek harekete geçirir.', 'Hedefler dileği, beklediğin engeli ve “eğer… o zaman…” planını yan yana tutar.'],
      ['Hedef eğimi etkisi', 'Hull, 1932 · Kivetz, 2006', 'Bitiş çizgisi yaklaştıkça hızlanırız.', 'Ölçülebilir ilerleme çubukları ve “en çok ilerleyen” sıralaması, yakın zaferleri önüne koyar.'],
      ['Yeni başlangıç etkisi', 'Dai, Milkman ve Riis, 2014', 'Yeni hafta, yeni ay, yeni yıl: temiz bir sayfa gibi gelir ve çabayı tazeler.', 'Haftalık değerlendirme yeni haftayla gelir; yeniden başlamak için doğal bir an.'],
      ['İlerleme ilkesi', 'Amabile ve Kramer, 2011', 'Bir iş gününü güzelleştiren şeyler arasında en etkilisi, anlamlı bir işte ilerlediğini görmektir.', 'Biten adımlar hizmet ettikleri hedefe sayılır; küçük iş bile bir şeye yarar.'],
      ['Zeigarnik etkisi ve plan', 'Masicampo ve Baumeister, 2011', 'Yarım işler zihni kurcalar; ama somut bir plan yazmak bu gürültüyü susturur.', 'Hızlı ekleme düşünceyi saniyede yakalar; yarını bu akşam planlamak zihni dinlendirir.'],
      ['Küçük adımlar', 'Alışkanlık araştırmaları', 'Büyük hedefler ilk hamlede takılır. İki dakikada başlanabilen adım, başlanır.', 'Her hedefi adımlara böl (elle ya da yapay zekâyla); enerjin düşük günlerde “en hızlı önce” sırala.'],
      ['İki kez kaçırma', 'Lally ve ark., 2010', 'Tek bir günü kaçırmak oluşan alışkanlığı neredeyse hiç yavaşlatmaz. Buradan çıkan pratik kural: iki kez kaçırma.', 'Affedici seriler: bir kaçırma seriyi bozmaz, sadece yarın orada olmanı ister.'],
    ],
  },
  features: {
    eyebrow: '03 · Uygulamanın içi',
    h2: 'İlk gün sade. <span class="se">İstediğinde derin.</span>',
    lead: 'Basit bir listeyle başla. Hedeflere, alışkanlıklara ve değerlendirmelere kendi hızında geç. Aşağıdakiler bu sayfa için çizildi, ekran görüntüsü değil.',
    shots: [
      ['today', 'Bugün', 'Tek anahtar görev, kısa bir odak listesi, alışkanlıkların ve “yarın 18:00”i anlayan hızlı ekleme.'],
      ['goals', 'Hedefler', 'Neden, kim olacağın, S.M.A.R.T. kontrolleri ve ölçülebilir ilerleme; 1–10 yıllık ufuklara göre.'],
      ['matrix', 'Görünümler', 'Akıllı öncelik, güne göre, Eisenhower matrisi, hedefe ve alana göre, artı “en hızlı önce” gibi sıralamalar: aynı işler, yeni açı.'],
      ['chat', 'Yapay zekâya sor', 'Sohbet ederek görev ekle, düzenle, bitir. Sohbetin önerdiği her değişiklik onayını bekler.'],
    ],
    listTitle: 'Kutudan çıkanlar',
    list: [
      '“Anahtar görev”li Bugün ekranı', 'Doğal dille hızlı ekleme (TR/EN)', 'Neden, kim olacağım ve S.M.A.R.T. içeren hedefler',
      'Ölçülebilir ilerleme ve adımlar', 'Affedici serili alışkanlıklar', 'Akıllı öncelik ve Eisenhower matrisi',
      'Akıllı, güne göre, matris, hedefe ve alana göre görünümler', 'Pusula: beni açanlar, beni kapatanlar, kendime kurallarım',
      'Haftalık değerlendirme', 'Odak zamanlayıcısı', 'İsteğe bağlı solan görevler', 'Hatırlatıcılar ve ana ekran widget’ı', 'Koyu ve açık temalar', 'Kendi anahtarınla isteğe bağlı yapay zekâ',
    ],
  },
  phones: {
    today: {
      day: 'Perşembe', title: 'Bugün', keyLabel: 'Anahtar görev', key: '3. bölümün taslağı', keyTag: 'Kitabımı yaz · 5 y',
      focus: 'Odak', items: [['Yarını bu akşam planla', true], ['Pazar için babamı ara', false], ['20 dakika koşu', false]],
      goalLabel: 'Yarı maraton · 1 y', habit: 'Sabah sayfaları', streak: '12 gün', add: 'annemi yarın 18:00’de ara #aile', chips: ['Yarın 18:00', 'Aile'],
    },
    goals: {
      title: 'Hedefler', tabs: ['1 y', '3 y', '5 y', '10 y'], goal: 'Yarı maraton koş', why: 'Neden', whyText: 'Kırkımda güçlü ve hafif hissetmek.',
      become: 'Kim olacağım', becomeText: 'Kendine verdiği sözü tutan biri.', progress: '21 km’nin 13’ü',
      steps: [['Durmadan 5 km koş', true], ['Bahar koşusuna kaydol', false], ['Her pazar uzun koşu', false]],
    },
    matrix: {
      title: 'Eisenhower', q: [['Hemen yap', 'Vergi formu', 'Ev sahibine dön'], ['Planla', 'Kursa kaydol', 'Tatili planla'], ['Devret', 'Musluğu tamir'], ['Bırak', 'Sonsuz kaydırma', 'Uygulamaları düzenle']],
    },
    chat: {
      title: 'Yapay zekâya sor', via: 'Claude · senin anahtarın', user: 'Listemi en yüksek getiriye göre sırala.',
      ai: 'Olası getiriye göre sıra:', order: ['Portfolyoyu bitir', 'Eski 3 müşteriye yaz', 'Masayı topla'],
      user2: 'Şimdi ne yapmalıyım?', ai2: '3. bölümün taslağı. Anahtar görevin bu ve bir saatin boş.',
      apply: 'Tamam', keep: 'Akıllıya dön', foot: 'Sıralama yalnızca görünümü değiştirir. Sohbet düzenlemeleri onayını bekler',
    },
  },
  ai: {
    eyebrow: '04 · İsteğe bağlı yapay zekâ',
    h2: 'Anahtar senin. <span class="se">Veri de senin.</span>',
    lead: 'Bir anahtar eklemedikçe yapay zekâ kapalıdır. Eklersen düşünmenin zor olduğu yerlerde yardım eder: hedefi biçimlendirmek, parçalara bölmek, sıradakini seçmek.',
    can: [
      'Bir görevi S.M.A.R.T. yap', 'Hedefi adımlara böl', 'Listeni önceliklendir', 'Düz cümleyle istediğin ölçüte göre sırala: “en prestijli önce”, “en yüksek getiri”',
      'Görevleri alanlara ayır', 'Sohbetle görev ekle, düzenle, bitir; önce senin onayınla', 'Haftanı sohbette konuş', '“Şimdi ne yapmalıyım?” sorusunu yanıtla',
    ],
    providersTitle: 'Desteklenenler',
    providers: ['OpenAI', 'Anthropic Claude', 'Google Gemini', 'OpenRouter', 'Groq', 'Mistral', 'DeepSeek', 'xAI', 'Together', 'Perplexity', 'Ollama (yerel)', 'LM Studio (yerel)', 'OpenAI uyumlu her adres'],
    flow: { phone: 'Telefonun', phoneSub: 'anahtar cihazda saklanır', provider: 'Seçtiğin sağlayıcı', providerSub: 'doğrudan HTTPS isteği', us: 'Bizim sunucumuz', usSub: 'yok, hiç olmadı' },
    note: 'Anahtarın telefonundan yalnızca seçtiğin sağlayıcıya ulaşmak için çıkar. Ollama ya da LM Studio ile yerel bir model kullanırsan hiçbir şey ağından dışarı çıkmaz.',
  },
  tiny: {
    eyebrow: '05 · Minik ve evrensel',
    h2: 'Bir fotoğraftan küçük. <span class="se">Neredeyse her telefonda.</span>',
    lead: 'Sürüm 2.0 hiçbir üçüncü taraf kütüphane kullanılmadan baştan yazıldı. Göz açıp kapayıncaya kadar kurulur, anında açılır, depolamana dokunmaz.',
    old: 'Sürüm 1', oldSize: '3,2 MB', now: 'Sürüm 2.0', nowSize: '300 KB altı', barsLabel: 'Uygulama boyutu',
    rangeTitle: 'Android 4.0’dan Android 16’ya', rangeSub: 'minSdk 14 · targetSdk 36; 2011 telefonlarından bu yılın amiral gemilerine.',
    stats: [['0', 'üçüncü taraf kütüphane'], ['%100', 'çevrimdışı çalışır'], ['2', 'dil: Türkçe, English'], ['0', 'hesap gereksinimi']],
  },
  privacy: {
    eyebrow: '06 · Gizlilik',
    h2: 'Hedeflerin <span class="se">yalnızca senin.</span>',
    items: [
      ['Cihazında kalır', 'Görevler, hedefler ve notlar telefonunda saklanır. Kayıt yok, bulut kopyası yok.'],
      ['Kimse izlemiyor', 'Reklam yok, analitik yok, takip SDK’sı yok. Saklanacak kütüphane bile yok.'],
      ['İncelemeye açık', 'Kodun her satırı herkese açık. Oku, kendin derle ya da güvendiğin birine baktır.'],
      ['Bu site de öyle', 'Çerez yok; başka sunuculardan yazı tipi ya da betik yok. Sadece tema tercihin kendi tarayıcında saklanır. Sayfayı barındıran GitHub standart sunucu kayıtları tutabilir.'],
    ],
  },
  builder: {
    eyebrow: '07 · Hemen dene',
    h2: 'Bir hedefi <span class="se">burada kur.</span>',
    lead: 'Uygulamadan küçük bir tadımlık. Hedefini biçimlendir, nedenini ekle, kartı kopyala. Her şey tarayıcında çalışır; hiçbir şey gönderilmez ya da kaydedilmez.',
    more: 'Tam sayfa hedef oluşturucuyu aç',
  },
  gb: {
    legend1: 'Hedef', legend2: 'S.M.A.R.T. hâle getir', legend3: 'Nedenlerin',
    goal: 'Ne istiyorsun?', goalPh: 'Yarı maraton koşmak',
    horizon: 'Ufuk', horizons: [['1', '1 yıl'], ['3', '3 yıl'], ['5', '5 yıl'], ['10', '10 yıl']],
    s: 'Belirgin', sHint: 'Tam olarak ne? Nerede, kiminle?', sPh: 'Nisan’daki şehir yarı maratonunu bitirmek',
    m: 'Ölçülebilir', mHint: 'Bittiğini nasıl anlayacaksın?', mPh: '21,1 km, 2 sa 15 dk altında',
    a: 'Ulaşılabilir', aHint: 'Bu hafta atabileceğin ilk adım ne?', aPh: 'Bu hafta üç kolay 5 km koşu',
    r: 'Anlamlı', rHint: 'Hayatının büyük resmine nasıl oturuyor?', rPh: 'Ailem için sağlıklı olmanın bir parçası',
    t: 'Tarihli', tHint: 'Ne zamana kadar?',
    why: 'Neden önemli?', whyPh: 'Kırkımda güçlü ve hafif hissetmek istiyorum.',
    become: 'Kim olacaksın?', becomePh: 'Kendine verdiği sözü tutan biri.',
    copy: 'Hedefi kopyala', copied: 'Kopyalandı. İstediğin yere yapıştır.', copyFail: 'Metni seçip elle kopyala.', reset: 'Baştan başla',
    score: '8 parçadan {n} tanesi dolu', days: '{n} gün kaldı', day: '1 gün kaldı', today: 'Son gün bugün', past: 'Bu tarih geçti',
    tWhy: 'Neden', tBecome: 'Kim olacağım', tBy: 'Son tarih', tMade: 'The Key hedef oluşturucu ile yapıldı',
    cardLabel: 'Hedef kartın', empty: 'Hedefin burada belirecek',
  },
  builderExtra: {
    h1: 'S.M.A.R.T. hedef oluşturucu',
    lead: 'Bir dileği bu hafta başlayabileceğin bir hedefe dönüştür. Bildiğin kadarını doldur; kart sen yazdıkça güncellenir. Tamamen tarayıcında çalışır: hiçbir şey gönderilmez, hiçbir şey kaydedilmez.',
    tipsTitle: 'Tutunan bir hedef nasıl yazılır',
    tips: [
      ['Nedenle başla', 'Zor günleri mümkün kılan nedenlerdir. Neden zayıfsa hedef de zayıf kalır.'],
      ['Belirgin ol', '“Forma gireceğim” bir ruh hâlidir. “Nisan’daki yarı maratonu koşacağım” bir plandır.'],
      ['Bir sayı seç', 'Ölçü, ne zaman bittiğini ve ne kadar yol aldığını söyler.'],
      ['İlk adımı bul', 'Bu hafta başlayamıyorsan, başlayabileceğin kadar küçük parçalara böl.'],
      ['Hayatına bağla', 'Anlamlı bir hedef, diğer planlarınla aynı yöne çeker.'],
      ['Tarih koy', 'Son tarih “bir gün”ü, geriye doğru planlanabilir bir takvime çevirir.'],
      ['Kim olacağını adlandır', 'Dönüştüğün insan, bitiş çizgisinden sonra da kalan ödüldür.'],
    ],
    cta: 'The Key ile takip et',
    ctaLead: 'Hedefler, adımlar, ilerleme ve değerlendirmeler; bir fotoğraftan küçük, ücretsiz bir uygulamada.',
  },
  faq: {
    eyebrow: '08 · Sorular',
    h2: 'Sık sorulanlar',
    items: [
      ['The Key gerçekten ücretsiz mi?', 'Evet. Ücretsiz ve açık kaynak; reklam, uygulama içi satın alma, abonelik ya da takip yok. İşine yararsa GitHub’da bir yıldız ya da Discussions’ta güzel bir söz fazlasıyla yeter.'],
      ['Nasıl kurarım?', '<a href="https://github.com/theomgdev/The_Key/releases/latest">Son sürümden</a> APK’yı indir ve telefonunda aç. Android bir kereye mahsus tarayıcından ya da dosya yöneticinden kuruluma izin vermeni isteyebilir. Yeni sürümlerin kendiliğinden gelmesi için depoyu <a href="https://github.com/ImranR98/Obtainium">Obtainium</a>’a ekle.'],
      ['Hangi telefonlarda çalışır?', 'Android 4.0’dan (Ice Cream Sandwich, 2011) Android 16’ya kadar her şeyde. Uygulama 300 KB’ın altında; eski ya da depolaması az telefonlarda da rahat eder.'],
      ['Hesap ya da internet gerekir mi?', 'Hayır. The Key tamamen çevrimdışı çalışır ve verini cihazında tutar. İnternet yalnızca kendi anahtarınla yapay zekâyı açarsan kullanılır.'],
      ['Yapay zekâ ücretli mi?', 'The Key hiçbir ücret almaz. Bulut sağlayıcı kullanırsan kendi anahtarınla o sağlayıcının fiyatlarına tabi olursun; çoğunun ücretsiz katmanı var. Ollama ya da LM Studio ile yerel modeller ücretsizdir.'],
      ['API anahtarım nereye gidiyor?', 'Telefonunda saklanır ve yalnızca seçtiğin sağlayıcıya doğrudan gönderilir. Arada bizim bir sunucumuz yok, çünkü hiç sunucumuz yok.'],
      ['Hangi diller destekleniyor?', 'Türkçe ve İngilizce; doğal dille hızlı ekleme ikisinde de çalışır. Yeni çevirilere kapımız açık; nasıl yardım edebileceğin aşağıda.'],
      ['Nasıl yardım edebilirim?', 'Hata bildir, fikir öner, çeviri yap ya da kod gönder. Her şey GitHub’da, herkesin gözü önünde.'],
    ],
  },
  community: {
    eyebrow: '09 · Topluluk',
    h2: 'Açıkta inşa ediliyor. <span class="se">Gel, birlikte yapalım.</span>',
    lead: 'The Key’i kullananlar şekillendiriyor. Her fikir, hata bildirimi ve çeviri bir sonraki kapıyı açmayı kolaylaştırır.',
    cards: [
      ['https://github.com/theomgdev/The_Key', 'Kaynak kod', 'Oku, çatalla, derle. Yıldızlar başkalarının bulmasına yardım eder.'],
      ['https://github.com/theomgdev/The_Key/discussions', 'Tartışmalar', 'Fikirler, sorular, nasıl planladığını göster.'],
      ['https://github.com/theomgdev/The_Key/issues', 'Hata bildirimleri', 'Bir hata mı buldun? Ne olduğunu anlat.'],
      ['https://github.com/theomgdev/The_Key/wiki', 'Wiki', 'Rehberler, yöntemin ayrıntıları, ipuçları.'],
    ],
  },
  final: { h2: 'Bir sonraki kapın <span class="se">bir adım ötede.</span>', lead: 'Ücretsiz, minik, gizli. Bir dakikadan kısa sürede kur.' },
  footer: {
    tagline: 'Hedeflediğin hayatın anahtarı.',
    cols: [
      ['Uygulama', [['https://github.com/theomgdev/The_Key/releases/latest', 'APK’yı indir'], ['https://github.com/theomgdev/The_Key', 'Kaynak kod'], ['https://github.com/theomgdev/The_Key/releases', 'Sürüm notları'], ['@builder', 'Hedef oluşturucu'], ['@privacy', 'Gizlilik politikası']]],
      ['Topluluk', [['https://github.com/theomgdev/The_Key/discussions', 'Tartışmalar'], ['https://github.com/theomgdev/The_Key/wiki', 'Wiki'], ['https://github.com/theomgdev/The_Key/issues', 'Hata bildir']]],
    ],
    small: 'Bağımsız, açık kaynak bir proje. Jim Rohn ya da mirasıyla bağı yoktur. Android, Google LLC’nin ticari markasıdır.',
    made: '<a href="https://theomgdev.github.io/tr/">Cahit Karahan</a> · <a href="https://theomgdev.github.io/tr/projeler/the-key/">Uygulamanın hikâyesi</a>',
  },
  notFound: { title: 'Sayfa bulunamadı · The Key', h1: 'Bu kapı kilitli.', lead: 'Aradığın sayfa burada değil. Taşınmış olabilir.', back: 'Ana sayfaya dön' },
};
