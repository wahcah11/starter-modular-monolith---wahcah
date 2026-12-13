# Panduan Pembuatan Modul Baru

Dokumen ini adalah pedoman untuk membuat modul baru di Basic Monolith. Panduan ini berlaku untuk seluruh tim yang menggunakan starter ini.

Baca juga:
- `docs/jwt-usage.md`: autentikasi dan permission.
- `docs/openapi-swagger.md`: dokumentasi API.

## 1. Konsep Modular Monolith

Basic Monolith adalah **modular monolith**. Aplikasi dideploy sebagai satu unit, tetapi dibagi menjadi modul-modul yang berdiri sendiri.

Aturan utama:

1. **Modul tidak boleh mengakses entity, repository, atau service milik modul lain secara langsung.**
2. Komunikasi antar modul hanya melalui **interface kontrak** di modul `*-client`.
3. Setiap modul menyembunyikan detail internalnya (entity, repository, service).
4. Kode yang dipakai banyak modul (keamanan, exception umum, response umum) ditaruh di `common`.

Struktur modul saat ini:

```
basicmonolith/
├── src/                    → aplikasi utama (BasicmonolithApplication, OpenApiConfig)
├── common/                 → kode bersama: keamanan JWT, exception umum, ApiErrorResponse
├── iam-client/             → kontrak (interface dan DTO) untuk modul IAM
├── iam/                    → implementasi modul IAM
└── <modul-baru>/           → modul yang akan Anda buat
    └── <modul-baru>-client/ → kontrak (opsional, jika modul lain perlu memanggilnya)
```

Arah dependency:

```
aplikasi (root) ──► iam ──► iam-client
                     │
                     └──► common ──► iam-client
```

Modul `iam-client` dan `common` tidak boleh bergantung pada `iam`. Dengan begitu tidak ada dependency melingkar.

### Contoh yang benar

Modul `inventory` perlu tahu apakah user aktif dan punya permission tertentu. Ia **tidak** membaca tabel `users` atau `user_roles`. Ia memanggil interface:

```kotlin
// inventory memakai kontrak dari iam-client
import com.wahcah.basicmonolith.iam.client.IamAccessClient

class StockService(private val iamAccessClient: IamAccessClient) { ... }
```

### Contoh yang salah

```kotlin
// JANGAN: inventory mengimpor entity atau repository milik iam
import com.wahcah.basicmonolith.iam.entity.UserEntity
import com.wahcah.basicmonolith.iam.repository.UserRepository
```

## 2. Langkah Membuat Modul Baru

Contoh: membuat modul `inventory`.

### Langkah 1: Buat folder dan build file

Buat folder `inventory/` dengan `build.gradle.kts` mengikuti pola `iam/build.gradle.kts`:

```kotlin
plugins {
    kotlin("jvm")
    kotlin("plugin.spring")
    kotlin("plugin.jpa")
    id("io.spring.dependency-management")
}

group = "com.wahcah"
version = "0.0.1-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.boot:spring-boot-dependencies:4.2.0")
    }
}

dependencies {
    implementation(project(":common"))
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("tools.jackson.module:jackson-module-kotlin")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.4.0")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    jvmToolchain(25)
}

tasks.test {
    useJUnitPlatform()
}
```

Jika modul lain perlu memanggil `inventory`, buat juga `inventory-client/` (lihat Langkah 6).

### Langkah 2: Daftarkan modul

Tambahkan di `settings.gradle.kts`:

```kotlin
include("inventory")
```

Tambahkan di `build.gradle.kts` root agar aplikasi utama memuat modul:

```kotlin
dependencies {
    implementation(project(":inventory"))
}
```

### Langkah 3: Buat struktur package

Semua package berada di bawah `com.wahcah.basicmonolith.<nama-modul>`:

```
inventory/src/main/kotlin/com/wahcah/basicmonolith/inventory/
├── config/        → konfigurasi Spring khusus modul
├── controller/    → REST controller dan exception handler
├── entity/        → entity JPA (pemetaan tabel)
├── exception/     → exception khusus modul
├── model/
│   ├── request/   → DTO request
│   └── response/  → DTO response
├── repository/    → interface JpaRepository
└── service/       → logika bisnis
```

Untuk migrasi database, buat folder:

```
inventory/src/main/resources/db/migration/
```

Tes ditaruh di `inventory/src/test/kotlin/com/wahcah/basicmonolith/inventory/` dengan struktur package yang sama.

