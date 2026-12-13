# Penggunaan JWT dan Permission

Dokumen ini menjelaskan cara kerja autentikasi JWT dan pengecekan permission di Basic Monolith, serta cara memakainya.

## 1. Konfigurasi

Untuk development, profile `dev` (default) membaca `.env` di root project. Salin `.env.example` menjadi `.env`, lalu isi secret. Untuk production, set nilai sebagai environment variable/secret manager dan aktifkan profile `prod`; `.env` tidak dibaca.

| Variable | Wajib | Default | Keterangan |
|---|---|---|---|
| `JWT_SECRET` | Ya | - | Secret untuk algoritma HS256. Minimal 32 byte. Aplikasi tidak akan start jika kosong atau terlalu pendek. |
| `JWT_EXPIRATION` | Tidak | `PT1H` | Masa berlaku token, format ISO-8601 (contoh: `PT15M`, `PT2H`). |
| `IAM_ACCESS_CACHE_TTL` | Tidak | `PT5M` | Lama permission user disimpan di cache. |

Contoh `.env` untuk dev:

```dotenv
JWT_SECRET=ganti-dengan-secret-panjang-minimal-32-karakter
JWT_EXPIRATION=PT1H
```

Di prod, set `SPRING_PROFILES_ACTIVE=prod`, `JWT_SECRET`, dan variabel lain yang diperlukan melalui environment deployment. `JWT_SECRET` minimal 32 byte dan tidak memiliki default.

Nilai tersebut dipetakan dari environment oleh `src/main/resources/application.properties`; di dev, Spring Boot mengimpor `.env` melalui `application-dev.properties`:

```properties
jwt.secret=${JWT_SECRET}
jwt.expiration=${JWT_EXPIRATION:PT1H}
iam.access-cache.ttl=${IAM_ACCESS_CACHE_TTL:PT5M}
```

## 2. Alur Autentikasi

1. Client mendaftar atau login melalui endpoint publik.
2. Saat login berhasil, server mengembalikan `accessToken` dan daftar `permissions` milik user.
3. Client mengirim token pada setiap request ke endpoint yang diproteksi dengan header:

   ```
   Authorization: Bearer <accessToken>
   ```

4. Server memverifikasi signature dan masa berlaku token.
5. Server memastikan user masih aktif melalui `IamAccessClient` (dengan cache) dan mengambil authorities dari claim `permissions` dalam JWT.
6. Jika user tidak ditemukan atau nonaktif (`is_active = false`), request ditolak dengan **401**.
7. Jika endpoint memakai `@RequirePermission`, server memastikan user memiliki seluruh permission yang diminta. Jika tidak, request ditolak dengan **403**.

Isi token memuat `sub` (ID user), `iat`, `exp`, dan claim `permissions` berupa array kode permission. Claim tersebut menjadi sumber authorities untuk request yang memakai token. Daftar permission juga dikembalikan sebagai field `permissions` pada respons login agar mudah digunakan frontend untuk menampilkan menu atau fitur. Frontend tidak boleh dijadikan penentu otorisasi; server tetap memeriksa permission pada endpoint.

Permission di dalam token merupakan snapshot saat login. Perubahan role atau permission tidak mengubah token yang sudah terbit; user perlu login kembali untuk memperoleh token dengan permission terbaru, atau menunggu token kedaluwarsa. User yang tidak aktif tetap ditolak saat token digunakan.

## 3. Endpoint Publik

Endpoint yang diberi anotasi `@Public` bisa diakses tanpa token.

Saat ini endpoint publik:

| Method | Path | Keterangan |
|---|---|---|
| POST | `/api/iam/auth/register` | Registrasi user baru |
| POST | `/api/iam/auth/login` | Login dan mendapatkan token |
| GET | `/v3/api-docs/**` | Dokumentasi OpenAPI |
| GET | `/swagger-ui.html`, `/swagger-ui/**` | Swagger UI |

Contoh penggunaan anotasi:

```kotlin
@Public
@PostMapping("/login")
fun login(@Valid @RequestBody request: LoginRequest): LoginResponse = authService.login(request)
```

Catatan: request ke endpoint publik yang membawa token **rusak atau kedaluwarsa** tetap ditolak 401.

## 4. Endpoint yang Membutuhkan Permission

Gunakan `@RequirePermission` dengan kode permission dalam format `modul.fitur.aksi`:

```kotlin
@GetMapping("/{roleId}")
@RequirePermission("iam.role.read")
fun getById(@PathVariable roleId: Long): RoleResponse = roleService.getById(roleId)
```

Endpoint tanpa `@Public` **dan** tanpa `@RequirePermission` tetap membutuhkan login (token valid), tetapi tidak mengecek permission tertentu.

