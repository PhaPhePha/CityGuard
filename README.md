<div align="center">
  <img src="TaiLieu/cityguard-icon.png" alt="CityGuard App Icon" width="112" height="112" />

  <h1>CityGuard</h1>
  <p><b>Hệ thống Báo cáo &amp; Cảnh báo Sự cố Giao thông Đô thị theo Thời gian thực</b></p>

  <p>
    <a href="SourceCode/android"><img src="https://img.shields.io/badge/Android-Kotlin%20%7C%20Jetpack%20Compose-3DDC84?logo=android&logoColor=white" alt="Android" /></a>
    <a href="SourceCode/backend"><img src="https://img.shields.io/badge/Backend-Spring%20Boot%204%20%7C%20Java%2017-6DB33F?logo=springboot&logoColor=white" alt="Backend" /></a>
    <a href="SourceCode/admin-web"><img src="https://img.shields.io/badge/Admin%20Web-React%2018%20%7C%20TypeScript-61DAFB?logo=react&logoColor=black" alt="Admin Web" /></a>
    <a href="Database"><img src="https://img.shields.io/badge/Database-PostgreSQL%2017-4169E1?logo=postgresql&logoColor=white" alt="Database" /></a>
  </p>
</div>

**CityGuard** là nền tảng hỗ trợ cộng đồng báo cáo, tra cứu trên bản đồ và xác minh theo thời gian thực các sự cố giao thông — hạ tầng đô thị (kẹt xe, ngập nước, đường hư hỏng, cây đổ, vật cản, đèn tín hiệu hỏng), đi kèm cổng quản trị tập trung cho Quản trị viên và Kiểm duyệt viên.

---

## 📱 Giao diện ứng dụng

<div align="center">

| Đăng nhập | Xác thực OTP | Bản đồ sự cố | Tạo báo cáo |
| :---: | :---: | :---: | :---: |
| <img src="TaiLieu/AppScreen/LoginScreen.jpg" alt="Đăng nhập" width="190" /> | <img src="TaiLieu/AppScreen/OTPScreen.jpg" alt="Xác thực OTP" width="190" /> | <img src="TaiLieu/AppScreen/MapScreen.jpg" alt="Bản đồ sự cố" width="190" /> | <img src="TaiLieu/AppScreen/CreateReportScreen.jpg" alt="Tạo báo cáo" width="190" /> |

| Bảng tin Cộng đồng | Chi tiết & Bình luận | Hồ sơ cá nhân | Xác nhận của tôi |
| :---: | :---: | :---: | :---: |
| <img src="TaiLieu/AppScreen/CommunityScreen.jpg" alt="Bảng tin Cộng đồng" width="190" /> | <img src="TaiLieu/AppScreen/ReportDetailScreen.jpg" alt="Chi tiết báo cáo" width="190" /> | <img src="TaiLieu/AppScreen/UserScreen.jpg" alt="Hồ sơ cá nhân" width="190" /> | <img src="TaiLieu/AppScreen/MyConfirmScreen.jpg" alt="Xác nhận của tôi" width="190" /> |

</div>

<details>
<summary><b>📸 Xem thêm các màn hình khác (Khởi động, Đăng ký, Khôi phục &amp; Đổi mật khẩu, Báo cáo của tôi)</b></summary>
<br />
<div align="center">

| Màn hình chờ | Đăng ký tài khoản | Nhập Email khôi phục |
| :---: | :---: | :---: |
| <img src="TaiLieu/AppScreen/SplashScreen.jpg" alt="Splash" width="190" /> | <img src="TaiLieu/AppScreen/RegisterScreen.jpg" alt="Đăng ký" width="190" /> | <img src="TaiLieu/AppScreen/PassRecoveryScreen.jpg" alt="Khôi phục mật khẩu" width="190" /> |