### Langkah 4: Buat tabel (database first)

Lihat bagian 4 di bawah untuk aturan database. Tulis skrip SQL di `db/migration` dengan format nama `V<nomor>__<deskripsi>.sql`, misalnya `V1__create_inventory_tables.sql`.

### Langkah 5: Buat layer per layer

Ikuti urutan layer di bagian 3. Mulai dari entity, lalu repository, service, dan terakhir controller.

### Langkah 6: Buat kontrak `*-client` (jika dibutuhkan)

Hanya jika modul lain perlu memanggil modul ini. Gunakan pola `iam-client`:

```
inventory-client/
├── build.gradle.kts         → plugin kotlin("jvm") saja, tanpa dependency Spring
└── src/main/kotlin/com/wahcah/basicmonolith/inventory/client/
    ├── InventoryClient.kt   → interface
    └── StockInfo.kt         → DTO data class
```

Implementasi interface ini ditaruh di modul `inventory`:

```
inventory/src/main/kotlin/com/wahcah/basicmonolith/inventory/service/InventoryClientImpl.kt
```

### Langkah 7: Tambahkan permission (jika ada endpoint yang diproteksi)

Lihat `docs/jwt-usage.md` bagian 9. Gunakan format `modul.fitur.aksi`, misalnya `inventory.product.read`.

## 3. Akses Setiap Layer

Alur request:

```
HTTP Request
   │
   ▼
Controller  ──►  Service  ──►  Repository  ──►  Entity (tabel database)
   │               │
   │               └──► Modul lain hanya lewat interface *-client
   ▼
Response DTO
```

### 3.1 Controller

- Anotasi `@RestController` dan `@RequestMapping("/api/<modul>/<resource>")`.
- Controller **hanya** meneruskan request ke service dan mengembalikan response. Tidak ada logika bisnis di sini.
- Input diberi `@Valid` dan `@RequestBody`.
- Gunakan `@Public` untuk endpoint tanpa token, dan `@RequirePermission` untuk endpoint yang membutuhkan permission.
- Status `201 Created` untuk pembuatan data, `204 No Content` untuk hapus dan assign.

```kotlin
@RestController
@RequestMapping("/api/inventory/products")
class ProductController(
    private val productService: ProductService,
) {
    @PostMapping
    @RequirePermission("inventory.product.create")
    fun create(@Valid @RequestBody request: ProductRequest): ResponseEntity<ProductResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request))

    @GetMapping("/{productId}")
    @RequirePermission("inventory.product.read")
    fun getById(@PathVariable productId: Long): ProductResponse = productService.getById(productId)
}
```

### 3.2 Model Request dan Response

- Request dan response adalah **data class** yang terpisah dari entity.
- Jangan mengembalikan entity langsung dari controller. Selalu ubah ke response DTO di service.
- Request memakai anotasi validasi (`@NotBlank`, `@Size`, `@Email`, dan sejenisnya).
- Penamaan:
  - `<Nama>Request` untuk input.
  - `<Nama>Response` untuk output.

```kotlin
data class ProductRequest(
    @field:NotBlank
    @field:Size(max = 100)
    val nama: String,
)

data class ProductResponse(
    val id: Long,
    val nama: String,
)
```

### 3.3 Service

Service adalah tempat logika bisnis. Aturan default:

- Anotasi `@Service` dan injeksi lewat **constructor** (`private val`).
- Method yang menulis data diberi `@Transactional`.
- Method yang hanya membaca diberi `@Transactional(readOnly = true)`.
- Input dinormalisasi di awal (`trim()`, `lowercase(Locale.ROOT)`, atau `uppercase(Locale.ROOT)` untuk kode).
- Pemeriksaan keberadaan data dilakukan di service, dengan melempar `ResourceNotFoundException`.
- Pemeriksaan duplikat dilakukan di service sebelum menyimpan, dan `DataIntegrityViolationException` ditangkap sebagai pengaman kedua.
- Konversi entity ke response dilakukan dengan private extension function `toResponse()`.
- Operasi yang mengubah role atau permission memakai `@CacheEvict` jika menyentuh cache akses (lihat `IamAccessClientImpl`).