Jika satu method membutuhkan lebih dari satu permission, semuanya harus dimiliki user:

```kotlin
@RequirePermission("inventory.product.read", "inventory.stock.read")
```

## 5. Daftar Permission IAM (Seed V3)

| Kode permission | Keterangan |
|---|---|
| `iam.role.create` | Membuat role |
| `iam.role.read` | Melihat role |
| `iam.role.update` | Mengubah role |
| `iam.role.delete` | Menghapus role |
| `iam.permission.create` | Membuat permission |
| `iam.permission.read` | Melihat permission |
| `iam.permission.update` | Mengubah permission |
| `iam.permission.delete` | Menghapus permission |
| `iam.user_role.read` | Melihat role milik user |
| `iam.user_role.assign` | Menambahkan role ke user |
| `iam.user_role.unassign` | Menghapus role dari user |
| `iam.role_permission.read` | Melihat permission milik role |
| `iam.role_permission.assign` | Menambahkan permission ke role |
| `iam.role_permission.unassign` | Menghapus permission dari role |

Role default dari seed:

- `ADMIN`: memiliki seluruh permission `iam.%`.
- `USER`: hanya memiliki permission `read` dasar (`iam.role.read`, `iam.permission.read`, `iam.user_role.read`, `iam.role_permission.read`). Role ini otomatis diberikan saat registrasi.

## 6. Contoh Penggunaan

### Registrasi

```bash
curl -X POST http://localhost:8080/api/iam/auth/register \
  -H "Content-Type: application/json" \
  -d '{"nama":"Budi Santoso","email":"budi@example.com","username":"budi.santoso","password":"rahasia123"}'
```

### Login

```bash
curl -X POST http://localhost:8080/api/iam/auth/login \
  -H "Content-Type: application/json" \
  -d '{"identifier":"budi.santoso","password":"rahasia123"}'
```

Contoh respons:

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "permissions": ["iam.permission.read", "iam.role.read"],
  "user": {
    "id": 1,
    "nama": "Budi Santoso",
    "email": "budi@example.com",
    "username": "budi.santoso"
  }
}
```

### Mengakses endpoint yang diproteksi

```bash
curl http://localhost:8080/api/iam/roles \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

## 7. Format Error

Semua error mengikuti format `ApiErrorResponse`:

```json
{
  "status": 401,
  "message": "Autentikasi diperlukan atau token tidak valid",
  "fieldErrors": {}
}
```

| Status | Kondisi |
|---|---|
| 401 | Token tidak ada, rusak, kedaluwarsa, user tidak ditemukan, atau user nonaktif |
| 403 | Token valid, tetapi permission yang dibutuhkan tidak dimiliki |

## 8. Cache Permission

Permission user disimpan di cache Caffeine dengan TTL `iam.access-cache.ttl`. Cache dihapus seluruhnya (`allEntries`) setiap kali terjadi perubahan pada:

- Assign atau unassign role ke user.
- Assign atau unassign permission ke role.
- Update atau delete role.
- Update atau delete permission.

Cache digunakan saat mengambil permission untuk menerbitkan token dan saat memeriksa status user. Perubahan permission melalui aplikasi menghapus cache, sehingga login berikutnya menerima permission terbaru. Token yang sudah diterbitkan tetap memuat snapshot lama hingga user login kembali atau token kedaluwarsa. Jika perubahan dilakukan langsung di database (di luar aplikasi), cache dapat menyimpan data lama hingga TTL habis atau aplikasi di-restart.

## 9. Menambahkan Permission Baru untuk Modul Lain

1. Tambahkan permission ke tabel `permissions` melalui endpoint `POST /api/iam/permissions` atau migrasi Flyway baru. Gunakan format `modul.fitur.aksi`.
2. Berikan permission ke role yang sesuai melalui `PUT /api/iam/roles/{roleId}/permissions/{permissionId}`.
3. Tambahkan `@RequirePermission("kode.permission")` pada endpoint modul tersebut.

Modul baru tidak perlu mengimplementasikan logika JWT. Cukup gunakan anotasi `@Public` atau `@RequirePermission`.

## 10. Lokasi Kode

| Komponen | Lokasi |
|---|---|
| Anotasi `@Public`, `@RequirePermission` | `common/.../common/security/` |
| Konfigurasi keamanan dan filter | `common/.../common/security/SecurityConfig.kt` |
| Pembuatan token | `common/.../common/security/JwtTokenService.kt` |
| Pengecekan permission | `common/.../common/security/PermissionCheckInterceptor.kt` |
| Interface akses untuk modul lain | `iam-client/.../iam/client/IamAccessClient.kt` |
| Implementasi akses dan cache | `iam/.../iam/service/IamAccessClientImpl.kt` |
