# Self-Healing API Test & Validation Showcase

Bu proje, Spring Boot tabanlı basit bir kullanıcı kayıt/giriş uygulaması ve bu uygulamanın API değişikliklerine dinamik olarak uyum sağlayabilen (Self-Healing / Kendi Kendini İyileştiren) entegrasyon test yapısını sergilemektedir.

## Proje Hakkında

Geleneksel entegrasyon testlerinde, API modellerine (DTO) yeni bir zorunlu alan eklendiğinde veya mevcut bir alanın adı/tipi değiştiğinde test kodları çöker ve manuel müdahale gerektirir. 

Bu projede yer alan **Self-Healing (Kendi Kendini İyileştirme) Test Motoru**, API şemasını (`/v3/api-docs`) dinamik olarak analiz ederek modeldeki değişiklikleri otomatik tespit eder, geçerli sahte veriler (dummy data) üretir ve testi bozmadan istek gövdesini runtime'da yeniden şekillendirir.

---

## 📁 Proje Yapısı

```text
├── pom.xml                                   # Proje bağımlılıkları (Spring Boot, Validation, SpringDoc OpenAPI)
├── users.csv                                 # Kullanıcı verilerinin kaydedildiği yerel veri tabanı (CSV formatında)
├── README.md                                 # Proje dokümantasyonu
└── src
    ├── main/java/com/example/selfhealing
    │   ├── SelfHealingApplication.java       # Spring Boot ana giriş noktası
    │   ├── controller
    │   │   └── UserRegistrationController.java # Kayıt ve giriş API endpointleri
    │   ├── dto
    │   │   ├── LoginRequest.java             # Giriş istek şeması
    │   │   └── RegistrationRequest.java       # Kayıt istek şeması (Validation kısıtları içerir)
    │   └── service
    │       └── CsvStorageService.java        # Yansıma (Reflection) ile CSV tabanlı depolama servisi
    │
    └── test/java/com/example/selfhealing
        ├── SelfHealingTestRunner.java        # Dinamik şema keşfi yapan Self-Healing test sınıfı
        └── RegistrationValidationTest.java  # Yaş kısıtlamalarını doğrulayan entegrasyon testleri
```

---

## 🛠️ Kurulum ve Çalıştırma

### Gereksinimler
* Java 17 veya üzeri
* Maven 3.x

### Projeyi Derleme
```bash
mvn clean compile
```

### Testleri Çalıştırma
```bash
mvn test
```

---

## ⚡ Self-Healing Test Motoru Nasıl Çalışır?

`SelfHealingTestRunner`, API test gövdelerini statik (hardcoded) olarak tanımlamak yerine şu akışı izler:

1. **Şema Keşfi:** Spring Boot uygulaması ayağa kalktıktan sonra `/v3/api-docs` endpoint'ine istek atılarak güncel OpenAPI şeması çekilir.
2. **DTO Analizi:** `RegistrationRequest` nesnesine ait tüm güncel alanlar (örneğin yeni eklenen `age` alanı) ve veri tipleri şema üzerinden dinamik olarak okunur.
3. **Akıllı Veri Üretimi:** Alan adlarına ve tiplerine göre (`string`, `integer`, `boolean`) kısıtlamalara uygun (ör. `age` için 123) rastgele veriler üretilir.
4. **Dinamik İstek Gönderimi:** Üretilen dinamik gövde ile API çağrısı gerçekleştirilir.

Bu sayede, `RegistrationRequest` sınıfına yeni bir alan eklediğinizde test kodunda **hiçbir değişiklik yapmanıza gerek kalmadan** testler başarıyla çalışmaya devam eder.