```kotlin
@Service
class ProductService(
    private val productRepository: ProductRepository,
) {
    @Transactional
    fun create(request: ProductRequest): ProductResponse {
        val product = ProductEntity(nama = request.nama.trim())
        return productRepository.saveAndFlush(product).toResponse()
    }

    @Transactional(readOnly = true)
    fun getById(productId: Long): ProductResponse = findProduct(productId).toResponse()

    private fun findProduct(productId: Long): ProductEntity = productRepository.findById(productId)
        .orElseThrow { ResourceNotFoundException("Produk dengan ID $productId tidak ditemukan") }

    private fun ProductEntity.toResponse() = ProductResponse(
        id = requireNotNull(id) { "Produk yang tersimpan harus memiliki ID" },
        nama = nama,
    )
}
```

Catatan: service **tidak** boleh memanggil controller, dan tidak boleh mengembalikan entity ke luar.

### 3.4 Repository

- Interface yang mewarisi `JpaRepository<Entity, TipeId>`.
- Query sederhana cukup memakai nama method Spring Data (`findByUserId`, `existsByEmail`).
- Query yang lebih kompleks gunakan `@Query` dengan JPQL.
- Repository hanya dipakai oleh service di modul yang sama.

```kotlin
interface ProductRepository : JpaRepository<ProductEntity, Long> {
    fun existsByNama(nama: String): Boolean
}
```

### 3.5 Entity

- Anotasi `@Entity` dan `@Table(name = "...")` mengikuti nama tabel di SQL.
- ID memakai `@GeneratedValue(strategy = GenerationType.IDENTITY)` dengan tipe `Long?`.
- Kolom timestamp memakai `DATETIME(6)` dan diisi di `@PrePersist` dan `@PreUpdate` dengan waktu UTC.
- Entity **harus** cocok dengan tabel database, karena `spring.jpa.hibernate.ddl-auto=validate`.
- Untuk tabel dengan primary key gabungan, buat kelas `...Id` yang terpisah dan gunakan `@IdClass` atau `@EmbeddedId` (lihat `UserRoleEntity`).

```kotlin
@Entity
@Table(name = "products")
class ProductEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(nullable = false, length = 100)
    var nama: String,

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME(6)", updatable = false)
    var createdAt: LocalDateTime? = null,

    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME(6)")
    var updatedAt: LocalDateTime? = null,
) {
    @PrePersist
    fun onCreate() {
        val now = LocalDateTime.now(ZoneOffset.UTC)
        createdAt = now
        updatedAt = now
    }

    @PreUpdate
    fun onUpdate() {
        updatedAt = LocalDateTime.now(ZoneOffset.UTC)
    }
}
```

### 3.6 Exception

- Exception khusus modul ditaruh di `exception/`, dengan pesan dalam bahasa Indonesia.
- Gunakan `ResourceNotFoundException` untuk data yang tidak ditemukan dan exception `...AlreadyExistsException` untuk duplikat.
- Mapping ke HTTP status dilakukan di `IamExceptionHandler` (contoh) melalui `@RestControllerAdvice(basePackageClasses = [...])` yang membatasi cakupannya ke controller modul tersebut.
- Exception umum (misalnya `PermissionDeniedException`) ditangani di `common`.

### 3.7 Config

- Konfigurasi Spring khusus modul ditaruh di `config/`, misalnya `@Configuration` dan `@ConfigurationProperties`.
- Property baru diberi prefix dengan nama modul, misalnya `inventory.stock.threshold`.

## 4. Database First Tanpa Foreign Key

Proyek ini menggunakan pendekatan **database first**:

1. Desain tabel dan tulis SQL terlebih dahulu di `db/migration`.
2. Entity JPA dibuat mengikuti tabel tersebut.
3. `ddl-auto=validate` memastikan entity dan tabel cocok saat aplikasi start.

### Aturan

1. **Tidak menggunakan `FOREIGN KEY` constraint.** Relasi antar tabel hanya berupa kolom ID biasa (misalnya `role_id`, `user_id`).
2. **Integritas data dijaga di service**, bukan di database. Sebelum menyimpan relasi, service memastikan data yang dirujuk ada, misalnya lewat `ensureRoleExists` atau `existsById`.
3. **Hapus data juga membersihkan relasinya di service.** Contoh: saat role dihapus, `RoleService.delete` juga menghapus `user_roles` dan `role_permissions` yang terkait. Pola ini harus diikuti.
4. **Index tetap dibuat** pada kolom yang sering dicari, misalnya `KEY idx_user_roles_role_user (role_id, user_id)`, karena tanpa foreign key database tidak membuat index otomatis.
5. **Unique constraint boleh dibuat** untuk kolom yang harus unik, misalnya `UNIQUE (email)`.