| Đặt mật khẩu mới | Đổi mật khẩu | Báo cáo của tôi |
| :---: | :---: | :---: |
| <img src="TaiLieu/AppScreen/NewPassScreen.jpg" alt="Đặt mật khẩu mới" width="190" /> | <img src="TaiLieu/AppScreen/ChangePassScreen.jpg" alt="Đổi mật khẩu" width="190" /> | <img src="TaiLieu/AppScreen/MyReportsScreen.jpg" alt="Báo cáo của tôi" width="190" /> |

</div>
</details>

---

## 📐 Kiến trúc hệ thống

```mermaid
flowchart LR
    subgraph Clients["Ứng dụng phía người dùng"]
        Android["📱 Android App\n(Kotlin, Jetpack Compose,\nGoogle Maps SDK)"]
        AdminWeb["💻 Admin Portal\n(React, TypeScript,\nVite, Tailwind CSS)"]
    end

    subgraph Cloud["Hệ thống Backend & Dịch vụ"]
        API["⚙️ CityGuard REST API\n(Spring Boot, Spring Security, JWT)"]
        DB[("🗄️ PostgreSQL\n(Schema V1–V4, ULID)")]
        Firebase["🔐 Firebase Auth\n(Google Sign-In)"]
        OTP["📧 Email OTP Webhook\n(Google Apps Script)"]
    end

    Android <-->|"HTTPS / JSON + Multipart"| API
    AdminWeb <-->|"HTTPS / JSON (RBAC)"| API
    API <--> DB
    Android <-->|"OAuth ID Token"| Firebase
    API -->|"Verify ID Token"| Firebase
    API -->|"HTTPS POST"| OTP
```

---

## ✨ Tính năng chính

### 📱 1. Ứng dụng Di động Android (`SourceCode/android`)
- **Xác thực & Tài khoản**:
  - Đăng ký, đăng nhập bằng Email/Mật khẩu hoặc **Google Sign-In** (qua Firebase Authentication).
  - **Khôi phục mật khẩu 3 bước** qua mã **OTP 6 chữ số** gửi về email (nhập email → xác thực 6 ô OTP → đặt mật khẩu mới).
  - Đổi mật khẩu trực tiếp khi đang đăng nhập; tự động xoay vòng phiên bằng **JWT + Refresh Token Rotation**.
- **Bản đồ sự cố trực quan**:
  - Hiển thị marker sự cố theo khu vực (bounding box), định vị GPS người dùng, tìm kiếm từ khóa và lọc theo danh mục sự cố.
  - Xem thẻ tóm tắt nhanh ngay trên bản đồ hoặc mở trang chi tiết sự cố.
- **Tạo báo cáo sự cố**:
  - Chọn loại sự cố, ghi nhận tọa độ & địa chỉ tự động (Geocoder), đính kèm ảnh chụp thực tế (tự động giảm độ phân giải & nén JPEG dưới ngưỡng tải lên).
- **Bảng tin Cộng đồng**:
  - Theo dõi danh sách sự cố theo 2 tab **Tất cả** và **Gần đây** (trong 3 giờ gần nhất).
  - Xác nhận sự cố còn diễn ra (`CONFIRMED` — *Xác nhận*) hoặc đã kết thúc (`NO_LONGER` — *Phản đối*), gửi và xóa bình luận.
- **Hồ sơ cá nhân**:
  - Thống kê tổng số báo cáo và lượt tương tác; quản lý danh sách **Báo cáo của tôi** và **Xác nhận của tôi** (lọc theo *Tất cả*, *Xác nhận*, *Phản đối*).
  - Cập nhật ảnh đại diện từ thư viện (tự động nén ảnh dung lượng lớn về `< 5MB`).

