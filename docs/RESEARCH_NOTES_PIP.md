# Ghi chú nhanh: PiP / cửa sổ nổi & widget xe

Bổ sung cho [RESEARCH_PLAN_VI.md](/docs/RESEARCH_PLAN_VI.md) mục 3.2 và 3.4, sau khi kiểm tra trực tiếp manifest và mã nguồn.

## 1. PiP: hiện tại KHÔNG có mã PiP nào

- `grep -rni "pictureInPicture|PICTURE_IN_PICTURE|enterPictureInPicture|supportsPictureInPicture"` trên `app/src` và `AndroidManifest.xml` → **0 kết quả**.
- `AndroidManifest.xml` không khai báo `android:supportsPictureInPicture`, không có thuộc tính `resizeableActivity`.
- Cơ chế thực tế app dùng là **freeform multi-window / cửa sổ nổi** qua [MapWin.java:33](app/src/main/java/com/tnlauncher/MapWin.java#L33) (`hasSystemFeature("android.software.freeform_window_management")`), [MapWin.java:44](app/src/main/java/com/tnlauncher/MapWin.java#L44) (`feature(c) || global(c, "enable_freeform_support") == 1`), với `possible()` tại `:29` (API 28+), và [AndroidManifest.xml:20](app/src/main/AndroidManifest.xml#L20) `REORDER_TASKS`, [AndroidManifest.xml:26](app/src/main/AndroidManifest.xml#L26) `SYSTEM_ALERT_WINDOW`.

**Hệ quả cho màn hình "Kiểm tra tương thích" trong Settings:**
- Không nên gọi tính năng hiện có là "PiP" vì sẽ gây hiểu nhầm. Màn hình nên có **hai nhóm rõ ràng**:
  1. **Cửa sổ bản đồ nổi (MapWin / freeform)** — kiểm tra các điều kiện app thực sự dùng: `SDK >= 28` (`Build.VERSION.SDK_INT`), `hasSystemFeature("android.software.freeform_window_management")`, `Settings.Global.getInt("enable_freeform_support") == 1`, `SYSTEM_ALERT_WINDOW` (`Settings.canDrawOverlays()`), quyền `REORDER_TASKS`, và `MapWin.supported(context)`. Kết quả: "Máy đạt điều kiện" / liệt kê từng điều kiện còn thiếu + nút mở Cài đặt tương ứng.
  2. **PiP chính thức (Android 8+ / API 26)** — nếu muốn thêm PiP thật cho Waze/video, mới kiểm tra `SDK >= 26`, `hasSystemFeature("android.software.picture_in_picture")`, `AppOpsManager.OPSTR_PICTURE_IN_PICTURE`, khai báo `android:supportsPictureInPicture="true"` trên Activity đích, và `enterPictureInPictureMode()`. Đây là **tính năng mới cần thiết kế riêng**, không phải chỉ thêm màn hình kiểm tra.
- **Tái dùng màn hình có sẵn**: [Main.java:19766-19805](app/src/main/java/com/tnlauncher/Main.java#L19766) `showCompat()` / `compatLine()` (20 dòng kiểm tra, mở từ Settings → "Qué funciona en esta pantalla" tại `:19402-19403`, hook `"compat"` tại `:1603`) thay vì dựng màn hình mới từ con số 0; bổ sung nhóm dòng MapWin/freeform + PiP vào đó. [docs/ESTADO_PROYECTO.md:185,386](docs/ESTADO_PROYECTO.md#L185) đã ghi nhận PiP nhúng Waze không khả thi trên các đầu này.
- Gợi ý đặt màn hình này trong Settings → Sistema / Mapa y clima (để dễ tìm khi gặp lỗi "không mở được Waze nổi"), thêm 13 catalog i18n, và QA hook để giả lập từng trạng thái thiếu điều kiện trên AVD.

## 2. Widget xe theo ảnh VinFast

- Ảnh tham chiếu (đã đọc OCR): `C:\Users\ZGAMESVN\Downloads\widget_car_info.webp`, gồm thanh trên (`PASSENGER AIR BAG ON`, giờ, pin, "Không kết nối"), 3 ô (đồng hồ `(P) ECO 0 km/h P R N D` + xe + `288 KM ⚡ 64%`; thời tiết `Thành phố Trà Vinh 33°C mây đen u ám`; Bluetooth nhạc + lịch `Thứ Tư 23`), thanh dưới `< 21°C >` + nhà/ứng dụng/quạt/sưởi ghế/chế độ xe/loa.
- Luồng khảo sát TPMS/OBD đã xong (xem `/docs/RESEARCH_PLAN_VI.md` mục 3.1): OBD-II chuẩn không có áp suất lốp; ngưỡng hiện tại là `Obd.Sensor` dùng chung cho mọi xe, chưa có `vehicleProfile` hay cấu trúc 4 bánh.
- Thiết kế widget chi tiết (kiến trúc Home/theme, bảng dữ liệu có sẵn vs cần tạo mới, lộ trình triển khai + QA hooks) đã được ghi đầy đủ tại [RESEARCH_PLAN_VI.md](/docs/RESEARCH_PLAN_VI.md) mục 3.4. Tóm tắt:
  - Vẽ trong không gian toạ độ ảo `s = Math.min(W / dw, H / dh)` ([Main.java:2004](app/src/main/java/com/tnlauncher/Main.java#L2004)), điều phối theme tại [Main.java:2073](app/src/main/java/com/tnlauncher/Main.java#L2073), màu qua [Prem.java:66](app/src/main/java/com/tnlauncher/Prem.java#L66); tái dùng `Faro.Card`/`Faro.Icon`, `Cristal.Glass`/`Speed`, `Cockpit.Gauge`/`Tab`, `ObdBar.drawChip`.
  - Có sẵn: tốc độ/RPM/nhiệt độ/12V/nhiên liệu/ODO ([Obd.java:184-237](app/src/main/java/com/tnlauncher/Obd.java#L184)), giờ/ngày ([Main.java:14299](app/src/main/java/com/tnlauncher/Main.java#L14299)), thời tiết + thành phố ([Weather.java:19](app/src/main/java/com/tnlauncher/Weather.java#L19), `:192`), nhắc Bluetooth/nhạc ([Main.java:15024](app/src/main/java/com/tnlauncher/Main.java#L15024)).
  - Không có nguồn: P/R/N/D, ECO, % pin EV, dặm còn lại, biển số, airbag, HVAC/sưởi ghế, sự kiện lịch → ẩn hoặc cấu hình, **không gán `Obd.VOLT` (12V) / `Obd.FUEL` thành pin EV**, không bịa số liệu, không sao chép logo VF.
  - QA hooks sẵn: `sim:N`, `clima`, `vel:N`, `tema-premium:<id>`, `obd-demo`, `obd-vel-demo:1`, `pista-demo`, `hora-demo` trong [Main.java:859-1349](app/src/main/java/com/tnlauncher/Main.java#L859).
