@echo off
chcp 65001 >nul
title Quizlet Offline - Trình kiểm tra & Xuất APK
cls
echo =======================================================================
echo          HỆ THỐNG KIỂM TRA MÔI TRƯỜNG & BIÊN DỊCH APK QUIZLET
echo =======================================================================
echo.

where flutter >nul 2>nul
if %ERRORLEVEL% neq 0 (
    echo [THÔNG BÁO] Máy tính của bạn CHƯA CÀI ĐẶT Flutter SDK.
    echo.
    echo Để xuất được file .APK, máy tính bắt buộc phải có công cụ Flutter SDK:
    echo.
    echo 1. Tải Flutter SDK chính thức từ Google tại:
    echo    https://docs.flutter.dev/get-started/install/windows
    echo.
    echo 2. Giải nén vào thư mục: C:\src\flutter (hoặc D:\flutter)
    echo.
    echo 3. Thêm đường dẫn "C:\src\flutter\bin" vào biến môi trường Path của Windows.
    echo.
    echo Sau khi cài xong, bạn chỉ cần mở lại file này là sẽ tự động xuất ra file APK!
    echo =======================================================================
    echo.
    pause
    exit /b 1
)

echo [1/2] Đang tải các thư viện (flutter pub get)...
call flutter pub get
if %ERRORLEVEL% neq 0 (
    echo [LỖI] Không thể tải thư viện. Vui lòng kiểm tra kết nối mạng.
    pause
    exit /b 1
)

echo.
echo [2/2] Đang biên dịch file APK Release (flutter build apk --release)...
echo (Quá trình này mất khoảng 1 - 3 phút)...
call flutter build apk --release
if %ERRORLEVEL% neq 0 (
    echo [LỖI] Quá trình build APK thất bại.
    pause
    exit /b 1
)

echo.
echo =======================================================================
echo XUẤT FILE APK THÀNH CÔNG!
echo File cài đặt nằm tại:
echo build\app\outputs\flutter-apk\app-release.apk
echo =======================================================================
echo.
pause
