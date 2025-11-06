# Friendly Bill — Backend

API Spring Boot (Java 17) cho ứng dụng chia bill.

## Chạy local

1. PostgreSQL (port mặc định project: `6969`) + Redis `6379`.
2. Sao chép `.env.example` thành `.env` hoặc cấu hình biến môi trường trong IDE.
3. File `src/main/resources/application.yaml` (nếu có) chỉ dùng local và **không** được commit — cấu hình mẫu nằm trong `application.properties`.

```bash
./mvnw spring-boot:run
```

## Push lên GitHub

Tạo repo rỗng (ví dụ `friendly-bill-be`), rồi:

```bash
git remote add origin https://github.com/<USER>/friendly-bill-be.git
git branch -M main
git push -u origin main
```
