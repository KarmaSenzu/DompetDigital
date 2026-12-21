-- Menambahkan nomor_rekening & pin_hash pada tabel users,
-- serta kolom jenis (TRANSFER/TOPUP) dan pengirim_id nullable pada tabel transaksi.

ALTER TABLE users ADD COLUMN nomor_rekening VARCHAR(20);

-- Isi akun lama agar tidak penuh angka 0: prefix '88' + 6 digit bervariasi + 2 digit akhir ID konsisten
UPDATE users
SET nomor_rekening = CONCAT(
    '88',
    LPAD(CAST((MOD(id * 7919 + 135791, 900000) + 100000) AS VARCHAR), 6, '0'),
    LPAD(CAST(MOD(id, 100) AS VARCHAR), 2, '0')
)
WHERE nomor_rekening IS NULL;

ALTER TABLE users ALTER COLUMN nomor_rekening SET NOT NULL;
ALTER TABLE users ADD CONSTRAINT uk_users_nomor_rekening UNIQUE (nomor_rekening);
ALTER TABLE users ADD COLUMN pin_hash VARCHAR(255);

ALTER TABLE transaksi ADD COLUMN jenis VARCHAR(20) NOT NULL DEFAULT 'TRANSFER' CHECK (jenis IN ('TRANSFER', 'TOPUP'));
ALTER TABLE transaksi ALTER COLUMN pengirim_id DROP NOT NULL;
