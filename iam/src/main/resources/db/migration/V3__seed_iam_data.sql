-- Seeder manual untuk kelima tabel IAM.
-- Kredensial awal development:
-- admin / Admin123!
-- user / User123!
-- Ganti password default sebelum digunakan pada environment bersama atau production.

START TRANSACTION;

INSERT IGNORE INTO users (
    nama,
    email,
    username,
    password_hash,
    is_active,
    created_at,
    updated_at
) VALUES
    (
        'Administrator',
        'admin@example.com',
        'admin',
        '$2a$10$VFk9fGoqNWQkkJIFBPiSSO1A6xOaLgAiMh1t70RyBLMYwh8YzywPi',
        TRUE,
        UTC_TIMESTAMP(6),
        UTC_TIMESTAMP(6)
    ),
    (
        'Regular User',
        'user@example.com',
        'user',
        '$2a$10$LMqkyWexPKKzW7piqPC4C.8WH1UkBJxl5KBmwRdebjQC4m0Q.3B5G',
        TRUE,
        UTC_TIMESTAMP(6),
        UTC_TIMESTAMP(6)
    );

INSERT IGNORE INTO roles (
    nama_role,
    kode_sys_role,
    deskripsi,
    created_at,
    updated_at
) VALUES
    ('Administrator', 'ADMIN', 'Memiliki seluruh permission IAM', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
    ('Regular User', 'USER', 'Memiliki permission baca dasar IAM', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));

INSERT IGNORE INTO permissions (
    kode_permission,
    nama_permission,
    deskripsi,
    created_at
) VALUES
    ('iam.role.create', 'Create Role', 'Membuat role baru', UTC_TIMESTAMP(6)),
    ('iam.role.read', 'Read Role', 'Melihat daftar dan detail role', UTC_TIMESTAMP(6)),
    ('iam.role.update', 'Update Role', 'Mengubah data role', UTC_TIMESTAMP(6)),
    ('iam.role.delete', 'Delete Role', 'Menghapus role', UTC_TIMESTAMP(6)),
    ('iam.permission.create', 'Create Permission', 'Membuat permission baru', UTC_TIMESTAMP(6)),
    ('iam.permission.read', 'Read Permission', 'Melihat daftar dan detail permission', UTC_TIMESTAMP(6)),
    ('iam.permission.update', 'Update Permission', 'Mengubah data permission', UTC_TIMESTAMP(6)),
    ('iam.permission.delete', 'Delete Permission', 'Menghapus permission', UTC_TIMESTAMP(6)),
    ('iam.user_role.read', 'Read User Roles', 'Melihat role yang dimiliki user', UTC_TIMESTAMP(6)),
    ('iam.user_role.assign', 'Assign User Role', 'Menambahkan role kepada user', UTC_TIMESTAMP(6)),
    ('iam.user_role.unassign', 'Unassign User Role', 'Menghapus role dari user', UTC_TIMESTAMP(6)),
    ('iam.role_permission.read', 'Read Role Permissions', 'Melihat permission yang dimiliki role', UTC_TIMESTAMP(6)),
    ('iam.role_permission.assign', 'Assign Role Permission', 'Menambahkan permission kepada role', UTC_TIMESTAMP(6)),
    ('iam.role_permission.unassign', 'Unassign Role Permission', 'Menghapus permission dari role', UTC_TIMESTAMP(6));

INSERT IGNORE INTO user_roles (user_id, role_id, created_at)
SELECT u.id, r.id, UTC_TIMESTAMP(6)
FROM users u
CROSS JOIN roles r
WHERE u.username = 'admin'
  AND r.kode_sys_role = 'ADMIN';

INSERT IGNORE INTO user_roles (user_id, role_id, created_at)
SELECT u.id, r.id, UTC_TIMESTAMP(6)
FROM users u
CROSS JOIN roles r
WHERE u.username = 'user'
  AND r.kode_sys_role = 'USER';

INSERT IGNORE INTO role_permissions (role_id, permission_id, created_at)
SELECT r.id, p.id, UTC_TIMESTAMP(6)
FROM roles r
CROSS JOIN permissions p
WHERE r.kode_sys_role = 'ADMIN'
  AND p.kode_permission LIKE 'iam.%';

INSERT IGNORE INTO role_permissions (role_id, permission_id, created_at)
SELECT r.id, p.id, UTC_TIMESTAMP(6)
FROM roles r
CROSS JOIN permissions p
WHERE r.kode_sys_role = 'USER'
  AND p.kode_permission IN (
      'iam.role.read',
      'iam.permission.read',
      'iam.user_role.read',
      'iam.role_permission.read'
  );

COMMIT;
