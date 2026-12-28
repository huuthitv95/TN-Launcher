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

## Generated deliverables
The complete binary asset package is provided separately as `tn-launcher-icon-assets.zip` and contains:
- `tn-launcher-icon-1024.png`: 1024 px raster master.
- `tn-launcher-icon-512.png`: 512 px preview/store image.
- `tn-launcher-icon.svg`: editable vector master.
- Five density-specific PNGs: 48, 72, 96, 144 and 192 px.
- Android vector/adaptive-icon starter resources.

## Android resource integration
The manifest references `@drawable/ic_launcher`; the project maintains Android 4.1+ support (minSdk 16). The SVG source and this design note are committed in this repository. The PNG density resources in the Android app have **not** been replaced yet, because the connected GitHub file-write route used here accepts UTF-8 text only and cannot safely commit binary PNG payloads. Do not treat the local PNG package as already integrated into the app. Replace the five existing `app/src/main/res/drawable-*/ic_launcher.png` files with the corresponding PNGs from the ZIP, preserving these resource names. Do not wire the adaptive-icon XML into the manifest without raising or compatibly handling the API-level requirement.

## Use and accessibility
Use the icon-only artwork, without a wordmark or tagline, for Android launcher surfaces and small favicons. Keep the frame and monogram inside the square safe area. Contrast is high against the navy background; the distinction relies on form as well as cyan/blue color, so the silhouette remains interpretable in grayscale.

## Design references
- StradaOS: https://github.com/lordnordic-debug/StradaOS
- TN Launcher: https://github.com/huuthitv95/TN-Launcher
