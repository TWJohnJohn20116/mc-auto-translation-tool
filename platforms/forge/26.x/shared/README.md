# Forge 26.x shared sources

Forge 26.x modules compose their sources from this directory through
`platforms/forge/26.x/shared.gradle`.

- `common`: code and resources shared by every 26.x build.
- `api/26.1-26.1.2`: Minecraft client API calls used through 26.1.2.
- `api/26.2-26.3`: the nine API files that 26.2 and 26.3 use unchanged.
- `api/26.2`: 26.2's key-binding client (`InputConstants.Type.KEYSYM` / `GLFW` constants).
- `api/26.3`: 26.3's key-binding client (`InputConstants.Type.KEYBOARD` / `InputConstants.KEY_*`).
- `api/26.4`: the API fork used by 26.4 and 26.4.1.

Each entry in `sourceLayers` in `platforms/forge/26.x/shared.gradle` is an ordered
list of source layers mounted into that version's source set. When adjacent
versions share the same API adaptations, keep each identical file once in an
`api/<version-range>` layer and leave only genuine overrides in `api/<version>`;
do not copy the shared files back into a version layer. `26.2` and `26.3` are the
worked example: both mount `api/26.2-26.3`, then their own `api/26.2` or
`api/26.3` layer, which contains only `UniversalTranslatorForgeClient.java`.
Evaluate a new version against the existing shared layers (or a widened range)
before adding a version-specific copy.

NeoForge modules that reuse these Forge sources must list the same shared and
override layers in the same order in `neoforgeForgeLayers`; the NeoForge 26.2
and 26.3 modules are the example. `validateDualLayerApiParity` compares each
version's effective sources across generations, and
`validateNeoForgeModuleCoordinates` checks the declared layer lists against
`sourceLayers`.

The global `platforms/forge/shared.gradle` script owns common Forge build,
manifest, and metadata processing. Version directories only declare coordinates
and compatibility values.
