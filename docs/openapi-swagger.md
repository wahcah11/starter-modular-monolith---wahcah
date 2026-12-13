# Akses Swagger UI dan OpenAPI

Dokumen ini menjelaskan cara membuka Swagger UI serta mengambil dokumentasi OpenAPI dalam format JSON dan YAML.

Contoh di bawah mengasumsikan aplikasi berjalan di `http://localhost:8080`. Ganti host dan port sesuai konfigurasi Anda.

## 1. Menjalankan Aplikasi

Untuk dev, siapkan `.env` dari `.env.example` dan isi `JWT_SECRET` (lihat `docs/jwt-usage.md`). Profile `dev` adalah default:

```powershell
Copy-Item .env.example .env
# Edit .env dan isi JWT_SECRET
```

Database MySQL juga harus aktif. Lalu jalankan aplikasi:

```powershell
.\gradlew.bat bootRun
```

Swagger UI aktif di profile `dev` dan dinonaktifkan di profile `prod`. Endpoint OpenAPI tetap tersedia di prod.

## 2. Swagger UI

| URL | Keterangan |
|---|---|
| `http://localhost:8080/swagger-ui.html` | Alamat utama. Otomatis diarahkan (redirect) ke `/swagger-ui/index.html` |
| `http://localhost:8080/swagger-ui/index.html` | Swagger UI langsung |

Di Swagger UI, tersedia dropdown untuk memilih dokumentasi:

- **Basic Monolith API**: seluruh endpoint aplikasi (`/v3/api-docs`).
- **Identity and Access Management**: hanya endpoint IAM (`/v3/api-docs/iam`).

### Menggunakan token di Swagger UI

Endpoint yang diproteksi membutuhkan token JWT:

1. Jalankan `POST /api/iam/auth/login` dari Swagger UI, lalu salin nilai `accessToken`.
2. Klik tombol **Authorize** di kanan atas.
3. Isi kolom dengan token saja, tanpa kata `Bearer`.
4. Klik **Authorize**, lalu gunakan endpoint lain.

## 3. OpenAPI Format JSON

| URL | Keterangan |
|---|---|
| `http://localhost:8080/v3/api-docs` | Seluruh endpoint aplikasi |
| `http://localhost:8080/v3/api-docs/iam` | Hanya endpoint IAM |

Contoh pengambilan dengan `curl`:

```bash
curl http://localhost:8080/v3/api-docs
curl http://localhost:8080/v3/api-docs/iam -o iam-openapi.json
```

Untuk PowerShell:

```powershell
Invoke-RestMethod http://localhost:8080/v3/api-docs/iam | ConvertTo-Json -Depth 20
```

Dokumen JSON bisa diimpor ke Postman (**Import → Link** atau **Import → File**), Insomnia, atau generator client OpenAPI.

## 4. OpenAPI Format YAML

Springdoc juga menyediakan versi YAML dengan menambahkan `.yaml` pada path:

| URL | Keterangan |
|---|---|
| `http://localhost:8080/v3/api-docs.yaml` | Seluruh endpoint aplikasi (YAML) |
| `http://localhost:8080/v3/api-docs/iam.yaml` | Hanya endpoint IAM (YAML) |

```bash
curl http://localhost:8080/v3/api-docs.yaml -o openapi.yaml
```

## 5. OpenAPI Format XML

Springdoc **tidak menyediakan format XML secara default**. Endpoint di atas hanya mengembalikan JSON dan YAML.

Jika format XML benar-benar dibutuhkan, diperlukan konfigurasi tambahan (misalnya dependency `jackson-dataformat-xml` dan konversi respons), yang belum diterapkan di proyek ini.

## 6. Ringkasan Endpoint Dokumentasi

| Tujuan | URL |
|---|---|
| Swagger UI | `/swagger-ui.html` atau `/swagger-ui/index.html` |
| OpenAPI JSON (semua) | `/v3/api-docs` |
| OpenAPI JSON (IAM) | `/v3/api-docs/iam` |
| OpenAPI YAML (semua) | `/v3/api-docs.yaml` |
| OpenAPI YAML (IAM) | `/v3/api-docs/iam.yaml` |
| OpenAPI XML | Tidak tersedia |

## 7. Akses Publik

Endpoint dokumentasi bersifat publik dan tidak memerlukan token. Di profile `prod`, Swagger UI dinonaktifkan sehingga hanya endpoint OpenAPI yang tersedia:

- `/v3/api-docs/**`
- `/swagger-ui.html`
- `/swagger-ui/**`

Endpoint API lain tetap membutuhkan token, kecuali yang diberi anotasi `@Public` (lihat `docs/jwt-usage.md`).

## 8. Troubleshooting

| Gejala | Kemungkinan penyebab |
|---|---|
| Halaman tidak bisa dibuka | Aplikasi belum berjalan atau port berbeda dari 8080 |
| Swagger menampilkan 401 untuk dokumentasi | Konfigurasi keamanan belum memberi akses publik ke `/v3/api-docs/**` |
| Dropdown hanya menampilkan satu dokumentasi | Konfigurasi group springdoc tidak terbaca. Periksa `springdoc.group-configs` di `application.properties` |
| Endpoint diproteksi mengembalikan 401 di Swagger | Token belum diisi melalui tombol **Authorize**, atau token sudah kedaluwarsa |
