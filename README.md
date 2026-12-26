# AI Face Recognition Attendance System

Hệ thống điểm danh bằng nhận diện khuôn mặt theo kiến trúc **3-Tier + Stateless AI Microservice**:

```text
[ReactJS Frontend :5173]  --->  [Java Spring Boot :8080]  <--->  [MySQL :3306]
                                           |
                                           v (HTTP nội bộ + X-Internal-Api-Key)
                              [Python FastAPI AI :8000]
```

## 1. Tech Stack & Quyết định kỹ thuật
- **Frontend:** ReactJS (Vite), React Router DOM, Axios, Lucide React.
- **Backend:** Java 17+, Spring Boot 3.4, Spring Data JPA, RestClient, MySQL Connector/J.
- **AI Service:** Python 3.10+, FastAPI, Uvicorn, PyTorch, `facenet-pytorch` (MTCNN + InceptionResnetV1 pretrained VGGFace2).
- **Database:** MySQL 8.0+ (InnoDB, `utf8mb4_unicode_ci`) gồm 3 bảng: `users`, `face_embeddings`, `attendance_logs`.
- **Ngưỡng & Quy tắc:** `MIN_FACE_PROB = 0.90`, `SIM_THRESHOLD = 0.65`, `DUP_THRESHOLD = 0.78`, `cooldown = 300s`, đăng ký 3 ảnh lưu 1 mean embedding 512 chiều, không lưu ảnh gốc xuống ổ cứng.

## 2. Yêu cầu môi trường
- **Java JDK** 17+ & **Apache Maven** 3.8+
- **Node.js** 18+ & **npm**
- **Python** 3.10+
- **MySQL Server** 8.0+

## 3. Hướng dẫn cài đặt & khởi chạy (theo đúng thứ tự)

### Bước 1: Khởi tạo Database MySQL (Port 3306)
Chạy file `database/schema.sql` trong MySQL Workbench (hoặc CLI) để tạo database và 3 bảng `users`, `face_embeddings`, `attendance_logs`.

### Bước 2: Cài đặt & chạy Python AI Service (Port 8000)
```powershell
cd ai_service
python -m venv venv
.\venv\Scripts\Activate.ps1

# Cài thư viện (tách --no-deps cho facenet-pytorch để tránh xung đột với torch)
pip install fastapi "uvicorn[standard]" python-multipart pillow torch torchvision pydantic-settings requests
pip install facenet-pytorch --no-deps

# Tạo file .env từ mẫu và cấu hình INTERNAL_API_KEY
copy .env.example .env

# Khởi chạy AI Service (chỉ mở nội bộ 127.0.0.1)
uvicorn app.main:app --host 127.0.0.1 --port 8000
```
- Swagger UI Python AI: `http://127.0.0.1:8000/docs`

### Bước 3: Cấu hình & chạy Spring Boot Backend (Port 8080)
1. Mở `backend/src/main/resources/application.properties`, cập nhật:
   - `spring.datasource.url`, `spring.datasource.username`, `spring.datasource.password`
   - `app.ai.internal-api-key` khớp với `INTERNAL_API_KEY` trong `ai_service/.env`.
2. Khởi chạy:
```powershell
cd backend
mvn spring-boot:run
```

### Bước 4: Cài đặt & chạy ReactJS Frontend (Port 5173)
```powershell
cd frontend
copy .env.example .env
npm install
npm run dev
```
- Truy cập ứng dụng tại: `http://localhost:5173`

## 4. Danh sách API chính (Spring Boot – Port 8080)
| Method | Endpoint | Chức năng |
| :--- | :--- | :--- |
| `GET` | `/api/system/health` | Kiểm tra trạng thái Backend, MySQL và Python AI |
| `POST` | `/api/faces/enroll` | Đăng ký người dùng mới + 3 ảnh khuôn mặt |
| `POST` | `/api/faces/users/{id}/enroll` | Đăng ký lại khuôn mặt cho user đã xóa mặt |
| `POST` | `/api/attendance/check-in` | Check-in tự động bằng 1 ảnh khuôn mặt |
| `POST` | `/api/attendance/check-out` | Check-out tự động bằng 1 ảnh khuôn mặt |
| `GET` | `/api/users` | Danh sách, tìm kiếm, lọc và phân trang người dùng |
| `DELETE` | `/api/users/{id}/face` | Xóa dữ liệu khuôn mặt (giữ nguyên lịch sử) |
| `DELETE` | `/api/users/{id}` | Xóa người dùng (chỉ khi chưa có lịch sử điểm danh) |
| `GET` | `/api/attendance` | Tra cứu lịch sử điểm danh theo bộ lọc & phân trang |
| `GET` | `/api/attendance/{id}` | Chi tiết 1 bản ghi điểm danh + các lượt cùng ngày |
| `GET` | `/api/stats/dashboard` | Thống kê tổng quan & biểu đồ 7 ngày gần nhất |

## 5. Các lỗi thường gặp & Cách xử lý
| Lỗi thường gặp | Cách xử lý |
| :--- | :--- |
| Xung đột phiên bản khi cài `facenet-pytorch` | Cài `torch`, `torchvision`, `pillow` trước, rồi cài `pip install facenet-pytorch --no-deps`. |
| PowerShell chặn kích hoạt `venv` (`ExecutionPolicy`) | Chạy `Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser`. |
| Trình duyệt không mở được Webcam | Đảm bảo truy cập bằng `http://localhost:5173` (hoặc HTTPS) và đã cấp quyền Camera. |
| Lỗi `401 UNAUTHORIZED_INTERNAL` | Kiểm tra `INTERNAL_API_KEY` trong `ai_service/.env` phải giống hệt `app.ai.internal-api-key` trong `application.properties`. |
| Xung đột cổng `8000` / `8080` / `5173` | Đóng tiến trình đang chiếm cổng hoặc đổi cổng đồng bộ trong cấu hình 3 tầng. |

## 6. Hướng mở rộng cho môi trường Production
- Bổ sung xác thực **Spring Security + JWT** phân quyền Admin/Nhân viên cho các trang quản trị.
- Nạp trọng số **MiniFASNetV2** (`ANTI_SPOOF_ENABLED=true`) để chặn tấn công giả mạo bằng ảnh in / màn hình điện thoại.