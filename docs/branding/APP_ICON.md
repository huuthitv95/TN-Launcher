# TN Launcher icon

## Design rationale
An original automotive-launcher identity inspired by the practical visual language of StradaOS, without copying its existing mark. The cockpit-shaped frame references the car head-unit dashboard; the TN monogram provides the primary identifier; the blue route line suggests navigation and connectivity.

## Palette
- Midnight navy: #08111E / #0C1F30
- Cyan: #2BD7E2 / #2FCAD8
- Electric blue: #488EFF
- Near-white: #E6F6F9
- Muted steel blue: #2E5B75

## Files
- `tn-launcher-icon-source.svg`: editable vector master.
- `tn-launcher-icon-1024.png`: full-resolution raster master.
- `tn-launcher-icon-512.png`: store/preview raster.
- `ic_launcher-<density>.png`: density exports, 48/72/96/144/192 px.
- `ic_launcher_foreground.xml` and `ic_launcher_background.xml`: Android vector resource starter assets.

## Android integration
The app's existing manifest references `@drawable/ic_launcher`. The five PNG density resources with that name are replaced by this design, keeping the existing resource reference intact and preserving compatibility with the project's Android 4.1+ minimum target. Adaptive-icon XML is supplied as a starter, but is not wired into the manifest because the current project deliberately targets Android API 16 and uses a legacy drawable resource reference.

## Usage
Use the square icon without text or tagline. Keep a clear margin around the cockpit frame. The icon uses shape and contrast rather than color alone, so it remains readable in grayscale. Avoid adding gradients/shadows at small sizes or placing extra text inside the icon.

## Reference
- StradaOS repository: https://github.com/lordnordic-debug/StradaOS
- TN Launcher repository: https://github.com/huuthitv95/TN-Launcher
