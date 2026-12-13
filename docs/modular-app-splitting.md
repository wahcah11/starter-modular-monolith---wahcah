# PRD: Memecah Modul Menjadi Aplikasi Mandiri

## 1. Ringkasan

Dokumen ini menjelaskan pola umum untuk memindahkan sebuah modul domain dari aplikasi utama menjadi aplikasi mandiri yang bisa dibangun, dijalankan, dan diskalakan secara independen. Contoh Nginx menggunakan `catalog-app`; nama domain dan path dapat diganti sesuai modul yang dipecah.

Prinsip utama:

- Modul yang dipisah memiliki API dan kepemilikan data sendiri.
- Aplikasi lain berkomunikasi dengannya melalui API atau event, bukan mengakses implementasi maupun database secara langsung.
- API gateway/reverse proxy seperti Nginx merutekan request ke aplikasi yang tepat.
- Setiap aplikasi memvalidasi autentikasi dan otorisasi request yang diterimanya.

## 2. Tujuan

- Memungkinkan satu domain dipindahkan dan dirilis secara independen.
- Menjaga batas domain dan kepemilikan data tetap jelas.
- Mendukung scaling per aplikasi tanpa mengubah URL publik client.
- Menghindari request authorization sinkron ke layanan identitas pada setiap request aplikasi.

## 3. Di luar cakupan

- Memecah semua modul sekaligus.
- Mengubah semua komunikasi menjadi REST. Komunikasi lokal dalam aplikasi yang sama tetap dapat memakai interface.
- Menjadikan gateway satu-satunya lapisan autentikasi atau otorisasi.
- Membagikan entity, repository, atau database antar-aplikasi.

## 4. Arsitektur target

```text
Client
  |
  v
Nginx / API Gateway
  |-- /api/catalog/** ---> Catalog app (satu atau beberapa instance)
  |-- /api/profile/** ---> Profile app (jika dipisah)
  `-- path lainnya -----> Main app

Catalog app -- REST/event bila diperlukan --> aplikasi pemilik layanan lain
```

Nginx memilih upstream berdasarkan host atau path. Setiap aplikasi tetap memvalidasi JWT dan permission secara mandiri.

## 5. Batas modul dan struktur kode

Untuk domain yang dipisah, struktur konseptualnya:

```text
catalog-app/       Server: controller, business logic, persistence, konfigurasi runtime
catalog-api/       Kontrak API publik: OpenAPI, DTO yang memang dibagikan (opsional)
catalog-client/    HTTP adapter/SDK untuk aplikasi pemanggil (opsional)
```

Aturan dependency:

1. `catalog-app` memiliki implementasi server dan data domain.
2. `catalog-client` hanya mengirim request ke API; tidak memuat controller, repository, entity JPA, atau business logic server.
3. Modul pemanggil tidak bergantung pada implementasi internal `catalog-app`.
4. `common` tidak bergantung pada aplikasi domain atau client domain tertentu.
5. Tidak ada akses langsung ke database aplikasi lain.

Gunakan komunikasi sinkron REST jika hasilnya dibutuhkan dalam request yang sedang berlangsung. Gunakan event untuk proses yang boleh berlangsung asinkron. Hindari siklus panggilan sinkron antarlayanan.

## 6. Isi minimum library bersama

Library bersama sebaiknya kecil dan bebas dari konfigurasi khusus satu domain.

### 6.1 `common-security-web`

```text
common-security-web/
└── security/
    ├── Public.kt
    ├── RequirePermission.kt
    ├── PublicEndpointAuthorizationManager.kt
    ├── PermissionCheckInterceptor.kt
    ├── WebMvcConfig.kt
    └── PermissionsJwtAuthenticationConverter.kt
```

Tanggung jawabnya:

- Mendefinisikan `@Public` dan `@RequirePermission`.
- Mendaftarkan komponen yang menjalankan anotasi.
- Mengubah claim `permissions` dari JWT menjadi Spring authorities.
- Memeriksa permission endpoint terhadap authorities yang sudah ada di security context.

Anotasi saja tidak cukup: tanpa authorization manager/interceptor yang terdaftar, anotasi hanya menjadi metadata dan tidak menegakkan akses.

### 6.2 Tetap khusus per aplikasi

Setiap aplikasi menyediakan konfigurasi `SecurityFilterChain` dan konfigurasi runtime-nya sendiri, misalnya:

- issuer dan audience yang diharapkan;
- lokasi public key/JWKS untuk validasi JWT;
- endpoint dokumentasi/health yang diizinkan;
- pengaturan session, CORS, dan error handler jika berbeda.

Jangan masukkan hal berikut ke `common-security-web`:

- private key, secret, credential, atau URL environment tertentu;
- client HTTP ke layanan domain tertentu;
- entity, repository, database, atau business logic;
- konfigurasi yang membuat aplikasi memanggil dirinya sendiri.

Format error API umum dapat ditempatkan di library terpisah jika memang perlu konsisten di semua aplikasi.

## 7. Autentikasi dan permission di JWT

### 7.1 Algoritma penerbitan token

```text
1. Autentikasi principal.
2. Ambil permission efektif principal dari sumber otoritatif.
3. Buat JWT dengan claim minimum:
   sub          = identitas principal
   iss          = issuer
   aud          = API/layanan tujuan
   permissions  = daftar permission
   iat, exp     = waktu terbit dan kedaluwarsa
   jti          = ID token (opsional)
