# Sources shared by every loader from Minecraft 1.20 on

Fabric, Forge and NeoForge all compile against Mojang's names from 1.20 on (Fabric 1.20 and 1.21 through Loom's
Mojang mappings, 26.x because the game ships with them), so one copy of the screens, the text handling, the
HUD capsule and the mixins serves all three. `sources.gradle` in this directory mounts it; a loader adds its
entry point and its metadata:

- Fabric: `platforms/fabric/shared/client-1.20-26.x`.
- Forge: `platforms/forge/shared/entrypoints` and `platforms/forge/shared/mixins`, applied by
  `platforms/forge/shared.gradle` and, for 1.20.1, by `platforms/forge/modern/shared.gradle`.
- NeoForge: `platforms/neoforge/shared/entrypoints` and `platforms/neoforge/shared/metadata`, applied by
  `platforms/neoforge/shared.gradle`; 1.20.1 has a build script of its own and the entry point of Forge 1.20.1.

An entry point owns a `GameClient`, registers `keys()`, forwards the client tick and outgoing chat, and
calls `start()`. Nothing in this directory may import a class of a loader.

The Java package is still `org.universaltranslator.fabric`. The older Fabric trees share
`platforms/fabric/shared` with these sources under that name, so it changes only when they move too.

## Layers

- `common`: everything that is the same in every version, including the service logos.
- `api/<first>-<last>` or `api/<version>`: the few classes through which `common` reaches the game.

The directory name is the whole rule: `api/1.20-1.21.5` is compiled by 1.20 through 1.21.5. `layers.gradle`
reads the names against its list of versions, and an unreadable name fails the build. There is no other table.

| Where the game changed | Classes with a copy on each side |
| --- | --- |
| 1.20.2 | `GameTextures`, `ScreenBase` |
| 1.20.3 | `LiteralText` |
| 1.20.5 | `ChatLinesMixin`, `InGameHudContextMixin` |
| 1.21 | `GameIds`, `InGameHudStatusIndicatorMixin`, `SettingsEntryMixin` |
| 1.21.2 | `GameTextures`, `DrawBatch`, `TextRendererMixin` |
| 1.21.5 | `HoverText` |
| 1.21.6 | `GamePainter`, `GameScreen`, `GameTextures`, `DrawContextMixin`, `TextRendererMixin`, `Narration`, `TextArea`, `TextBox` |
| 1.21.9 | `GameInput`, `InputScreen`, `DrawnButton`, `PlayerNames` |
| 1.21.11 | `ChatLinesMixin`, `DrawnButton`, `FolderOpener`, `GameTextures`, `LanguageFiles`, `SettingsEntryMixin` |
| 26.1 | `ChatLinesMixin`, `DrawContextMixin`, `DrawnButton`, `GameGui`, `GameInput`, `GamePainter`, `GameScreen`, `TextBox`, `InGameHudStatusIndicatorMixin` |
| 26.2 | `GameGui`, the HUD mixins |
| 26.3 | `FolderOpener` |
| 26.4 | `GameScreen`, `DrawnButton`, `TextBox`, `GameTextures`, `PlainText`, `InGameHudStatusIndicatorMixin`, `SignEditScreenMixin` |

Up to 1.21.5 the game sorts what a screen draws by depth, so `GamePainter` there raises the depth with every
layer and `BoxInk` keeps the order of boxes and text.

The layers of one version never hold the same file twice, so none overrides another. Put a difference in the
smallest class that hides it and keep the screens themselves in `common`. For a new version, reuse the
existing ranges first; when only some files of a range still fit, split the range instead of copying it.

A mixin that names a method under two names (`method = {"a", "b"}`) covers versions that renamed it; the build
fails only when none of them exists.

`validateDualLayerApiParity` rejects duplicated, missing and single-copy files, and compares the copies of
neighbouring ranges member by member; a member that differs on purpose is listed there with its reason.
