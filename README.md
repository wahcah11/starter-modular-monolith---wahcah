# Basic Monolith

Starter project berbasis **modular monolith** dengan Spring Boot (Kotlin) dan MySQL. Aplikasi dideploy sebagai satu unit, tetapi dibagi menjadi modul-modul yang terisolasi. Setiap modul hanya dapat diakses modul lain melalui interface kontrak.

## Daftar Isi

- [Arsitektur](#arsitektur)
- [Struktur Modul](#struktur-modul)
- [Aturan Modul](#aturan-modul)
- [Database First](#database-first)
- [Prasyarat](#prasyarat)
- [Konfigurasi](#konfigurasi)
- [Menjalankan Aplikasi](#menjalankan-aplikasi)
- [Menjalankan Tes](#menjalankan-tes)
- [Dokumentasi Lanjutan](#dokumentasi-lanjutan)

## Arsitektur

```
aplikasi (root) ──► iam ──► iam-client
                     │
                     └──► common ──► iam-client
```

- `iam` dan `common` **tidak** boleh bergantung satu sama lain secara melingkar.
- `iam-client` dan `common` tidak boleh bergantung pada `iam`.

## Struktur Modul

| Modul | Fungsi |
|---|---|
| `src/` | Aplikasi utama (`BasicmonolithApplication`, `OpenApiConfig`) |
| `common/` | Kode bersama: keamanan JWT, exception umum, `ApiErrorResponse` |
| `iam/` | Implementasi modul Identity and Access Management (user, role, permission) |
| `iam-client/` | Kontrak (interface dan DTO) untuk modul IAM |

Pola untuk modul baru:

```
<modul>/                  → implementasi modul
<modul>-client/           → kontrak, hanya jika modul lain perlu memanggilnya
```

## Aturan Modul

1. **Modul tidak boleh mengakses entity, repository, atau service milik modul lain.**
2. Komunikasi antar modul hanya melalui interface di modul `*-client`.
3. Setiap modul menyembunyikan detail internalnya (entity, repository, service).
4. Kode yang dipakai banyak modul ditaruh di `common`.

Contoh yang benar:

```kotlin
import com.wahcah.basicmonolith.iam.client.IamAccessClient
```

Contoh yang salah:

```kotlin
import com.wahcah.basicmonolith.iam.entity.UserEntity
import com.wahcah.basicmonolith.iam.repository.UserRepository
```

## Database First

Project ini menggunakan pendekatan **database first**. Skema dibuat lebih dulu melalui file SQL, lalu entity JPA mengikuti tabel tersebut.

### Aturan

1. **Migrasi ditulis manual** sebagai file SQL di `<modul>/src/main/resources/db/migration/`.
2. **Penamaan file**: `V<nomor>__<deskripsi>.sql`, contoh `V1__create_iam_users_table.sql`. Nomor berurutan per modul.
3. **Eksekusi dilakukan manual** sesuai urutan nomor. Flyway tidak digunakan.
4. **File yang sudah pernah dijalankan tidak boleh diubah.** Untuk perubahan, buat file baru dengan nomor berikutnya.
5. **Tidak ada `FOREIGN KEY`.** Relasi antar tabel berupa kolom ID biasa, misalnya `role_id` dan `user_id`.
6. **Integritas data dijaga di service**, bukan di database. Service memastikan data yang dirujuk ada sebelum menyimpan relasi, dan membersihkan relasi saat data dihapus.
7. **Index dibuat manual** pada kolom yang sering dicari, karena tanpa foreign key database tidak membuat index otomatis.
8. **`spring.jpa.hibernate.ddl-auto=validate`** memastikan entity cocok dengan tabel saat aplikasi start. Jika tidak cocok, aplikasi gagal start.

### Alasan

- Modul tetap terisolasi, dan database tidak mengikat modul satu dengan lainnya.
- Perubahan data lintas modul lebih fleksibel.
- Konsekuensinya, data bisa menjadi yatim jika service lupa membersihkan relasi. Karena itu aturan 6 wajib diikuti.

## Prasyarat

- **JDK 25**
- **MySQL 8** atau yang kompatibel, dengan database yang sudah dibuat
- Gradle tidak perlu dipasang, cukup gunakan wrapper (`gradlew` / `gradlew.bat`)

## Konfigurasi

Konfigurasi utama diambil dari `src/main/resources/application.properties`. Profile `dev` aktif secara default dan membaca `.env` di direktori kerja project. Profile `prod` tidak membaca `.env`; nilai sensitif harus diberikan sebagai environment variable oleh platform deployment atau secret manager.

Environment variable dari OS, IDE, container, atau secret manager memiliki prioritas di atas nilai dalam `.env`.

| Variabel | Default | Wajib di prod? | Keterangan |
|---|---|---|---|
| `DB_HOST` | `localhost` | Tidak | Host MySQL |
| `DB_PORT` | `3306` | Tidak | Port MySQL |
| `DB_NAME` | `basicmonolith` | Tidak | Nama database |
| `DB_USERNAME` | `root` | Tidak | Username database |
| `DB_PASSWORD` | _(kosong)_ | Sesuai setup DB | Password database |
| `JWT_SECRET` | **wajib** | **Ya** | Secret untuk menandatangani JWT. Minimal 32 byte; tidak ada default. |
| `JWT_EXPIRATION` | `PT1H` | Tidak | Masa berlaku token (format ISO-8601 Duration) |
| `IAM_ACCESS_CACHE_TTL` | `PT5M` | Tidak | Masa berlaku cache hak akses IAM |
| `SPRING_PROFILES_ACTIVE` | `dev` | Ya untuk prod | Profile aplikasi: `dev` atau `prod`. |

### Profile `dev` (default)

Salin template lalu isi nilai lokal. `.env` dibaca otomatis oleh Spring Boot saat profile `dev` aktif, tanpa library atau kode Kotlin tambahan.

```powershell
Copy-Item .env.example .env
# Edit .env dan ganti JWT_SECRET serta DB_PASSWORD sesuai kebutuhan
```

Format `.env` mengikuti format Java properties: tulis `KEY=value` tanpa tanda kutip. Jika `.env` belum ada, import bersifat opsional, tetapi aplikasi tetap memerlukan `JWT_SECRET`.

### Profile `prod`

Set `SPRING_PROFILES_ACTIVE=prod` dan berikan konfigurasi melalui environment variable atau secret manager. Jangan salin `.env` ke production. `JWT_SECRET` wajib tersedia dan minimal 32 byte. Swagger UI dinonaktifkan di profile ini; endpoint OpenAPI tetap tersedia.

Contoh PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE = "prod"
$env:DB_HOST = "db.example.internal"
$env:DB_NAME = "basicmonolith"
$env:DB_USERNAME = "basicmonolith_app"
$env:DB_PASSWORD = "password-dari-secret-manager"
$env:JWT_SECRET = "secret-acak-minimal-32-byte-dari-secret-manager"
java -jar build\libs\basicmonolith-0.0.1-SNAPSHOT.jar
```

Jangan commit nilai rahasia ke repository. File `.env` diabaikan Git; `.env.example` hanya berisi template.

## Menjalankan Aplikasi

### 1. Siapkan database

Buat database di MySQL:

```sql
CREATE DATABASE basicmonolith CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2. Jalankan migrasi SQL

Jalankan file SQL di `db/migration` secara berurutan per modul. Untuk modul `iam`:

1. `iam/src/main/resources/db/migration/V1__create_iam_users_table.sql`
2. `iam/src/main/resources/db/migration/V2__create_iam_access_control_tables.sql`
3. `iam/src/main/resources/db/migration/V3__seed_iam_data.sql`

### 3. Jalankan aplikasi

Siapkan file `.env` untuk dev jika belum dibuat:

```powershell
Copy-Item .env.example .env
# Edit .env, terutama JWT_SECRET dan DB_PASSWORD
```

Kemudian jalankan:

```powershell
.\gradlew.bat bootRun
```

Aplikasi berjalan di `http://localhost:8080` secara default.

## Menjalankan Tes

```powershell
.\gradlew.bat test
```

Untuk satu modul:

```powershell
.\gradlew.bat :iam:test
```

## Dokumentasi Lanjutan

| Dokumen | Isi |
|---|---|
| [`docs/panduan-modul-baru.md`](docs/panduan-modul-baru.md) | Panduan membuat modul baru, aturan layer, dan checklist |
| [`docs/jwt-usage.md`](docs/jwt-usage.md) | Autentikasi JWT dan sistem permission |
| [`docs/openapi-swagger.md`](docs/openapi-swagger.md) | Dokumentasi API dengan Swagger |

Swagger UI tersedia di `http://localhost:8080/swagger-ui.html` saat berjalan dengan profile `dev`; UI dinonaktifkan di profile `prod`.