4. Tanda tangani token.
5. Kembalikan token kepada pemanggil.
```

Untuk beberapa aplikasi, tanda tangan asimetris umumnya lebih aman: issuer menjaga private key dan aplikasi penerima hanya memiliki public key/JWKS untuk memvalidasi token.

### 7.2 Algoritma request masuk

```text
1. Gateway memilih aplikasi tujuan berdasarkan host/path.
2. Gateway meneruskan request dan Authorization header.
3. Aplikasi tujuan memvalidasi signature, exp, iss, dan aud.
4. Jika endpoint @Public, izinkan sesuai kebijakan endpoint.
5. Jika endpoint terlindungi, autentikasi principal dari JWT.
6. Jika ada @RequirePermission(P1, P2, ...), pastikan semua permission wajib ada.
7. Jika token tidak valid, kembalikan 401.
8. Jika token valid tetapi permission kurang, kembalikan 403.
9. Jika diizinkan, jalankan business logic aplikasi.
```

Permission dari token membuat pemeriksaan request lokal; aplikasi tidak perlu meminta issuer mengambil permission melalui REST pada setiap request.

### 7.3 Perubahan permission

Permission di JWT merupakan snapshot saat token diterbitkan. Untuk pendekatan praktis, gunakan access token berumur pendek dan refresh token. Jika pencabutan harus berlaku segera, tambahkan invalidasi/cache terdistribusi atau mekanisme revocation yang sesuai.

### 7.4 Panggilan service-to-service

Jika satu aplikasi harus memanggil aplikasi lain:

1. Gunakan identitas service dan token machine-to-machine dengan audience/scope terbatas.
2. Relay JWT user hanya jika operasi memang harus dijalankan atas nama user.
3. Validasi token dan izin di aplikasi penerima.
4. Tetapkan timeout; retry hanya untuk operasi yang aman diulang atau menggunakan idempotency key.
5. Jangan membuat service yang dipanggil melakukan panggilan sinkron kembali ke pemanggil untuk menyelesaikan otorisasi request yang sama.

## 8. Contoh konfigurasi Nginx

Contoh berikut merutekan `/api/catalog/**` ke dua instance Catalog, `/api/profile/**` ke Profile app, dan path lain ke Main app. Ganti hostname/port sesuai environment.

```nginx
upstream main_app {
    server main-app:8080;
}

upstream catalog_app {
    # Default Nginx adalah round-robin. least_conn memilih instance
    # dengan koneksi aktif paling sedikit.
    least_conn;
    server catalog-app-1:8080 max_fails=3 fail_timeout=10s;
    server catalog-app-2:8080 max_fails=3 fail_timeout=10s;
    keepalive 32;
}

upstream profile_app {
    server profile-app:8080;
}

server {
    listen 80;
    server_name api.example.internal;

    location = /api/catalog {
        proxy_pass http://catalog_app;
        include /etc/nginx/proxy-common.conf;
    }

    location ^~ /api/catalog/ {
        proxy_pass http://catalog_app;
        include /etc/nginx/proxy-common.conf;
    }

    location = /api/profile {
        proxy_pass http://profile_app;
        include /etc/nginx/proxy-common.conf;
    }

    location ^~ /api/profile/ {
        proxy_pass http://profile_app;
        include /etc/nginx/proxy-common.conf;
    }

    location / {
        proxy_pass http://main_app;
        include /etc/nginx/proxy-common.conf;
    }
}
```

Isi `/etc/nginx/proxy-common.conf`:

```nginx
proxy_http_version 1.1;
proxy_set_header Host $host;
proxy_set_header Authorization $http_authorization;
proxy_set_header X-Real-IP $remote_addr;
proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
proxy_set_header X-Forwarded-Proto $scheme;
proxy_connect_timeout 3s;
proxy_read_timeout 30s;
proxy_send_timeout 30s;
```

Karena `proxy_pass` tidak menambahkan URI path, path asal diteruskan apa adanya. Pastikan mapping controller aplikasi tujuan menggunakan path yang sama. Jika gateway perlu menghapus atau mengubah prefix, ubah `proxy_pass` dan uji hasil path yang diterima aplikasi.

Catatan operasional:

- Nama seperti `catalog-app-1` biasanya berasal dari DNS container/orchestrator; pastikan Nginx dapat me-resolve nama tersebut.
- Nginx open source melakukan deteksi kegagalan upstream secara pasif melalui request. Active health check memerlukan Nginx Plus atau solusi/orchestrator tambahan.
- TLS biasanya diterminasi di Nginx/load balancer; gunakan HTTPS untuk trafik eksternal.
- Jangan hanya mengandalkan routing gateway untuk authorization; aplikasi tujuan tetap memvalidasi token.
- `least_conn` bukan selalu lebih baik daripada round-robin. Pilih berdasarkan pola durasi/kepadatan request dan hasil pengukuran.

## 9. Kebutuhan fungsional

1. Gateway merutekan path domain ke upstream yang dikonfigurasi.
2. Gateway meneruskan method, query string, body, Authorization, dan header forwarding yang diperlukan.
3. Aplikasi domain menyediakan endpoint dengan kontrak/versioning yang terdokumentasi.
4. Aplikasi tujuan memvalidasi JWT secara lokal.
5. Endpoint publik dan endpoint berpermission mengikuti metadata dan enforcement yang terdaftar.
6. Aplikasi pemanggil memakai API/event, bukan database atau implementasi internal domain lain.
7. Aplikasi dapat dijalankan sebagai satu instance atau beberapa replica di belakang load balancer.

## 10. Kebutuhan nonfungsional

- Setiap aplikasi dapat dibangun, diuji, dikonfigurasi, dan dirilis secara independen.
- Timeout dan penanganan kegagalan dependency remote ditetapkan.
- Tersedia health endpoint, logging terstruktur, metrics, dan correlation/trace ID.
- Secret/private key disimpan di secret manager atau fasilitas deployment yang setara.
- Jumlah replica dapat dinaikkan tanpa bergantung pada session lokal yang tidak dibagi.
- Perubahan permission memiliki kebijakan freshness/revocation yang jelas.

## 11. Rencana migrasi

1. Inventarisasi tanggung jawab, endpoint, data, job, dan seluruh pemanggil modul.
2. Tetapkan pemilik data domain dan kontrak API sebelum memindahkan kode.
3. Buat aplikasi server baru beserta endpoint health dan konfigurasi environment.
4. Pindahkan business logic dan persistence yang dimiliki domain tersebut.
5. Ganti pemanggilan lokal antar-domain dengan HTTP client atau event sesuai kebutuhan.
6. Siapkan validasi JWT dan mapping permission lokal pada aplikasi pemanggil dan penerima.
7. Tambahkan routing Nginx; uji path, query, header Authorization, timeout, dan kegagalan upstream.
8. Uji di environment non-production, lalu alihkan trafik secara bertahap jika memungkinkan.
9. Pantau error rate, latency, throughput, beban database, dan hasil bisnis.
10. Hapus implementasi lama setelah semua caller dan trafik berpindah dengan benar.

## 12. Kriteria penerimaan

- Request ke path domain sampai ke aplikasi pemiliknya; path lain tetap ke aplikasi yang sesuai.
- Path, query string, body, dan Authorization header diteruskan dengan benar.
- Aplikasi menolak JWT tidak valid (401) dan permission yang kurang (403).
- Pemeriksaan permission biasa tidak memerlukan request sinkron ke issuer JWT.
- Aplikasi tidak membaca tabel atau mengimpor entity/repository milik domain lain.
- Replica aplikasi dapat melayani request tanpa bergantung pada state session lokal.
- Kegagalan upstream menghasilkan respons terkontrol dan tercatat pada monitoring.
- Kontrak endpoint dan proses rollback/migrasi terdokumentasi.

## 13. Risiko dan keputusan yang harus ditetapkan

| Topik | Keputusan yang perlu dibuat |
|---|---|
| Batas domain | Data dan aturan bisnis mana yang dimiliki aplikasi baru? |
| API | Path, versi, error schema, dan kompatibilitas perubahan kontrak |
| Token | Issuer, audience, algoritma/key, TTL, refresh, dan revocation |
| Permission | Claim permissions, aturan perubahan permission, dan kebutuhan freshness |
| Komunikasi | REST untuk respons sinkron atau event untuk proses asinkron |
| Data | Strategi migrasi dan kepemilikan database setelah pemisahan |
| Gateway | DNS upstream, TLS, timeout, health check, load balancing, dan observability |
| Operasi | SLO latency/availability, alert, rollback, dan kapasitas replica |
