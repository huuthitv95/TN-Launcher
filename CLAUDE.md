# Project rules — TN Launcher

## 1. AVD installation hygiene (mandatory)

- Test only on the Android Studio AVD `TN_Launcher_AVD` (`emulator-5554`), never LDPlayer, always in landscape `2340x1080` (car head-unit emulation).
  - AVD definition: `C:\Users\ZGAMESVN\.android\avd\TN_Launcher_AVD.avd\config.ini` — `hw.lcd.width=2340`, `hw.lcd.height=1080`, `hw.lcd.density=440`, `hw.initialOrientation=landscape`, `showDeviceFrame=no`, system image `system-images;android-37.1;google_apis_playstore_ps16k;x86_64` (Android 17 / API 37). Boot with `boot_emulator` (`avd: TN_Launcher_AVD`) or `emulator -avd TN_Launcher_AVD`; verify `adb -s emulator-5554 shell wm size` = `2340x1080` and `dumpsys window` shows `land` before QA.
  - Do not run QA on LDPlayer or on a portrait/other-resolution AVD; recreate `TN_Launcher_AVD` with `avdmanager create avd -n TN_Launcher_AVD -k "system-images;android-37.1;google_apis_playstore_ps16k;x86_64" -d automotive_1080p_landscape -f` if missing, then set the landscape `2340x1080`/440dpi values above.
- Before installing a new build, always check on the emulator whether `com.tnlauncher.debug` (TN Launcher) is already installed.
- If it exists, **uninstall the old build first** (`adb -s emulator-5554 uninstall com.tnlauncher.debug`) before installing the new one. Never keep multiple/stale TN Launcher test builds on the AVD.
- Keep all temporary QA files, logs, screenshots, and generated evidence inside `.tmp-qa/`.

## 2. Git workflow (mandatory)

- Always **commit and push directly to the `main` branch** of `https://github.com/huuthitv95/TN-Launcher.git`.
- **Do not create new branches** for this project's work.
- Before committing, audit the working tree so no secrets, keystores, or stray temporary files are included; `git diff --check` and `.github/scripts/i18n_check.py` must pass when localization files changed.
- **Before every commit and push, clean up thoroughly (mandatory):** remove or tidy all log files, audit outputs, generated reports, screenshots, temporary scripts, caches, and junk/temporary files that are not meant for the repository. Do not stage or commit `.tmp-qa/`, build artifacts, or leftover QA evidence — keep the repo and the working tree clean, with only intentional source/doc/asset changes.
  - Keep all QA logs, screenshots, and generated evidence inside `.tmp-qa/` while testing, and remove/archive that folder (or clean it out) before committing and pushing so no stray temp files remain.
