# Quizlet Offline - Ứng dụng Học tập Flashcard & Trò chơi Android (Flutter)

Ứng dụng Android hoàn chỉnh mô phỏng đầy đủ các tính năng cốt lõi của **Quizlet**, chạy hoàn toàn **Offline (không cần đăng nhập, không cần backend hay internet)**.

---

## 🌟 Tính năng nổi bật

### 1. Kiến trúc & Lưu trữ dữ liệu Offline
- **Cơ sở dữ liệu SQLite (`sqflite`):** Lưu trữ toàn bộ Thư mục, Học phần, Danh sách thẻ thuật ngữ, Lịch sử kỷ lục điểm cao, Đá quý (Gems) và Chuỗi ngày học liên tiếp (Streak).
- **Dữ liệu mẫu có sẵn:** Tự động khởi tạo ngay khi mở app lần đầu với 2 học phần mẫu:
  1. *Từ vựng Tiếng Anh giao tiếp*
  2. *Công thức Toán/Lý cơ bản*
- **Sao lưu & Khôi phục (Backup & Restore):** Hỗ trợ xuất và nhập toàn bộ cơ sở dữ liệu ra/vào file `.json` qua `file_picker` và `share_plus`.
- **Text-to-Speech (TTS):** Tự động phát hiện ngôn ngữ (Tiếng Anh / Tiếng Việt) và đọc phát âm chuẩn xác.

### 2. Giao diện Dark Mode Quizlet Hiện đại
- Tông màu xanh tím đậm `#0A092D`, nền thẻ `#2E3856`, điểm nhấn xanh dương `#4255FF`.
- **Bottom Navigation Bar 3 Tab:**
  - **Trang chủ (Home):** Hiển thị Đá quý tiến độ (Gems), Chuỗi ngày học (Streak) và các học phần gần đây.
  - **Nút Tạo mới (+):** Tạo Học phần mới (hỗ trợ nhập từng thẻ hoặc dán văn bản hàng loạt tự động tách bằng dấu `-` hoặc `Tab`) và Tạo Thư mục mới.
  - **Thư viện (Library):** Quản lý học phần và thư mục với thanh tìm kiếm nhanh.

### 3. Màn hình Chi tiết Học phần & 6 Chế độ Học - Trò chơi
- **Mini Flashcard Carousel:** Thẻ lật xem trước nhanh 3D ở đầu trang.
- **Lưới 6 chế độ:**
  1. **Thẻ ghi nhớ (Flashcards):** Lật thẻ 3D mượt mà, vuốt trái (*Đang học* - cam) và vuốt phải (*Đã biết* - xanh lá), loa TTS, chế độ Tự động chạy (Auto-play).
  2. **Học (Learn):** Lộ trình học thông minh kết hợp các dạng câu hỏi tùy chỉnh đến khi thành thạo 100% thẻ.
  3. **Kiểm tra (Test):** Đề thi 4 dạng: *Đúng/Sai*, *Nhiều lựa chọn*, *Ghép đôi* và *Tự luận*, chấm điểm % và hiển thị đáp án chi tiết.
  4. **Ghép thẻ (Match):** Lưới 12 thẻ (6 thuật ngữ + 6 định nghĩa), đồng hồ bấm giờ tính kỷ lục (Best Time).
  5. **Blast (Bắn thiên thạch):** Mini-game arcade: phi thuyền ở đáy hiển thị thuật ngữ mục tiêu, các thiên thạch mang định nghĩa trôi xuống, bắn laser phá hủy thiên thạch đúng để ghi combo điểm số.
  6. **Khối hộp (Blocks):** Xếp khối gạch lưới 8x8 ăn điểm hàng/cột; sau mỗi 3 lượt đặt khối xuất hiện câu hỏi Quizlet — trả lời đúng kích hoạt Bom nổ xóa bớt hàng gạch hoặc nhận Búa phá khối.