Contoh tabel:

```sql
CREATE TABLE products (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nama VARCHAR(100) NOT NULL,
    category_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_products_category (category_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
```

Perhatikan kolom `category_id` tidak memiliki `FOREIGN KEY`. Validasinya dilakukan di service.

### Alasan

- Memudahkan perubahan data lintas modul tanpa dibatasi constraint database.
- Konsisten dengan batas modul: database tidak mengikat modul satu dengan lainnya secara ketat.
- Konsekuensinya, data bisa menjadi yatim (orphan) jika service lupa membersihkan relasi. Karena itu aturan 2 dan 3 wajib diikuti.

## 5. Aturan Implementasi Default pada Service

Ringkasan aturan yang harus diikuti setiap service:

| Aspek | Aturan |
|---|---|
| Injeksi | Lewat constructor dengan `private val` |
| Transaksi | `@Transactional` untuk tulis, `@Transactional(readOnly = true)` untuk baca |
| Normalisasi | `trim()` untuk teks, `lowercase(Locale.ROOT)` untuk email/username, `uppercase(Locale.ROOT)` untuk kode |
| Keberadaan data | Cek dengan `existsById` atau `findById`, lalu lempar `ResourceNotFoundException` |
| Duplikat | Cek dengan `existsBy...` sebelum simpan, dan tangkap `DataIntegrityViolationException` |
| Relasi | Pastikan data yang dirujuk ada, dan bersihkan relasi saat hapus |
| Response | Ubah entity ke DTO lewat `toResponse()`, jangan kembalikan entity |
| Lintas modul | Hanya lewat interface `*-client` |
| Password | Gunakan `PasswordEncoder` (BCrypt), jangan simpan teks biasa |
| Cache | Gunakan `@CacheEvict` jika data yang di-cache berubah |
| Pesan error | Bahasa Indonesia |

## 6. Tes

- **Tes service:** gunakan Mockito untuk mock repository, lalu verifikasi logika dan pemanggilan `save`, `delete`, atau `verify`. Lihat `RoleServiceTest`.
- **Tes controller:** gunakan `MockMvcBuilders.standaloneSetup` dengan service yang di-mock, dan `IamExceptionHandler` sebagai controller advice. Lihat `AuthControllerTest`.
- **Tes dokumentasi:** tambahkan path modul baru ke `OpenApiDocumentationTests` jika perlu.

Setiap perubahan logika sebaiknya disertai tes. Jalankan dengan:

```powershell
.\gradlew.bat :inventory:test
```

## 7. Checklist Modul Baru

- [ ] Folder modul dibuat dengan `build.gradle.kts`.
- [ ] Modul didaftarkan di `settings.gradle.kts` dan di `build.gradle.kts` root.
- [ ] Struktur package mengikuti bagian 2 Langkah 3.
- [ ] Migrasi SQL dibuat di `db/migration` dengan nama `V<n>__*.sql`, tanpa `FOREIGN KEY`.
- [ ] Entity cocok dengan tabel (`ddl-auto=validate`).
- [ ] Controller memakai `@RequirePermission` atau `@Public` dengan benar.
- [ ] Service mengikuti aturan bagian 5.
- [ ] Tidak ada import entity atau repository dari modul lain.
- [ ] Kontrak lintas modul ditaruh di `*-client` jika diperlukan.
- [ ] Permission baru sudah ditambahkan ke tabel `permissions` dan diberikan ke role.
- [ ] Tes service dan controller ditulis.
- [ ] Endpoint muncul di Swagger (`docs/openapi-swagger.md`).

## 8. Catatan Penting

- **Flyway belum terpasang.** Folder `db/migration` sudah ada, tetapi tidak ada dependency Flyway di file `build.gradle.kts` manapun. Akibatnya, skrip SQL **tidak otomatis dijalankan**. Sebelum modul baru dibuat, pastikan dependency `flyway-core` dan `flyway-mysql` (atau `spring-boot-starter-flyway`) sudah ditambahkan. Jika tidak, tabel harus dibuat manual sebelum aplikasi start karena `ddl-auto=validate`.
- Untuk menambah kolom atau tabel setelah versi awal, **jangan mengubah file migrasi yang sudah pernah dijalankan**. Buat file baru dengan nomor berikutnya.
