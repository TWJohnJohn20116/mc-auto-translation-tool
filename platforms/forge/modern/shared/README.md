# Forge legacy shared sources

Forge 1.16.5, 1.18.2, 1.19.2, and 1.20.1 use
`platforms/forge/modern/shared.gradle` for common ForgeGradle, Renamer, release,
and metadata configuration.

- `common`: stable configuration, runtime and render context up to 1.19.2, and the metadata of all four.
- `family/1.19.2-plus`: client bootstrap and rendered-text APIs of 1.19.2.

1.20.1 takes its screens, text handling and mixins from `platforms/shared/client`, like 1.21 and later. Only its
build stays here, because it is the last of those versions that runs on obfuscated names and needs the Renamer.

The other version directories retain the Mixin and client adapters whose Mojmap APIs differ.
1.18.2 keeps its own rendered-text and client bootstrap because it still uses
`TextComponent` / `TranslatableComponent` and unsigned `LocalPlayer.chat`.