- **Danh sách Thuật ngữ:** Phân nhóm theo tiến độ (*Chưa học*, *Đang học*, *Đã thành thạo*), kèm nút Loa phát âm và nút gắn sao (`★`).

### 4. Hệ thống Tùy chọn (Options Bottom Sheet)
- **1. Chung (General):** Trộn thuật ngữ (Shuffle), Chuyển văn bản thành lời nói (TTS), Chỉ học các thuật ngữ gắn sao (★), Đặt lại tiến độ.
- **2. Trả lời bằng (Answer with):** Thuật ngữ (Term), Định nghĩa (Definition), Cả hai (Both).
- **3. Loại câu hỏi (Question types):** Thẻ ghi nhớ (Flashcards), Nhiều lựa chọn (Multiple Choice), Tự luận (Written).

---

## 📁 Cấu trúc thư mục dự án

```text
lib/
├── database/
│   ├── db_helper.dart         # Quản lý SQLite database, CRUD, Backup/Restore JSON
│   └── seed_data.dart         # Dữ liệu mẫu khởi tạo ban đầu
├── games/
│   ├── blast_game_screen.dart # Game Arcade bắn thiên thạch laser
│   ├── blocks_game_screen.dart# Game xếp khối 8x8 kết hợp câu hỏi Quizlet
│   ├── flashcards_screen.dart # Chế độ Thẻ ghi nhớ 3D, swipe, auto-play
│   ├── learn_screen.dart      # Chế độ Học lộ trình thông minh
│   ├── match_game_screen.dart # Game ghép 12 thẻ tính giờ kỷ lục
│   └── test_screen.dart       # Chế độ kiểm tra 4 dạng câu hỏi & chấm điểm
├── models/
│   ├── flashcard.dart         # Model thẻ ghi nhớ
│   ├── folder.dart            # Model thư mục
│   ├── game_score.dart        # Model điểm cao & kỷ lục
│   ├── study_options.dart     # Model tùy chọn học tập
│   └── study_set.dart         # Model học phần
├── screens/
│   ├── create_folder_screen.dart # Màn hình tạo thư mục mới
│   ├── create_set_screen.dart    # Màn hình tạo học phần (thủ công & dán hàng loạt)
│   ├── home_screen.dart          # Trang chủ với Gems, Streak & Recent Sets
│   ├── library_screen.dart       # Thư viện quản lý học phần & thư mục
│   ├── main_navigation_screen.dart # Bottom Navigation Bar 3 tab
│   └── set_detail_screen.dart    # Chi tiết học phần, Carousel & 6 chế độ
├── services/
│   ├── backup_service.dart    # Dịch vụ xuất/nhập file JSON sao lưu
│   └── tts_service.dart       # Dịch vụ đọc giọng nói Anh / Việt
├── theme/
│   └── app_theme.dart         # Bảng màu Dark Mode Quizlet
└── main.dart                  # Điểm khởi chạy ứng dụng
```

---

## 🚀 Hướng dẫn Cài đặt & Build APK

### Bước 1: Khởi tạo & Tải các thư viện
Mở Terminal hoặc Command Prompt tại thư mục dự án:
```bash
flutter pub get
```

### Bước 2: Chạy thử trên máy ảo hoặc điện thoại Android (Debug Mode)
Cắm điện thoại Android (đã bật USB Debugging) hoặc mở Android Emulator, sau đó gõ:
```bash
flutter run
```

### Bước 3: Xuất file cài đặt APK (Release APK)
Để tạo file APK hoàn chỉnh, tối ưu và sẵn sàng cài lên bất kỳ điện thoại Android nào:
```bash
flutter build apk --release
```

Sau khi quá trình build hoàn tất, file APK sẽ được tạo tại đường dẫn:
```text
build/app/outputs/flutter-apk/app-release.apk
```
Bạn chỉ cần chép file `app-release.apk` này sang điện thoại và bấm cài đặt để sử dụng ngay!
