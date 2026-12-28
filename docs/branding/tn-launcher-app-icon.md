# TN Launcher app icon

Original identity asset for TN Launcher, inspired by the app's in-car navigation context without reusing the StradaOS artwork.

## Concept
A bold **TN** monogram on a midnight-blue rounded square. The diagonal of the N is reinterpreted as a road with a warm center-line dash; the small route marker suggests navigation. The icon is designed to remain legible at launcher sizes.

## Palette
- Midnight navy: `#071523`, `#0B2034`
- Teal: `#39E7D2`, `#20AFC8`
- Ice white: `#FFFFFF`, `#D8E8F3`
- Road marking: `#FFD18A`

## Android integration
The app currently declares `android:icon="@drawable/ic_launcher"` and supports minSdk 16. Keep the density-specific legacy PNG resources and their existing resource name. Copy the five folders in this change to `app/src/main/res/`:

- `drawable-mdpi/ic_launcher.png` — 48×48
- `drawable-hdpi/ic_launcher.png` — 72×72
- `drawable-xhdpi/ic_launcher.png` — 96×96
- `drawable-xxhdpi/ic_launcher.png` — 144×144
- `drawable-xxxhdpi/ic_launcher.png` — 192×192

No manifest or application-code change is required. Do not replace these with an adaptive-icon-only resource because Android versions below API 26 and the app's API 16 minimum still need the legacy drawable.

## Source
The vector master is `tn-launcher-app-icon.svg` (1024×1024). Raster exports use a 128-colour palette with alpha retained to keep packaged launcher assets small.
