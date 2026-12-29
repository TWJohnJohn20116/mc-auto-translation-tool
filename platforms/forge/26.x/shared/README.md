# Forge 26.x shared sources

`common` holds only `pack.mcmeta`. NeoForge 26.x takes the same file. `platforms/forge/26.x/shared.gradle`
fills in its resource pack format and refuses a value that is not the one of that version.

Everything else is shared with Forge 1.21 or with the other loaders; see
`platforms/forge/1.21/shared/README.md`.
