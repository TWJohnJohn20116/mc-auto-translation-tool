# Fabric 26.x shared sources

Fabric 26.x modules compose their sources from this directory through
`platforms/fabric/26.x/shared.gradle`.

- `common`: code and resources shared by every 26.x build.
- `api/26.1-26.1.2`: client API calls used by 26.1, 26.1.1, and 26.1.2.
- `api/26.2`: client API calls introduced by 26.2.
- `api/26.1-26.3`, `api/26.4`: the drawing calls that 26.4 changed. The settings screens, the HUD
  capsule and the entry on the language screen live in `common` and reach the game through
  `GameScreen`, `DrawnButton`, `ClippedTextBox` and `GameTextures`; keep these four in step.
- `api/26.1-26.2`, `api/26.3-26.4`: `FolderOpener`, which 26.3 moved to another class.

Each version directory contains only dependency coordinates and applies the shared
build script. Keep version-specific differences in the smallest applicable API
layer instead of copying a complete source tree.
