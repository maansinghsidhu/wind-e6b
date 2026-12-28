# Gizlilik Politikası — WindE6B

**Yürürlük Tarihi:** 28 Aralık 2026  
**Geliştirici:** Northfield Software LTD (Maani Singh)  
**Adres:** 89 Queens Head Road, Birmingham, UK  
**İletişim:** maanindersinghsidhu@gmail.com  

## 1. Çevrimdışı Öncelikli Çalışma &amp; Yerel Depolama
WindE6B, tüm E6B rüzgar üçgeni hesaplamalarını, pist yanal rüzgar ayrıştırmasını, ISA yoğunluk/basınç irtifası matematiğini ve ICAO METAR/TAF çözümlemesini cihazınızda %100 yerel olarak gerçekleştirir. Uçak profilleri, seyir günlüğü etapları ve çözülen METAR geçmişi, cihazınızdaki yerel bir Room veritabanında ve DataStore tercihlerinde saklanır.

## 2. İsteğe bağlı Bulut Senkronizasyonu &amp; Google ile Giriş Yapma
Google ile giriş yapmak tamamen isteğe bağlıdır. Cihazlar arasında uçak profillerini ve seyir günlüklerini senkronize etmek için giriş yapmayı seçerseniz WindE6B, senkronize edilmiş uçuş planlama kayıtlarınızı yalnızca özel sahip kapsamlı Bulut Firestore yolunuzda (`/users/{uid}/...`) saklamak için Google Credential Manager ve Firebase Kimlik Doğrulama (Identity Platform kiracısı `wind-e6b-arzxg`) kullanır.

## 3. İsteğe bağlı Yapay Zeka Uçuş Öncesi Brifingcisi
Pro Yapay Zeka Uçuş Öncesi Hava Durumu &amp; Sözlü Sınav Çalıştırıcısını tetiklediğinizde, yapıştırdığınız METAR/TAF dizesi ve rota özeti, yalnızca hava durumu risk özetinizi ve sözlü hazırlık sorularınızı oluşturmak için Firebase Yapay Zeka Mantığına (`gemini-2.5-flash`) gönderilir. Hiçbir kişisel tanımlayıcı veya konum telemetrisi iletilmez.

## 4. İzinler &amp; Reklamlar
WindE6B sıfır hassas çalışma zamanı izni (konum, kamera, mikrofon veya rehber erişimi yok) talep eder ve sıfır reklam veya üçüncü taraf reklam izleyicisi görüntüler.

## 5. Veri Silme
Uygulama içinde yerel etapları ve profilleri istediğiniz zaman silebilir, Ayarlar'dan çıkış yapabilir veya `maanindersinghsidhu@gmail.com` adresine e-posta göndererek senkronize edilmiş bulut verilerinin silinmesini isteyebilirsiniz.
