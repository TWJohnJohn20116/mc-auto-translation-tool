# Forge 1.21 shared sources

`common` holds only `pack.mcmeta`, whose pack format `platforms/forge/1.21/shared.gradle` fills in. NeoForge
1.21 takes the same file.

Everything else is shared with other trees:

- the screens, the text handling and the mixins: `platforms/shared/client`, the copy Fabric and NeoForge
  compile too;
- the `@Mod` class and the event listeners: `platforms/forge/shared/entrypoints`, whose directories name the
  versions they serve (the event bus changed in 1.21.6 and in 1.21.9);
- the mixin configuration: `platforms/forge/shared/mixins`;
- the build, manifest and `mods.toml` processing: `platforms/forge/shared.gradle`.

Version directories only declare coordinates and compatibility values.
