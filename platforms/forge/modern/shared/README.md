# Forge 1.16.5 to 1.20.1

Forge 1.16.5, 1.18.2, 1.19.2 and 1.20.1 use `platforms/forge/modern/shared.gradle` for ForgeGradle, the
Renamer, the release JAR and the metadata. `common` holds that metadata: `mods.toml` and `pack.mcmeta`.

Everything else is shared with other trees:

- the screens, the text handling and the mixins: `platforms/shared/client`, with the older names from its
  `names` directory (Forge 1.16.5 knows every class under its MCP name);
- the `@Mod` class and the event listeners: `platforms/forge/shared/entrypoints`;
- the mixin configuration: `platforms/forge/shared/mixins`.

These versions keep a build script apart from Forge 1.21 because they run on obfuscated names and need the
Renamer. Version directories only declare coordinates.
