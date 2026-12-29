# Sources shared by every 26.x loader

26.x ships with Mojang's names on Fabric, Forge and NeoForge alike, so one copy of the screens, the text
handling, the HUD capsule and the mixins compiles on all three. `sources.gradle` in this directory holds
the only table of source layers; the three loaders apply it and add their entry point and metadata:

- Fabric: `platforms/fabric/26.x/shared/common`, applied by `platforms/fabric/26.x/shared.gradle`.
- Forge: `platforms/forge/26.x/shared/common`, applied by `platforms/forge/26.x/shared.gradle`.
- NeoForge: `platforms/neoforge/shared/entrypoints/26.x` and `platforms/neoforge/shared/metadata/26.x`,
  applied by `platforms/neoforge/shared.gradle`.

An entry point owns a `GameClient`, registers `keys()`, forwards the client tick and outgoing chat, and
calls `start()`. Nothing in this directory may import a class of a loader.

The Java package is still `org.universaltranslator.fabric`. The older Fabric trees share
`platforms/fabric/shared` with these sources under that name, so it changes only when they move too.

## Layers

- `common`: everything that is the same in every version, including the service logos.
- `api/<first>-<last>`: the few classes through which `common` reaches the game, one directory per range of
  versions that can share a copy.

| Class | Why it differs |
| --- | --- |
| `GameGui` | 26.2 moved the open screen and the chat behind `client.gui` |
| `FolderOpener` | 26.3 moved the call to another class |
| `GameScreen`, `DrawnButton`, `ClippedTextBox`, `GameTextures`, `RenderedTextBridge` | 26.4 changed the drawing calls |
| the HUD, sign and text field mixins | the injection points were renamed in 26.2 and 26.4 |

The layers of one version never hold the same file twice, so none overrides another. Put a difference in the
smallest class that hides it and keep the screens themselves in `common`. For a new version, reuse the
existing ranges first; when only some files of a range still fit, split the range instead of copying it.

`validateDualLayerApiParity` reads the table, rejects duplicated, missing and unused files, and compares the
copies member by member; a member that differs on purpose is listed there with its reason.
