# TN Launcher — Ghi chú & Kế hoạch nghiên cứu các thành phần còn lại

Ngày lập kế hoạch: 2027-01-01 · Cập nhật triển khai license (Phương án B): 2027-01-02 · Repo: `https://github.com/huuthitv95/TN-Launcher.git` (local `C:\Users\ZGAMESVN\Downloads\TN-Launcher`, `main` @ `42571dd`) · Repo đối chiếu: `StradaOS` (`C:\Users\ZGAMESVN\Downloads\StradaOS`).

**Phạm vi:** bản kế hoạch này ban đầu chỉ ghi chú/nghiên cứu. Sau khi chủ repo chốt **"Phương án B"** ngày 2027-01-02, riêng mục **2.2 (license)** đã được triển khai, commit/push thẳng `main` (`efa133f`, `42571dd`) và xác minh end-to-end; các mục còn lại vẫn ở trạng thái kế hoạch, chưa sửa mã nguồn, chưa cài APK. Mọi phát hiện dưới đây đã kiểm chứng trực tiếp trên repo local và/hoặc nguồn công khai; phần nào chỉ là giả thuyết được ghi rõ là "cần xác minh".

---

## 0. Tóm tắt hiện trạng đã kiểm chứng (điều chỉnh so với mô tả ban đầu)