### 💻 2. Cổng Quản trị Admin Web (`SourceCode/admin-web`)
- **Phân quyền quản trị (RBAC)**: Hỗ trợ 2 vai trò `ADMIN` và `MODERATOR`.
- **Dashboard tổng quan**: Thống kê số lượng sự cố, người dùng và trạng thái hoạt động của hệ thống.
- **Kiểm duyệt nội dung**: Xem chi tiết, lọc, duyệt/ẩn báo cáo sự cố và quản lý bình luận vi phạm.
- **Quản lý danh mục & người dùng** *(dành cho `ADMIN`)*: Quản lý danh mục sự cố, khóa/mở khóa tài khoản, phân quyền người dùng.
- **Nhật ký quản trị (Audit Logs)** *(dành cho `ADMIN`)*: Lưu vết toàn bộ thao tác kiểm duyệt và quản trị hệ thống.

### ⚙️ 3. Backend API & Cơ sở dữ liệu (`SourceCode/backend`, `Database`)
- **Bảo mật & Xác thực**: Stateless JWT (`HS256`), Refresh Token băm lưu DB có thu hồi/xoay vòng, mật khẩu băm chuẩn `BCrypt` kiểm tra bằng `CHECK` constraint ở tầng PostgreSQL.
- **Vòng đời báo cáo tự động**: Tác vụ nền (`ReportExpirationScheduler`) tự động chuyển trạng thái các sự cố quá hạn sang `EXPIRED`.
- **Định danh & Toàn vẹn dữ liệu**: Sử dụng `ULID` cho mã công khai của báo cáo, hỗ trợ idempotency key chống gửi trùng, tách biệt schema qua chuỗi migration `V1` → `V4`.
- **Tài liệu API**: Tích hợp sẵn Swagger UI / OpenAPI 3 tại `/swagger-ui.html`.

---

## 🛠️ Công nghệ sử dụng

| Phân hệ | Công nghệ & Thư viện chính |
| --- | --- |
| **Android App** | Kotlin, Jetpack Compose (Material 3), Navigation Compose, ViewModel & StateFlow, Retrofit 2 + OkHttp 4, Coil, Google Maps Compose & Play Services Location, Firebase Auth |
| **Admin Web** | React 18, TypeScript, Vite 6, React Router v6, Axios, Tailwind CSS, Lucide Icons, Vitest |
| **Backend API** | Java 17, Spring Boot 4, Spring Security, Spring Data JPA (Hibernate), Bean Validation, JJWT (`0.12.6`), Firebase Admin SDK, Springdoc OpenAPI |
| **Database** | PostgreSQL 17 (SQL Migrations `V1`–`V4`, Docker Compose hỗ trợ môi trường local) |
| **Triển khai (Cloud)** | **Railway** (Backend & PostgreSQL), **Vercel** (Admin Web), **GitHub Releases** (Android APK) |

---

## 📂 Cấu trúc thư mục

```text
CityGuard/
├── SourceCode/
│   ├── android/        # Ứng dụng Android (Kotlin, Jetpack Compose, Gradle Kotlin DSL)
│   ├── backend/        # RESTful API Server (Java 17, Spring Boot, Maven Wrapper)
│   └── admin-web/      # Giao diện Quản trị Web (React, TypeScript, Vite, Tailwind CSS)
├── Database/
│   ├── migrations/     # Các bản nâng cấp schema PostgreSQL (V1 -> V4)
│   ├── tests/          # Bộ kiểm thử ràng buộc & nâng cấp cơ sở dữ liệu
│   └── schema.sql      # Lược đồ tổng hợp và tài liệu ERD / quyết định thiết kế
├── TaiLieu/            # Tài liệu đặc tả yêu cầu (SRS), WBS và ảnh giao diện ứng dụng
└── CONTRIBUTING.md     # Quy tắc làm việc nhóm, đặt tên nhánh, commit và review PR
```

---

## 🚀 Hướng dẫn cài đặt & Chạy dự án

### 1. Cài nhanh trên điện thoại Android (Dành cho người dùng / Demo)
Tải trực tiếp bản `.apk` mới nhất tại mục [**Releases**](../../releases) của repository và cài đặt trên thiết bị chạy **Android 10 (API 29) trở lên**. Bản dựng mặc định đã kết nối sẵn tới hệ thống Cloud.

---

### 2. Chạy môi trường phát triển (Local Development)

