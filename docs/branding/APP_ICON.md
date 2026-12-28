# TN Launcher app icon

## Design direction

**Digital Cockpit** is an original visual identity for TN Launcher, an Android launcher for vehicle head units. The icon is designed as a compact dashboard display with a bold geometric **TN** monogram and a navigation waypoint.

This design is informed by the product category and use case of StradaOS, but it does not reuse StradaOS's orange background, black circular badge or white road/S-shaped mark.

## Palette

| Role | HEX |
|---|---|
| Midnight background | `#08111E` |
| Instrument panel | `#0C1F30` |
| Cyan | `#2BD7E2` |
| Electric blue | `#488EFF` |
| Near-white | `#E6F6F9` |
| Frame outline | `#274B63`, `#2E5B75` |

## Android resources

The active app icon is installed through the existing `@drawable/ic_launcher` reference in `app/src/main/AndroidManifest.xml`. The five raster density assets have been updated in place:

- `drawable-mdpi/ic_launcher.png` — 48 × 48 px
- `drawable-hdpi/ic_launcher.png` — 72 × 72 px
- `drawable-xhdpi/ic_launcher.png` — 96 × 96 px
- `drawable-xxhdpi/ic_launcher.png` — 144 × 144 px
- `drawable-xxxhdpi/ic_launcher.png` — 192 × 192 px

This preserves the project's regular Android build support (minSdk 16 / Android 4.1). The manifest and Play overlay are not changed, and no adaptive-icon or vector-drawable requirement is introduced.

## Source and small-size behavior

- `tn-launcher-icon.svg` is the editable 1024 × 1024 vector master.
- The 1024 px master and 512 px preview/store-size PNG are included in the accompanying asset package.
- The symbol is icon-only: no wordmark or tagline, to keep it legible at launcher and favicon sizes.
- The silhouette is defined by geometry as well as color and remains distinguishable in grayscale.
- Cyan on the navy background measures 10.75:1 contrast. Do not use the cyan alone for small marks on white (1.76:1); keep the dark icon field or use a darker cyan variant for light-background applications.

## Design source

- Reference project: https://github.com/lordnordic-debug/StradaOS
- TN Launcher: https://github.com/huuthitv95/TN-Launcher