| # | Mô tả ban đầu | Kiểm chứng thực tế | Mức độ |
|---|---|---|---|
| 1 | 3/5 icon hỏng CRC, xxxhdpi không giải nén được | Đúng ở commit `1c90e46` / nhánh `design/tn-launcher-app-icon` (xhdpi CRC IHDR, xxhdpi chunk rỗng, xxxhdpi lỗi cấu trúc). **Tuy nhiên `main` @ `9efcde4` đã sửa cả 5 icon**: mdpi 788 B, hdpi 1021 B, xhdpi 1262 B, xxhdpi 1800 B, xxxhdpi 2150 B — tất cả CRC PNG hợp lệ, kích thước 48/72/96/144/192. Vẫn **chưa có bước kiểm tra CRC/icon trong CI**. | Đã sửa trên `main`, còn thiếu CI guard |
| 2 | `Lic.java` dùng khoá công khai của StradaOS, thiếu nhánh `licencias` | **Đã xử lý xong theo Phương án B (2027-01-02, `efa133f` + `42571dd`)**: tạo cặp RSA-2048 riêng cho TN Launcher, lưu private key duy nhất tại GitHub Actions Secret `LIC_PRIVATE_KEY_PEM` (dạng base64 một dòng của PEM, mã hoá `SealedBox`), cập nhật `PUB` trong [Lic.java](app/src/main/java/com/tnlauncher/Lic.java#L39) và [licencia.yml](.github/workflows/licencia.yml) (bỏ `KEYSTORE_BASE64`/keystore, thêm guard bắt buộc public key từ secret phải khớp `Lic.java PUB`). Nhánh orphan `licencias` đã được tạo; **2 run dispatch thành công** (`53232979822`, `53233283703`), raw GitHub + jsDelivr trả 200, OpenSSL `Verified OK`, Java harness `valid() = true`, và kiểm chứng âm tính hai chiều (license StradaOS cũ bị khoá mới từ chối, license mới bị `PUB` cũ từ chối). **Trạng thái ban đầu trước khi sửa (để truy vết):** `PUB` giống hệt [StradaOS/.../Lic.java:38](C:/Users/ZGAMESVN/Downloads/StradaOS/app/src/main/java/com/stradaos/launcher/Lic.java#L38), là khoá công khai của chứng chỉ ký APK StradaOS `2.62.0` (`CN=Andres Picanto Launcher`, SHA-256 `1B:8B:AE:C0:FD:B9:E7:9A:03:FC:0A:E2:C7:7D:B1:C3:C4:B1:EF:AA:F2:69:24:2C:8A:20:4C:B7:FE:60:5D:99`), xác thực 134/134 license trên `StradaOS origin/licencias`; private key không có trong repo mà nằm ở Actions Secrets của StradaOS. Chi tiết mục 2.2. | **Đã xong về khoá/CI/license**; còn QA trên AVD nếu cần |
| 3 | Cần xác minh Google Play, Ko-fi, `tnfastvn.com`, ghi chú "người đã mua theme" | **Google Play `com.tnlauncher` = 404 trên Store** (kiểm tra trực tiếp HTTP và qua `play-google-com/media/app` → `not_found`, cả `com.tnlauncher.link` cũng 404). Ko-fi `https://ko-fi.com/tnlauncher` trả 403 Cloudflare challenge (không kết luận được tài khoản có tồn tại hay không). `tnfastvn.com` **có trong 13 catalog i18n** [vi.txt:1966](app/src/main/assets/i18n/vi.txt#L1966) như cảnh báo chống lừa đảo (đúng mục đích, không phải link quảng cáo). `update.json` có khối dài hướng dẫn "đã mua theme Ko-fi → chuyển sang Google Play / xin mã đổi" gắn với link Play **không tồn tại**. Phạm vi ảnh hưởng rộng hơn `update.json`: **14 file `site/`** và **13 catalog i18n** (mỗi catalog 13 dòng nhắc Google Play, 2 dòng nhắc Ko-fi) đều quảng bá Play là kênh chính thức. | Play + ghi chú mua theme = **không đúng, cần gỡ/sửa**; cảnh báo tnfastvn = giữ (xác minh thêm) |
| 4 | `Main.java` 22.543 dòng, 456 catch rỗng, không unit test | Thực tế `main` @ `2e6dbe8`: **22.934 dòng**, **163 khối catch rỗng** (không phải 456; 456 có thể là số trên branch cũ hoặc đếm cả `catch` có comment/log). **0 file test**, `app/build.gradle` không có `testImplementation` JUnit. | Đúng về bản chất, sai số liệu |
| 5 | Git ~900 MB, cần dọn file lớn; bỏ `link-prueba.key` | `.git` = **913 MB**, tổng blob = **993 MB** (3.039 blob > 100 KB). Largest: logcat/cierres-raw.txt (2,3–3,0 MB × nhiều bản) và ~7 bản lịch sử `Main.java` (~1,3 MB mỗi bản). HEAD có `.github/scripts/link-prueba.key` (1.624 B), được dùng bởi [link-falso.py:94](.github/scripts/link-falso.py#L94) để mô phỏng Link trong regression. | Đúng; cần thay key khỏi repo trước khi sửa history |
| 6 | Thiếu `values-vi`, chuỗi hệ thống vẫn tiếng Tây Ban Nha; mẫu SOAT/Medellín | **Không có `app/src/main/res/values-vi/`** (chỉ `values`, `values-ar/de/en/fr/it/ms/pt/ru/tr/zh`). Nhưng **đã có [assets/i18n/vi.txt](app/src/main/assets/i18n/vi.txt)** với 2703/2703 khoá, `i18n_check.py` = 0 lỗi — tức app tự quản lý i18n bằng catalog, nên phần lớn chuỗi *đã* có tiếng Việt; chỉ chuỗi Android/resources khởi tạo chưa được dịch. `SOAT` vẫn xuất hiện 3 dòng trong `vi.txt` (723: `Bảo hiểm bắt buộc (SOAT)`), và trong [Main.java:3017](app/src/main/java/com/tnlauncher/Main.java#L3017), [Main.java:3269](app/src/main/java/com/tnlauncher/Main.java#L3269), [Main.java:17890](app/src/main/java/com/tnlauncher/Main.java#L17890). `Medellín` **không có trong `vi.txt` hay `Main.java`**; có `Bogotá` trong [site/vivo.js](site/vivo.js#L123) và nhắc `Medellín` trong `docs/ESTADO_PROYECTO.md:377` (mô tả ảnh promo cũ). | Cần `values-vi` + đổi SOAT/địa danh mẫu; Medellín chỉ ở site/docs, không ở catalog |

**Lưu ý quan hệ với StradaOS (truy vết 2027-01-02, cập nhật sau Phương án B):** trước khi sửa, `Lic.java` của TN Launcher khác StradaOS ở `HEAD` (`TNLAUNCHER-LIC-1` vs `STRADAOS-LIC-1`), `URLS`, `tnlauncher-id|` vs `stradaos-id|`, và `tnl-lic|` vs `strd-lic|`, nhưng `PUB` **giống hệt từng ký tự** — khoá công khai của chứng chỉ ký APK phát hành StradaOS (`CN=Andres Picanto Launcher`, fingerprint `1B:8B:…:5D:99`), được [docs/ESTADO_PROYECTO.md:268](docs/ESTADO_PROYECTO.md#L268) xác nhận là "misma llave … subida a Play App Signing" và đã xác thực 134/134 license trên `StradaOS origin/licencias`. Private key không nằm trong repo StradaOS mà ở Actions Secrets (`KEYSTORE_BASE64`, …) do maintainer nắm. **Từ 2027-01-02 (`efa133f`/`42571dd`), TN Launcher dùng riêng cặp RSA `LIC_PRIVATE_KEY_PEM` → `Lic.java PUB` mới, độc lập hoàn toàn với StradaOS và với khoá ký APK**; license của StradaOS (và mọi license ký bằng khoá cũ) đều bị từ chối, và ngược lại. Xem mục 2.2.

---

## 1. Mục tiêu và nguyên tắc thực hiện

- Ưu tiên **đúng sự thật trước khi sửa**: mỗi mục có bước xác minh đầu vào, tiêu chí xong, và bước kiểm thử trên AVD `TN_Launcher_AVD` (`emulator-5554`, landscape `2340x1080`), theo [CLAUDE.md](CLAUDE.md).
- Không tạo branch mới; commit/push trực tiếp `main` khi được duyệt (đúng [CLAUDE.md](CLAUDE.md) §2).
- Mọi file QA tạm trong `.tmp-qa/`; trước khi cài build mới luôn `adb -s emulator-5554 uninstall com.tnlauncher.debug`.
- Tách đợt nhỏ, mỗi đợt có rollback rõ ràng; đặc biệt **không rewrite history 900 MB khi đang có nhánh/license phụ thuộc** nếu chưa có quyết định của chủ repo.

---

## 2. Kế hoạch theo 6 hạng mục đã nêu

### 2.1 Icon app & CI guard (đã sửa code, cần khoá lại bằng CI)

1. **Xác minh lại 5 PNG** bằng script CRC/IDAT decode (đã làm: 5/5 OK) + `aapt2 dump badging` trên debug APK để chắc resource được đóng gói đúng mật độ.
2. **Thêm CI step** vào [android.yml](.github/workflows/android.yml) trước `assembleDebug`:
   - Python `python3 -I` kiểm tra từng `app/src/main/res/drawable-*/ic_launcher.png`: signature PNG, kích thước đúng theo density (48/72/96/144/192), mọi chunk CRC khớp, `IDAT` giải nén được zlib, có `IEND`.
   - Thêm bước sau build: `aapt2 dump badging` + `apksigner verify` để chặn APK lỗi tài nguyên.
3. **Quyết định bộ icon cuối**: đang dùng bộ 788–2150 B (đơn giản) trong khi commit `7e31660` có bộ 4199–34754 B (chi tiết hơn). Cần chủ repo chọn bộ chính thức rồi mới khoá bằng CI; tránh CI guard lại hợp thức hoá nhầm bộ.
4. **AVD check**: cài `com.tnlauncher.debug`, screenshot launcher/icon trên `2340x1080`, lưu `.tmp-qa/`.

### 2.2 Theme trả phí / `Lic.java` / nhánh `licencias` — ĐÃ TRIỂN KHAI PHƯƠNG ÁN B (2027-01-02)

**Kết quả đã triển khai (thay thế lựa chọn ban đầu ở mục 1 bên dưới):**

| Hạng mục | Thực tế sau Phương án B |
|---|---|
| Khoá | Cặp **RSA-2048 mới, riêng cho TN Launcher**, không dùng lại chứng chỉ ký APK `1B:8B…5D:99` của StradaOS. Private key **chỉ tồn tại** tại GitHub Actions Secret `LIC_PRIVATE_KEY_PEM` trên `huuthitv95/TN-Launcher` (giá trị = base64 một dòng của PKCS#8 PEM, upload qua SealedBox); public key SPKI base64 392 ký tự nằm ở [Lic.java:39](app/src/main/java/com/tnlauncher/Lic.java#L39). Không có bản sao private key trong repo hay `.tmp-qa/`. |
| Workflow | [licencia.yml](.github/workflows/licencia.yml) giải mã secret bằng một lần `base64 -d` vào `$RUNNER_TEMP/k/key.pem` (`umask 077`), **bắt buộc so sánh** `PUB` dẫn xuất từ private key với `Lic.java PUB` trước khi ký (guard chặn lệch khoá), ký `SHA256withRSA` thông điệp `TNLAUNCHER-LIC-1|<id>|<temas>|<fecha>`, tự verify chữ ký, rồi đẩy orphan branch `licencias`. Không còn `KEYSTORE_BASE64` / `keytool`. |
| Giữ nguyên giao thức | `HEAD="TNLAUNCHER-LIC-1"`, `URLS`, `Lic.id()` (`tnlauncher-id|`), `Lic.fileName()` (`tnl-lic|`), định dạng file `id/temas/fecha/firma`, không ghi ID/email người mua vào log Actions. |
| Xác minh end-to-end | Run `53232979822` (`TEST1234`, `TNL-01TZ-KZV6`, `2fef649d56638bc1f6619b1a2da9b91a.txt`) và run `53233283703` (`P0ZQSX0M`, `faro`, `TNL-2J0W-65FH`, `051f232fa34444a01ada31fbf5a7971b.txt`) đều **success**; raw GitHub 200 (408 B), jsDelivr 200 (408 B), OpenSSL `Verified OK`, Java harness `valid() = true (temas=faro)`, tên file khớp `sha256("tnl-lic|"+id+"|"+code)[:32]`. **Âm tính hai chiều:** license StradaOS cũ bị `PUB` mới từ chối; license mới bị `PUB` cũ StradaOS từ chối. |
| Fixture QA | [lic.sh](.github/scripts/lic.sh) đã cập nhật sang `TNL-2J0W-65FH` và `051f232fa34444a01ada31fbf5a7971b.txt` (thay `TNL-X3KM-H3GD` / `d6712d…` đã vô hiệu). |
| Commit/push | `efa133f` + `42571dd` thẳng `main` (không tạo branch), `git diff --check` sạch. |

**Kết quả truy tìm khoá RSA trong StradaOS (2027-01-02, làm căn cứ chọn Phương án B):**

| Câu hỏi | Kết quả kiểm chứng | Bằng chứng |
|---|---|---|
| `PUB` của TN Launcher là khoá gì? | **Khoá công khai của chứng chỉ ký APK phát hành StradaOS** (`2.62.0`), subject `CN=Andres Picanto Launcher`, SHA-256 `1B:8B:AE:C0:FD:B9:E7:9A:03:FC:0A:E2:C7:7D:B1:C3:C4:B1:EF:AA:F2:69:24:2C:8A:20:4C:B7:FE:60:5D:99`; base64 trích từ `META-INF/CERT.RSA` **bằng chính `Lic.java PUB`** (392 ký tự). | [StradaOS/.../Lic.java:38](C:/Users/ZGAMESVN/Downloads/StradaOS/app/src/main/java/com/stradaos/launcher/Lic.java#L38), [docs/ESTADO_PROYECTO.md:268](docs/ESTADO_PROYECTO.md#L268), [docs/ESTADO_PROYECTO.md:332](docs/ESTADO_PROYECTO.md#L332) |
| Khoá đó có ký được license thật không? | **Có.** `origin/licencias` có 135 object (`README.md` + **134 file** trong `l/`, 110 ID, `2026-11-20` → `2026-12-24`); **134/134 chữ ký `SHA256withRSA` xác thực OK** bằng `PUB` (OpenSSL `dgst -sha256 -verify`), ví dụ `l/d6712d203ce2cee861b532b10263bfc6.txt` (`P0ZQSX0M`, `faro`, `2026-11-20`) → `Verified OK`. StradaOS workflow `Licencia` có **166 lần chạy**, gần nhất `53077978487` (2027-01-01, success). | `StradaOS origin/licencias` @ `633e18e`; GitHub REST `/actions/workflows/licencia.yml/runs` |
| Private key có trong repo StradaOS không? | **Không.** Đã quét working tree (trừ `.git`/`.gradle`) cho `BEGIN *PRIVATE KEY`, `.pem/.key/.jks/.p12/.pfx` → chỉ có `.github/scripts/link-prueba.key` (khoá thử, không phải RSA license), `app/src/main/assets/roots.pem` (CA gốc) và intermediate build; `app/src/main/java/com/stradaos/launcher/Main_keys.txt` là danh sách QA hook. Toàn lịch sử: 39.060 object, 8 tên file khớp `.jks/.pem/private/key/licencia/secret` (chỉ workflows + `roots.pem`), 5.279 blob text → **0 hit** `BEGIN PRIVATE KEY`/PEM private; `git grep` PUB trên `main`/`origin/main`/`pruebas`/`licencias` chỉ thấy `Lic.java`. | Quét git/formal + `openssl` trên `StradaOS-2.62.0.apk` |
| Vậy private key ở đâu? | **GitHub Actions Secrets của StradaOS**: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` (được `licencia.yml` và [docs/ESTADO_PROYECTO.md:332](docs/ESTADO_PROYECTO.md#L332) nêu rõ: "llave de publicación del APK … guardada en los secretos de GitHub"). API công khai `GET /repos/lordnordic-debug/StradaOS/actions/secrets` → **HTTP 401 Requires authentication**; không thể suy ra từ `PUB`, chữ ký hay APK. Chỉ maintainer có quyền thiết lập/copy. | [StradaOS/.github/workflows/licencia.yml](C:/Users/ZGAMESVN/Downloads/StradaOS/.github/workflows/licencia.yml), GitHub REST API |

**Hệ quả (tại thời điểm truy tìm, trước Phương án B):** dù cùng private key, license của StradaOS **không dùng trực tiếp được** cho TN Launcher vì khác `HEAD` (`STRADAOS-LIC-1` vs `TNLAUNCHER-LIC-1`), khác tiền tố băm tên file (`strd-lic|` vs `tnl-lic|`), khác nhánh (`lordnordic-debug/StradaOS` vs `huuthitv95/TN-Launcher`). Phải phát hành license **định dạng TN Launcher** từ workflow của chính repo này — và sau Phương án B thì **khác hẳn khoá**, nên càng không tương thích (đã kiểm chứng âm tính hai chiều).

1. **Mô hình khoá (đã chốt: Phương án B, 2027-01-02)**: tạo cặp RSA mới riêng cho TN Launcher, không copy 4 secret `KEYSTORE_*` của StradaOS. Phương án A (giữ `PUB` chứng chỉ APK StradaOS) **đã bị loại**; kết quả triển khai xem bảng đầu mục 2.2.
2. **Nhánh `licencias` & thử workflow** — **đã xong** trên `huuthitv95/TN-Launcher.git` (orphan branch; 2 run thành công `53232979822`, `53233283703`). Các tiêu chí dưới đây đã đạt, trừ AVD:
   - URL `https://raw.githubusercontent.com/huuthitv95/TN-Launcher/licencias/l/<hash>.txt` trả 200;
   - CDN `https://cdn.jsdelivr.net/gh/huuthitv95/TN-Launcher@licencias/l/<hash>.txt` trả 200 (cần jsdelivr purge/cache);
   - `Lic.valid()` xác thực chữ ký thành công trên AVD, mở được theme `faro` / các theme trả phí trong [Prem.java](app/src/main/java/com/tnlauncher/Prem.java).
3. **Soát luồng Play vs GitHub**: [app/src/play/java/com/tnlauncher/Pay.java](app/src/play/java/com/tnlauncher/Pay.java) dùng Play Billing, [app/src/github/java/com/tnlauncher/Pay.java](app/src/github/java/com/tnlauncher/Pay.java) dùng Ko-fi/license. Đảm bảo không còn nhắc "mã Google Play đổi từ Ko-fi" khi Play listing chưa tồn tại.
4. **Bảo mật**: không đưa private key hay license thật vào git; không ghi ID/email người mua vào log Actions (workflow đã có comment cảnh báo).

### 2.3 Xác minh nội dung công khai & dọn `update.json`

Kết quả xác minh:
- `https://play.google.com/store/apps/details?id=com.tnlauncher` → **HTTP 404 / "Không Tìm thấy"**; cũng không có qua Google Play data provider (`not_found`). Mọi văn bản nói "TN Launcher đã có trên Google Play", "cài từ Google Play", "đổi mã Google Play", "Restore Google Play purchases" là **sai** tại thời điểm này.
- `https://ko-fi.com/tnlauncher` → 403 Cloudflare challenge; **chưa xác nhận được** danh tính/hoạt động. Cần kiểm tra bằng browser có JS hoặc hỏi chủ repo trước khi gỡ link Ko-fi. Các link Ko-fi xuất hiện 330 lần trong `site/`, 5 lần trong `app/src/` — không gỡ hàng loạt khi chưa chốt.
- `tnfastvn.com` → cảnh báo trong 13 catalog i18n, nội dung: "TN Launcher miễn phí và không bán. tnfastvn.com và các trang tương tự không phải của chúng tôi…" — **phù hợp với thực tế 404 của Play và kênh phân phối GitHub/Pages**; giữ lại, chỉ cần cân nhắc có nên nêu tên domain hay dùng cảnh báo chung (tránh quảng bá domain lừa đảo). Cần xác minh thêm bản thân domain có còn hoạt động không.
- `update.json` khối "⚠️ Importante si compraste un tema en Ko-fi y te quieres pasar a la versión de Google Play" (cả ES & EN) → **gỡ toàn bộ** hoặc thay bằng thông báo trung tính "chỉ tải từ GitHub / huuthitv95.github.io/TN-Launcher; nếu đã ủng hộ qua Ko-fi, liên hệ để được hỗ trợ" **sau khi** xác nhận Ko-fi. Cập nhật lại `notes` chỉ giữ "Novedades" thật của 2.56.0.
- Rà soát tương tự trong `README.md`, `README.en.md`, `site/`, `app/src/main/java/com/tnlauncher/Updates.java`, [Canal.java](app/src/github/java/com/tnlauncher/Canal.java), i18n (khoá chứa "Google Play"/"Ko-fi"). **Đã phát hiện `site/` cũng quảng bá Play là kênh chính thức**: nút badge "Descargar TN Launcher en Google Play" và câu "Solo hay tres lugares oficiales: esta página, Google Play y GitHub" trong [site/descargar.html:46-51](site/descargar.html#L46), lặp lại ở các bản ngôn ngữ `site/*/descargar.html`, `site/novedades.html`, `site/preguntas.html`, `site/guia.html`, `site/i18n.js`, `site/index.html`. Cần đưa vào danh sách gỡ/sửa cùng `update.json`; đồng thời cập nhật danh sách "nguồn chính thức" trong 13 catalog i18n (khoá `tnfastvn.com`) nếu bỏ Google Play.

### 2.4 Tái cấu trúc `Main.java`, catch rỗng, unit test

Số liệu thực tế: 22.934 dòng, 163 catch rỗng (trong `Main.java`), ~456+ nếu cộng dồn cả repo; 0 test.

1. **Đo lường & khoá baseline trước khi đụng code**: chia `Main.java` theo khu vực bằng comment/section (Home, Settings, Map, Music, OBD, Link, Updates, dialogs) → bảng chỉ số dòng/hàm/phụ thuộc. Viết script đếm catch rỗng (`python -I`) làm gate.
2. **Chiến lược "tách dần" không big-bang** (Java 8, không dùng Kotlin/Compose, giữ API 16):
   - Giai đoạn 1: trích **pure helpers** (định dạng, tính toán, parse, kiểm tra điều kiện) sang `HomeHelpers.java`, `SettingsHelpers.java`, `MusicHelpers.java`, `MapHelpers.java`, để unit test được mà không cần Android runtime.
   - Giai đoạn 2: tách từng màn hình Settings thành lớp riêng theo mẫu đã có trong repo (`ObdDialogs.java`, `Accesos.java`, `Cards.java`), `Main` chỉ giữ điều phối + vòng đời.
   - Giai đoạn 3: tách Home/Map/Music builder vào `HomeView.java`, `HomeMap.java`, `HomeMusic.java`.
   - Mỗi bước: `./gradlew assembleDebug` + regression hooks hiện có + diff hành vi = 0.
3. **Unit test**: thêm `testImplementation 'junit:junit:4.13.2'` (hoặc JUnit 5 nếu cấu hình được), `testOptions { unitTests.returnDefaultValues = true }`, tạo `app/src/test/java/com/tnlauncher/` cho các helper thuần (i18n lookup, license code/format, URL allowlist, thresholds, date/weather formatting). Thêm workflow `pruebas.yml` hoặc bước `./gradlew testDebugUnitTest` vào `android.yml`.
4. **Catch rỗng**: phân loại 163 chỗ → (a) có thể log `Log.w("TNL-...", e)` + Guard.log; (b) mong đợi (ví dụ parse tuỳ chọn) → comment giải thích + nhật ký debug; (c) lỗi thật bị nuốt → sửa. **Không** đổi hàng loạt bằng regex khi chưa phân loại.

### 2.5 Dọn repo Git ~913 MB & `link-prueba.key`

1. **Trước rewrite**: chốt quyết định của chủ repo vì rewrite `main` làm đổi SHA, ảnh hưởng mọi fork/CI/release tag. Phương án an toàn hơn nếu không muốn rewrite: `git gc --aggressive` + xoá file lớn khỏi HEAD (lịch sử vẫn nặng) — nhưng không đạt mục tiêu ~900 MB.
2. **Nếu rewrite**: dùng `git filter-repo` (không dùng `filter-branch`) để:
   - xoá/xử lý các blob log > 1 MB (`api34/logcat.txt`, `regresion-api17-p*/cierres-raw.txt`),
   - xoá `.github/scripts/link-prueba.key` khỏi toàn bộ lịch sử,
   - thay key thử bằng giá trị sinh lúc CI từ secret hoặc file nằm ngoài repo (cần sửa [link-falso.py:94](.github/scripts/link-falso.py#L94) và workflow liên quan trước, nếu không regression `celular-*` sẽ hỏng),
   - force-push `main` + dọn tag/release tham chiếu, xoá reflog/GC trên remote (GitHub cần support nếu có cache).
3. **Kiểm tra sau dọn**: `du -sh .git`, `git fsck --full`, `./gradlew assembleDebug`, chạy `celular-*` regression trên emulator, xác nhận không còn secret/key nào (`git log --all -S 'BEGIN PRIVATE KEY'`).
4. **Thêm guard**: `.github/workflows/` bước quét key/secret + kích thước file (`git diff --check` + kiểm tra kích thước blob) và `.gitignore` cho log/QA output.

### 2.6 Tiếng Việt: `values-vi` & nội dung mẫu

1. Tạo `app/src/main/res/values-vi/strings.xml` dịch 3 chuỗi gốc trong [values/strings.xml](app/src/main/res/values/strings.xml) (`acc_desc`, `acc_label`, `obd_label`) + mọi `<string>`/`appLabel` khác sinh ra khi build; giữ `values/strings.xml` làm fallback tiếng Tây Ban Nha hoặc chuyển sang tiếng Việt tuỳ quyết định ngôn ngữ mặc định.
2. Kiểm tra `I18n.java` cơ chế chọn ngôn ngữ: `vi.txt` đã đầy đủ 2703 khoá; xác minh trên AVD với `persist.sys.locale=vi-VN` rằng màn hình chính, Settings, thông báo, OBD đều hiện tiếng Việt (không sót tiếng Tây Ban Nha). Nếu còn chuỗi hardcode tiếng Tây Ban Nha trong `Main.java` không đi qua `I18n.t()`, liệt kê và đưa vào catalog.
3. Thay nội dung mẫu:
   - `SOAT` / "Seguro obligatorio (SOAT)" → "Bảo hiểm TNDS" / "Bảo hiểm trách nhiệm dân sự (TNDS)" + thêm "Đăng kiểm" vào danh sách bảo dưỡng định kỳ ([Main.java:3017](app/src/main/java/com/tnlauncher/Main.java#L3017), [3269](app/src/main/java/com/tnlauncher/Main.java#L3269), [17890](app/src/main/java/com/tnlauncher/Main.java#L17890) và 13 catalog tương ứng).
   - `Bogotá` trong `site/vivo.js` → địa danh Việt Nam (ví dụ `TP. Hồ Chí Minh` / `Trà Vinh` theo ảnh mẫu); rà `Medellín` trong `site/guias/` và `docs/promo/` nếu dùng làm ví dụ hiển thị.
   - Giữ tiếng Việt trong `vi.txt` đồng bộ với `en.txt` (chạy `.github/scripts/i18n_check.py` → 0 lỗi).

---

## 3. Các thành phần còn thiếu so với ý tưởng của bạn

### 3.1 Áp suất lốp (TPMS) & ngưỡng theo dòng xe
**Đã xác minh: hoàn toàn chưa có mã đọc áp suất lốp, và docs của chính app đã giải thích lý do.** [assets/guide/obd-en.txt:93](app/src/main/assets/guide/obd-en.txt#L93) (và 13 bản `obd-*.txt`, [docs/OBD.md:93](docs/OBD.md#L93)): *"Tire pressure: almost no car reports it over standard OBD-II. For that you need a separate tire sensor kit (TPMS)"*. Các chỗ nhắc "tire" chỉ là icon [ic/tire_repair.png](app/src/main/assets/ic/tire_repair.png), từ khoá tìm shortcut [Accesos.java:273,282](app/src/main/java/com/tnlauncher/Accesos.java#L273), và mục bảo dưỡng [Main.java:3014](app/src/main/java/com/tnlauncher/Main.java#L3014) ("Alineación y balanceo").

**Ngưỡng hiện tại:** [Obd.java:33-88](app/src/main/java/com/tnlauncher/Obd.java#L33) `Sensor` có `hi1/hi2/lo1/lo2/abs1/abs2`, `load(SharedPreferences)` đọc `obd_alert_<key>` / `obd_thr_<key>_*` từ một file `"launcher"` duy nhất ([Obd.java:338](app/src/main/java/com/tnlauncher/Obd.java#L338)); danh sách 41 cảm biến tại [Obd.java:183-240](app/src/main/java/com/tnlauncher/Obd.java#L183) **không có PID lốp** (`MAP` 0x0B `:195`, `BARO` 0x33 `:210` chỉ là áp suất khí nạp/khí quyển). UI chỉnh ngưỡng: [ObdDialogs.java:291-358](app/src/main/java/com/tnlauncher/ObdDialogs.java#L291). `obd_vehicle` là **chuỗi tự do chỉ dùng cho giải thích AI** ([ObdDialogs.java:459-463](app/src/main/java/com/tnlauncher/ObdDialogs.java#L459), [DtcInfo.java:164,210-238](app/src/main/java/com/tnlauncher/DtcInfo.java#L164)) — **không có `vehicleProfile`, không bảng ngưỡng theo dòng xe, không cấu trúc 4 bánh**.

**Kế hoạch (chặn bởi nguồn tín hiệu):** OBD-II chuẩn (xem `Scan.NAMES`, `Elm.LEN`) không có PID áp suất lốp; cần xác định nguồn thực trên xe VinFast đích: BLE TPMS, UDS `0x22` DID riêng hãng, hay API ngoài. Sau khi có đặc tả: thêm `TpmsData` (4 bánh + nhiệt độ + timestamp), `TpmsSource` (`ObdTpmsSource` / `BleTpmsSource` / `NoopTpmsSource`), bảng ngưỡng theo `vehicleProfile` tách khỏi `obd_vehicle`, tái dùng `Obd.Sensor` + `Obd.evaluate()`/`raise()`/`say()` ([Obd.java:1015-1092](app/src/main/java/com/tnlauncher/Obd.java#L1015)), hiển thị trong `VehiclePanel`/`ObdBar` và widget xe, 13 catalog i18n + unit test ngưỡng. **Không viết mã cảm biến khi chưa có tín hiệu xác thực.**

### 3.2 Màn hình "Kiểm tra tương thích PiP" trong Settings
- **Đã xác minh: app KHÔNG có mã PiP nào** (`grep pictureInPicture` = 0; manifest không có `supportsPictureInPicture`). Cơ chế thực tế là **freeform / cửa sổ nổi** [MapWin.java:33](app/src/main/java/com/tnlauncher/MapWin.java#L33), [MapWin.java:44](app/src/main/java/com/tnlauncher/MapWin.java#L44), `SDK >= 28` (`:29`), `REORDER_TASKS` ([AndroidManifest.xml:20](app/src/main/AndroidManifest.xml#L20)), `SYSTEM_ALERT_WINDOW` ([AndroidManifest.xml:26](app/src/main/AndroidManifest.xml#L26)). Chi tiết xem [RESEARCH_NOTES_PIP.md](docs/RESEARCH_NOTES_PIP.md).
- **Đã có sẵn màn hình "Compatibilidad"** để mở rộng thay vì làm từ đầu: [Main.java:19766-19805](app/src/main/java/com/tnlauncher/Main.java#L19766) `showCompat()` + `compatLine()` với 20 dòng kiểm tra, mở từ Settings → "Qué funciona en esta pantalla" ([Main.java:19402-19403](app/src/main/java/com/tnlauncher/Main.java#L19402)) và hook QA `"compat"` ([Main.java:1603](app/src/main/java/com/tnlauncher/Main.java#L1603)). Các khoá i18n nền ("Compatibilidad", "Requiere:", "Aquí:", "Área útil de la pantalla:") đã có ở [vi.txt:238-247](app/src/main/assets/i18n/vi.txt#L238).
- Màn hình Settings nên tách **2 nhóm** để không gắn nhãn sai: (1) **Cửa sổ bản đồ nổi (MapWin/freeform)** — kiểm tra đúng các điều kiện trên + `Settings.canDrawOverlays()`, `enable_freeform_support`, kết luận "Đạt / Thiếu ..." kèm nút bật cài đặt; (2) **PiP chính thức (API 26+)** — nếu muốn hỗ trợ thật thì là tính năng mới, cần khai báo manifest + Activity hỗ trợ PiP, không chỉ thêm màn hình kiểm tra. [ESTADO_PROYECTO.md:185,386](docs/ESTADO_PROYECTO.md#L185) đã ghi nhận PiP nhúng Waze không khả thi trên các đầu này.
- Bổ sung 13 catalog i18n + QA hook giả lập từng trạng thái thiếu điều kiện trên AVD `2340x1080`.

### 3.3 Mở rộng MapWin từ Cristal sang các theme khác
**Đã khảo sát xong — điểm chặn là 3 điều kiện `premium && Prem.cristal()`**, không phải bản thân `MapWin.java` (lớp này đã độc lập theme, chỉ có hằng số `AIR = 34` dp tại [MapWin.java:51](app/src/main/java/com/tnlauncher/MapWin.java#L51)):

| Điểm chặn | Vị trí | Hệ quả |
|---|---|---|
| `winReady()` | [Main.java:7088](app/src/main/java/com/tnlauncher/Main.java#L7088) | Tắt toàn bộ: không cửa sổ, nút tròn, `winLaunch()`, `winSpot`/`winLook` |
| `winBoot()` | [Main.java:7416](app/src/main/java/com/tnlauncher/Main.java#L7416) | Không tự mở Waze lúc khởi động |
| `winSettings()` | [Main.java:7771](app/src/main/java/com/tnlauncher/Main.java#L7771) | Ẩn hẳn mục "Mapa del inicio" trong Settings |

Lý do ghi trong code: [Main.java:7055-7058](app/src/main/java/com/tnlauncher/Main.java#L7055) ("Solo en el tema Cristal — quyết định của Andrés 16/12: ở các theme khác mất đi nét đẹp của TN Launcher đầy đủ"), lặp ở [Prem.java:38](app/src/main/java/com/tnlauncher/Prem.java#L38) và `:50`. **8 theme ngoài Cristal bị ảnh hưởng**: Aurora, Cobalto, Arco (miễn phí), Faro, Carbono, Cards, Cockpit, Mirage ([Prem.java:13](app/src/main/java/com/tnlauncher/Prem.java#L13)).

**Công việc cần làm khi mở rộng:**
1. Thay 3 điều kiện trên bằng predicate/allowlist cấu hình được, và chốt có giữ yêu cầu `premium` hay không.
2. **Khó nhất: "lỗ bản đồ" riêng cho từng theme.** [winArea(): Main.java:7426-7433](app/src/main/java/com/tnlauncher/Main.java#L7426) gắn cứng vào metrics Cristal (`crPlaces()` `:7864`, `crRight()` `:7815`, `crPX0/crPW/...`, `CR_M` `:7794`, `premW()` `:5241`). Cần tách `themeWinArea()` theo geometry từng theme, tôn trọng `MapWin.AIR`, `MapWin.bars()` và ngưỡng tối thiểu 120 dp trong `winHole()` (`:7436-7456`). Ghi chú [ESTADO_PROYECTO.md:201](docs/ESTADO_PROYECTO.md#L201) đã cảnh báo: theme map nhỏ cần cửa sổ phủ cả thẻ xe bên cạnh; Mirage/carousel video cần rule ưu tiên cửa sổ nào thắng.
3. **Nút bật/tắt**: `winBtnMake()` (`:7538-7596`) dùng `Cristal.Glass`/`crStage` (đã có fallback `FrameLayout` generic `:7541-7548`); `winBtnPlace()` (`:7605-7633`) dùng `crPlaces()`; `winBtnKey()` (`:7598`) khoá cứng `"mapbtn_cristal_<h|v>"` → cần khoá theo theme. `winLook()` (`:7461-7478`) mới ẩn `crPanel/crCtl/crStripBox/crObdBox/crNavBox/crSearch`.
4. **Settings & i18n**: `winSettings()` (`:7770-7786`), `winPick()` (`:7711-7735`), `winHelp()` (`:7751-7767`), `Prem.desc()` (`Prem.java:50`), `premNote()` (`Main.java:12701-12703`) + 13 catalog (`vi.txt:2398` đã có "Mapa del inicio").
5. **CI/QA bắt buộc cập nhật**: [ventana.sh:72-78](.github/scripts/ventana.sh#L72) hiện **khẳng định ngược lại** (kiểm tra `tema-gratis:1`, `tema-premium:aurora/cards/mirage` KHÔNG có cửa sổ/nút/tuỳ chọn) — phải đổi sang assert tích cực cho từng theme được phép; giữ nguyên quy tắc che dialog `winBusy`/`winCheck`/`MapWin.cover`/`FLAG_NOT_FOCUSABLE` ([ESTADO_PROYECTO.md:198](docs/ESTADO_PROYECTO.md#L198)). Chạy [ventana.yml](.github/workflows/ventana.yml) trên API 28/29/31/34/36/37.0 + hook `ventana:app=` ([Main.java:1152-1175](app/src/main/java/com/tnlauncher/Main.java#L1152)).

### 3.4 Widget xe theo ảnh VinFast (đồng bộ giao diện hiện tại)
- Ảnh tham chiếu: `C:\Users\ZGAMESVN\Downloads\widget_car_info.webp` và mô tả OCR: thanh trên (`PASSENGER AIR BAG ON`, giờ, pin/xanh lá, "Không kết nối"), 3 ô: (1) đồng hồ `(P) ECO 0 km/h P R N D`, xe trắng + biển số, `288 KM ⚡ 64%` + thanh pin; (2) thời tiết `Thành phố Trà Vinh 33°C mây đen u ám`; (3) Bluetooth "Hãy kiểm tra Bluetooth để phát nhạc" + lịch `Thứ Tư 23`. Thanh dưới `< 21°C >` + nhà, ứng dụng, gió, sưởi ghế, chế độ xe, loa.
- Nguyên tắc: **không sao chép nguyên mẫu VinFast** (không dùng logo VF, biển số mẫu, hay giao diện độc quyền); tái dựng *bố cục thông tin* (3 cột + thanh điều khiển dưới) bằng token màu/bo góc/font của theme TN Launcher hiện tại.

**Kiến trúc Home/theme hiện có (đã kiểm chứng):**
- Vòng đời vẽ & scale: [Main.java:1877](app/src/main/java/com/tnlauncher/Main.java#L1877) `ticker` 2 giây; `build()` `:1919` → `build0()` `:1927`; chế độ giả lập màn hình [Main.java:1932-1946](app/src/main/java/com/tnlauncher/Main.java#L1932) (`sim_screen`, trong đó index 8 = `768x880` "Tesla-like climate bar" tại [Main.java:158-159](app/src/main/java/com/tnlauncher/Main.java#L158)); phân biệt dọc/ngang tại `:1995` (`H >= W * 1.05f`) và `:2001` `shortVertical`; tỉ lệ vẽ ảo `s = Math.min(W / dw, H / dh)` tại [Main.java:2004](app/src/main/java/com/tnlauncher/Main.java#L2004), `uiS` `:2013`, `FONT` `:134`; `board` `FrameLayout` `:2038`; điều phối theme tại [Main.java:2073-2080](app/src/main/java/com/tnlauncher/Main.java#L2073). Bảng màu theo theme lấy qua [Prem.java:66-73](app/src/main/java/com/tnlauncher/Prem.java#L66) (`base()`, accessors), danh sách 9 theme tại [Prem.java:13](app/src/main/java/com/tnlauncher/Prem.java#L13), 3 theme miễn phí tại `:19`.
- Component tái dùng được: [Faro.java:159](app/src/main/java/com/tnlauncher/Faro.java#L159) `Card`, `:219` `Icon` (stroke icons + `weatherIcon` `:206`); [Cristal.java:207](app/src/main/java/com/tnlauncher/Cristal.java#L207) `Glass`, `:379` `Pane`, `:604` `Speed`; [Cockpit.java:356](app/src/main/java/com/tnlauncher/Cockpit.java#L356) `Gauge`, `:547` `Tab`, `:588` `Vol`; [ObdBar.java:35](app/src/main/java/com/tnlauncher/ObdBar.java#L35) `MAX = 4`, `:37` `DEFAULT = "volt,coolant,cons,avg"`, `:393` `drawChip`; [VehiclePanel.java:49](app/src/main/java/com/tnlauncher/VehiclePanel.java#L49), [Gauge.java:20](app/src/main/java/com/tnlauncher/Gauge.java#L20).
- Widget gần nhất đã có: thẻ xe cổ điển [Main.java:2498](app/src/main/java/com/tnlauncher/Main.java#L2498) `buildCarCard()` (`speedTv` `:2579`, `Gauge` `:2589`); thẻ xe Cristal [Main.java:8836](app/src/main/java/com/tnlauncher/Main.java#L8836) `crPaneCar`, `:8856` `crRenderObd`, `:8902` `crTickObd`; thời tiết theo thành phố [Main.java:5823](app/src/main/java/com/tnlauncher/Main.java#L5823) `buildFaroWeather`/`:5872`, [Main.java:6807](app/src/main/java/com/tnlauncher/Main.java#L6807) `buildCardsWeather`/`:6832` (thành phố `:6839`), [Main.java:8673](app/src/main/java/com/tnlauncher/Main.java#L8673) `crRenderWx` (`crWxTv` `:8132`); nhắc Bluetooth/nhạc [Main.java:15024](app/src/main/java/com/tnlauncher/Main.java#L15024) `showTrack`, `:15540` `renderTrack`, `:15013` `updatePlayIcon`, `:446` `openBtAudioApp`, `:417` `btConnReceiver`; mẫu thanh dưới [Main.java:2218](app/src/main/java/com/tnlauncher/Main.java#L2218) `buildTop`, `:12093` `buildPremiumTop`, `:6055` `buildFaroDock`, `:6617` `buildCardsPlayer`.

**Dữ liệu: có sẵn vs phải tạo mới:**
| Ô trong ảnh mẫu | Nguồn hiện có | Trạng thái |
|---|---|---|
| Tốc độ, RPM, nhiệt độ nước, điện áp 12V, nhiên liệu, tiêu thụ, ODO, AVG | `Obd.SPEED` 0x0D [Obd.java:186](app/src/main/java/com/tnlauncher/Obd.java#L186), `RPM` `:185`, `VOLT` `:184` (ATRV), `FUEL` `:190`, `CONSUMPTION` `:225`, `ODO` `:232`, `AVG` `:237`; [Main.java:22344](app/src/main/java/com/tnlauncher/Main.java#L22344) `obdLive`, `:22363` `obdEnsure`, `:14824` `showSpeed`, `:14446` `obdKmh`, `:14459` `obdRpm`; [ObdService.java:33](app/src/main/java/com/tnlauncher/ObdService.java#L33), [Obd.java:1182](app/src/main/java/com/tnlauncher/Obd.java#L1182) `summary()`, [Elm.java:490](app/src/main/java/com/tnlauncher/Elm.java#L490) `value()`, [Elm.java:689](app/src/main/java/com/tnlauncher/Elm.java#L689) `Demo` | Có sẵn |
| Giờ, ngày, lịch trong tuần | [Main.java:14299](app/src/main/java/com/tnlauncher/Main.java#L14299) `updateClock()` (ngày qua `I18n.sdf`), `:14346` `greetingText`, `java.util.Calendar` | Giờ/ngày có; **sự kiện lịch không có** |
| Thành phố, nhiệt độ, điều kiện thời tiết, icon | [Weather.java:19-34](app/src/main/java/com/tnlauncher/Weather.java#L19) `Now`, `:44` `fetch` (Open-Meteo), `:192` `city` (Geocoder/BigDataCloud), `:228` `icon`; [Main.java:17112](app/src/main/java/com/tnlauncher/Main.java#L17112) `maybeWeather`; 76 icon trong `app/src/main/assets/ic/` (có `battery_charging_full.png`, `bluetooth.png`, `music_note.png`, `tire_repair.png`) | Có sẵn |
| Nhắc bật Bluetooth để phát nhạc / tên bài | [Main.java:15024](app/src/main/java/com/tnlauncher/Main.java#L15024) `showTrack`, `:15540` `renderTrack`, `BtBridge`/`NowPlaying` | Có sẵn |
| Số dặm còn lại 288 KM, % pin EV 64%, số dặm 0 km/h trên cụm | **Không có** — `Obd.FUEL` là % bình xăng, `Obd.VOLT` là điện áp 12V, **không được gán nhãn thành SOC/xăng xe điện** | Cần nguồn CAN/UDS riêng hoặc ẩn/cho cấu hình |
| Cần số P/R/N/D, ECO, airbag, biển số, nhiệt độ cabin, quạt, sưởi ghế, chế độ xe, điều khiển HVAC | **Không có** — [Obd.java:1042-1071](app/src/main/java/com/tnlauncher/Obd.java#L1042) chỉ nhắc số ở văn bản tư vấn; [Elm.java:490-513](app/src/main/java/com/tnlauncher/Elm.java#L490) không giải mã các PID này | Cần đặc tả xe / nguồn ngoài; không bịa số liệu |

**Đề xuất triển khai:**
1. Chọn một trong hai hình thức: (a) đăng ký theme/widget mới trong `Prem.IDS`/`known`/`name`/`desc` + `Main.build0` `:2073` + `premiumGallery` `:12528`; hoặc (b) thêm **thẻ CarInfo tuỳ chọn** vào Faro/Cristal/Cockpit để đồng bộ giao diện hiện tại mà không tách theme. Khuyến nghị (b) trước, vì tận dụng được `Faro.Card`/`Cristal.Glass`/`Cockpit.Tab` và bộ màu `Prem` cho cả sáng/tối/hệ thống.
2. Bố cục 3 cột + thanh dưới vẽ trong không gian toạ độ ảo đã scale (`Main.java:2004`), responsive `2340x1080` landscape và portrait (`Main.java:1995`): cột trái = tốc độ/OBD + trạng thái xe; cột giữa = thời tiết `Weather.Now` + giờ/ngày; cột phải = nhắc Bluetooth nhạc + lịch tuần; thanh dưới = dock nút dùng `Faro.Card`/`Cockpit.Tab`, với **fallback rõ ràng "không có dữ liệu HVAC"** thay vì nút giả.
3. Các ô không có nguồn (P/R/N/D, ECO, SOC, dặm còn lại, airbag, sưởi ghế, lịch sự kiện) chỉ hiển thị khi có adapter dữ liệu thực; mặc định ẩn hoặc để người dùng cấu hình. **Tuyệt đối không đổi nhãn `Obd.VOLT`/`Obd.FUEL` thành pin EV.**
4. Thêm khoá tiếng Tây Ban Nha nguồn vào **13 catalog** `app/src/main/assets/i18n/*.txt` ([I18n.java:24-28](app/src/main/java/com/tnlauncher/I18n.java#L24), `:63-105`, `:124`, `:153`; ví dụ `en.txt:12` "Música Bluetooth"), rồi dịch `vi.txt`; chạy `.github/scripts/i18n_check.py` → 0 lỗi.
5. QA hooks có sẵn trong `Main.testHook` (`:859-1349`): `sim:N` `:1334`, `clima` `:1337`, `vel:N` `:1338`, `tema-premium:<id>` `:1193`, `obd-demo` `:920`, `obd-vel-demo:1` `:943`, `obd-barra:1` `:984`, `pista-demo` `:1107`, `hora-demo` `:903`, `tema:claro/oscuro/sistema` `:1124`, `idioma` `:1332`. Thêm hook riêng cho widget nếu cần, chụp ảnh trên AVD `2340x1080` qua [capturas.sh:15,23,70-195](.github/scripts/capturas.sh#L15), [regresion.sh:86-229](.github/scripts/regresion.sh#L86), [obd.sh:45](.github/scripts/obd.sh#L45), [obdvel.sh:31-33](.github/scripts/obdvel.sh#L31); lưu `.tmp-qa/`.

---

## 4. Trình tự triển khai đề xuất (ưu tiên rủi ro → giá trị)

| Đợt | Việc | Tiêu chí xong | Rủi ro |
|---|---|---|---|
| 0 | Chốt quyết định chủ repo: **license = Phương án B (đã chốt & xong 2027-01-02)**; còn chờ chốt dọn history force-push, gỡ Play/Ko-fi, bộ icon cuối | License xong; các quyết định còn lại chưa có | Chặn đợt 1 & 5 |
| 1 | CI icon guard + kiểm tra `update.json`/Play/Ko-fi + `values-vi` + SOAT/địa danh | `android.yml` fail khi PNG hỏng; `i18n_check.py` 0 lỗi; không còn link Play 404 | Thấp |
| 2 | **ĐÃ XONG (2027-01-02)**: khoá RSA riêng + secret `LIC_PRIVATE_KEY_PEM` + workflow guard + nhánh `licencias` + verify OpenSSL/Java/âm tính | 2 run success, raw + CDN 200, `Lic.valid()` = true; còn tuỳ chọn QA mở theme trên AVD | Đã xử lý |
| 3 | Thêm unit test + tách helper khỏi `Main.java` + phân loại catch rỗng | `./gradlew testDebugUnitTest` xanh; số dòng `Main.java` giảm dần | Trung bình |
| 4 | PiP compatibility screen + TPMS design + MapWin mở rộng + CarInfoWidget | Từng tính năng có QA hook, screenshot AVD `2340x1080`, regression xanh | Cao (cần đặc tả xe/nguồn TPMS) |
| 5 | Dọn Git history + bỏ `link-prueba.key` (nếu được duyệt force-push) | `.git` giảm mạnh, `git fsck` sạch, regression `celular-*` xanh | Cao (rewrite public history) |

---

## 5. Kiểm thử & bằng chứng bắt buộc (theo CLAUDE.md)

- AVD duy nhất: `TN_Launcher_AVD` / `emulator-5554`, landscape `2340x1080`.
- Trước mỗi lần cài: `adb -s emulator-5554 shell pm list packages | grep com.tnlauncher.debug`, nếu có → `adb -s emulator-5554 uninstall com.tnlauncher.debug`.
- Mọi log/screenshot/evidence → `.tmp-qa/`.
- Trước commit: `git diff --check`, `.github/scripts/i18n_check.py` (nếu đổi i18n), quét secret/key, `git status` sạch artefact.
- Commit & push trực tiếp `main`; **không tạo branch mới**.

---

## 6. Câu hỏi cần chủ repo chốt trước khi sửa

1. **License (ĐÃ CHỐT & XONG — Phương án B, 2027-01-02)**: chủ repo chọn cặp RSA riêng cho TN Launcher. Đã tạo/tải secret `LIC_PRIVATE_KEY_PEM`, đổi `Lic.java PUB` và `licencia.yml`, tạo nhánh `licencias`, xác minh 2 run thành công + OpenSSL + Java + âm tính. **Không còn câu hỏi mở về khoá**; lưu ý license cũ của StradaOS / bản phát hành trước 2027-01-02 không còn hợp lệ, cần phát hành lại cho người đã mua nếu có. Còn tuỳ chọn: QA mở theme `faro` trên AVD `emulator-5554`.
2. **Google Play & Ko-fi**: Play listing có đang bị gỡ/tạm ngưng hay chưa từng phát hành? Ko-fi `ko-fi.com/tnlauncher` có còn là kênh ủng hộ hợp lệ không? (Quyết định gỡ hay giữ các đoạn tương ứng trong `update.json`, `README`, `site`, i18n.)
3. **Icon**: giữ bộ icon nhẹ hiện tại (788–2150 B) hay quay lại bộ chi tiết từ commit `7e31660` (4199–34754 B)?
4. **Git history**: có đồng ý force-push rewrite lịch sử `main` để giảm ~900 MB và xoá `link-prueba.key` không? Nếu có, `link-falso.py` sẽ lấy khoá thử ở đâu?
5. **TPMS & widget xe**: xe đích là VinFast nào và nguồn dữ liệu áp suất lốp/số dặm còn lại/pin là OBD, BLE, hay không có (chỉ hiển thị khi có nguồn)? Có cho phép dùng lại bố cục 3 cột của ảnh mẫu nhưng không dùng logo VF/biển số thật không?