#### Bước 1: Khởi tạo PostgreSQL (`Database/`)
Khởi chạy container PostgreSQL 17 và nạp schema từ thư mục `Database`:
```bash
cd Database
docker compose up -d
```
*(Xem chi tiết cách chạy migration `V1` → `V4` và dữ liệu mẫu trong [`Database/README.md`](Database/README.md)).*

#### Bước 2: Chạy Backend (`SourceCode/backend`)
Yêu cầu **JDK 17+**. Cấu hình biến môi trường (hoặc file `SourceCode/backend/.env`):

```env
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/cityguard_db
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres
JWT_SECRET=your_base64_or_long_random_secret_key_at_least_32_bytes
OTP_WEBHOOK_URL=https://script.google.com/macros/s/your-deployment-id/exec
CITYGUARD_PUBLIC_BASE_URL=http://localhost:8080
```

Khởi động server:
```bash
cd SourceCode/backend
./mvnw spring-boot:run
```
- API chạy mặc định tại: `http://localhost:8080`
- Tài liệu Swagger UI: `http://localhost:8080/swagger-ui.html`

#### Bước 3: Chạy Admin Web (`SourceCode/admin-web`)
Yêu cầu **Node.js 20+**:
```bash
cd SourceCode/admin-web
npm ci
npm run dev
```
- Mở trình duyệt tại: `http://localhost:3000` (mặc định trỏ vào `http://localhost:8080`, có thể đổi qua `VITE_API_BASE_URL` trong `.env.local`).
- Chạy kiểm thử & build production:
  ```bash
  npm test
  npm run build
  ```

#### Bước 4: Chạy ứng dụng Android (`SourceCode/android`)
1. Mở thư mục `SourceCode/android` bằng **Android Studio**.
2. Tạo file `SourceCode/android/secrets.properties` chứa khóa Google Maps:
   ```properties
   MAPS_API_KEY=AIzaSyYourGoogleMapsApiKey
   ```
3. Đảm bảo có file cấu hình Firebase `SourceCode/android/app/google-services.json` khi cần dùng Google Sign-In.
4. Chọn thiết bị thật hoặc máy ảo (API 29+) và nhấn **Run** (`Shift + F10`).
   - Mặc định ứng dụng kết nối tới Backend Cloud; nếu muốn trỏ về máy local khi chạy máy ảo Android, truyền tham số Gradle `-PCITYGUARD_DEBUG_BASE_URL=http://10.0.2.2:8080/`.

---

## ☁️ Triển khai Production

| Thành phần | Nền tảng | Cấu hình chính |
| --- | --- | --- |
| **Backend + DB** | **Railway** | Root directory `SourceCode/backend`, gắn PostgreSQL cùng các biến `SPRING_DATASOURCE_*`, `JWT_SECRET`, `FIREBASE_SERVICE_ACCOUNT_JSON`, `OTP_WEBHOOK_URL` |
| **Admin Portal** | **Vercel** | Root directory `SourceCode/admin-web`, Preset `Vite`, Output `dist`, biến `VITE_API_BASE_URL` trỏ về URL Railway (đã kèm SPA rewrite trong `vercel.json`) |
| **Android APK** | **GitHub Releases** | Xuất APK từ `./gradlew assembleDebug` (pre-release) hoặc ký keystore release chính thức |

---

## 🤝 Quy ước đóng góp & Tài liệu liên quan

- Quy trình phân nhánh Git (`feature/*`, `fix/*`), chuẩn Conventional Commits và checklist Pull Request được quy định chi tiết tại [**CONTRIBUTING.md**](CONTRIBUTING.md).
- Tài liệu phân tích yêu cầu (SRS), WBS và lược đồ cơ sở dữ liệu nằm trong thư mục [`TaiLieu/`](TaiLieu) và [`Database/`](Database).

---

## 📄 Giấy phép

Dự án được phân phối theo giấy phép xem tại file [LICENSE](LICENSE).
