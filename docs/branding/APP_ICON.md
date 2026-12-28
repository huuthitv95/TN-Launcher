# TN Launcher app icon

## Concept
An original automotive-launcher identity informed by StradaOS's real use case: Android car head units, dashboard controls, navigation and media. This is not a recreation of StradaOS's existing icon.

## Visual rationale
- The faceted cockpit frame evokes an in-car head-unit display.
- The bold TN monogram is the primary, recognizable signature.
- The short blue route stroke signals navigation and connectivity.
- Large geometric shapes remain distinct at launcher-icon scale.

## Palette
| Role | HEX |
|---|---|
| Midnight background | #08111E |
| Cockpit panel | #0C1F30 |
| Cyan | #2BD7E2 |
| Cyan frame | #2FCAD8 |
| Electric blue | #488EFF |
| Near-white | #E6F6F9 |
| Muted blue outline | #2E5B75 |

## Asset files
- `tn-launcher-icon.svg`: editable vector master.
- `tn-launcher-icon-1024.png`: 1024 px raster master.
- `tn-launcher-icon-512.png`: 512 px preview/store image.
- `ic_launcher-<density>.png`: raster exports at 48, 72, 96, 144 and 192 px.
- `ic_launcher_foreground.xml`, `ic_launcher_background.xml`: Android vector/adaptive-icon starter resources.

## Android resource integration
TN Launcher's main manifest currently points to `@drawable/ic_launcher`, and the app maintains Android 4.1+ support (minSdk 16). Preserve that drawable resource reference and the density-specific PNG resources to avoid raising the minimum Android API. The supplied foreground/background XML files are optional starter assets; they are not wired into the manifest by this change.

## Use and accessibility
Use the icon-only artwork, without a wordmark or tagline, for Android launcher surfaces and small favicons. Keep the frame and monogram inside the square safe area. Contrast is high against the navy background; the distinction relies on form as well as cyan/blue color, so the silhouette remains interpretable in grayscale.

## Design references
- StradaOS: https://github.com/lordnordic-debug/StradaOS
- TN Launcher: https://github.com/huuthitv95/TN-Launcher
