KUR'AN-I KERIM - TAM PROJE (v5 - SON SURUM)

Yapilan Kontroller ve Duzeltmeler:
1. Uygulama Adi: Tum yapilandirma (capacitor.config.json, strings.xml, bildirimler, basliklar) "Kur'an-ı Kerim" olarak ayarlandi.
2. Java Import Duzeltmesi: HafizPlayerPlugin.java icindeki eksik "import android.content.Context;" eklendi (derleme hatasi onlendi) ve paket adi com.yusuf.kuranikerim olarak tum Java ve Manifest dosyalarinda esitlendi.
3. Capacitor Web Dizini: "webDir": "www" olarak ayarlandi, index.html ve quran.json senkronizasyonu duzeltildi.
4. GitHub Actions Guncellemesi: Node 22 ve setup-java@v5 kullanilarak tum deprecated uyarilari giderildi.
5. Ozellikler: Arama cubugu, Sayfa ve Ayet numarasi takibi, Arapca yazi boyutu (A- / A+ / Kaydirici), Maher Al Muaiqly / Islam Suphi / Mishary secimi, sure bazli cevrimdisi ses indirme, erkek sesiyle Acilis Duasi / Meal / Tecvit okuma, 5 butonlu alt menu (Ana Sayfa, Tecvit, Tarih, Ezan Vakti, Ayarlar).

Kullanim:
1. ZIP icindeki tum dosyalari GitHub deponuza yukleyin (.github/workflows/main.yml dosyasinin tam yolunda olduguna dikkat edin).
2. GitHub Actions sekmesinden derlemenin tamamlanmasini bekleyin.
3. Yesil tik ciktiktan sonra Artifacts veya Releases bolumunden Kuran-i-Kerim.apk dosyasini indirip kurun.
