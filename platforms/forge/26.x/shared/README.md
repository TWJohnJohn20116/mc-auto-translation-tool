# Forge 26.x shared sources

`common` holds what only Forge needs: the `@Mod` class, the event listeners that drive `GameClient`,
`pack.mcmeta` and the mixin configuration. The screens, the text handling and the mixins come from
`platforms/shared/26.x`, the same copy Fabric and NeoForge compile; see its README for the source layers.

`platforms/forge/26.x/shared.gradle` applies both. NeoForge 26.x takes only `pack.mcmeta` from this directory
and has its own entry point in `platforms/neoforge/shared/entrypoints/26.x`.

The global `platforms/forge/shared.gradle` script owns common Forge build,
manifest, and metadata processing. Version directories only declare coordinates
and compatibility values.
