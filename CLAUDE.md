# Project rules — TN Launcher

## 1. AVD installation hygiene (mandatory)

- Test only on the Android Studio AVD `TN_Launcher_AVD` (`emulator-5554`), never LDPlayer, always in landscape `2340x1080` (car head-unit emulation).
- Before installing a new build, always check on the emulator whether `com.tnlauncher.debug` (TN Launcher) is already installed.
- If it exists, **uninstall the old build first** (`adb -s emulator-5554 uninstall com.tnlauncher.debug`) before installing the new one. Never keep multiple/stale TN Launcher test builds on the AVD.
- Keep all temporary QA files, logs, screenshots, and generated evidence inside `.tmp-qa/`.

## 2. Git workflow (mandatory)

- Always **commit and push directly to the `main` branch** of `https://github.com/huuthitv95/TN-Launcher.git`.
- **Do not create new branches** for this project's work.
- Before committing, audit the working tree so no secrets, keystores, or stray temporary files are included; `git diff --check` and `.github/scripts/i18n_check.py` must pass when localization files changed.
