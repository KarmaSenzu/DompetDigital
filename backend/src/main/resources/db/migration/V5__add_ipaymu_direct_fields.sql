-- Menambahkan kolom Direct Payment iPaymu (TransactionId, channel, nomor VA / QRIS string, QR image, waktu kedaluwarsa)
ALTER TABLE pembayaran_topup ADD COLUMN IF NOT EXISTS gateway_transaction_id VARCHAR(64);
ALTER TABLE pembayaran_topup ADD COLUMN IF NOT EXISTS channel_pembayaran VARCHAR(50);
ALTER TABLE pembayaran_topup ADD COLUMN IF NOT EXISTS kode_pembayaran VARCHAR(512);
ALTER TABLE pembayaran_topup ADD COLUMN IF NOT EXISTS qr_image_url VARCHAR(512);
ALTER TABLE pembayaran_topup ADD COLUMN IF NOT EXISTS kadaluarsa_pada VARCHAR(64);
