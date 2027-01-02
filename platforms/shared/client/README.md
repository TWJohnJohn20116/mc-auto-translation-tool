# Sources shared by every version and loader

Fabric, Forge and NeoForge all compile against Mojang's names (Fabric 1.14.4 to 1.21 through Loom's
Mojang mappings, 26.x because the game ships with them; Forge 1.16.5 uses MCP's class names, see Names below), so
one copy of the screens, the text handling, the HUD capsule and the mixins serves all three. Up to 1.15.2 only
Fabric and Forge 1.8.9 and 1.12.2 build it, and up to 1.14.3, where Mojang published no names, the ones these sources use are listed in
`platforms/fabric/shared/client/mappings`. `sources.gradle` in this directory mounts it; a loader adds its
entry point and its metadata:

- Fabric: `platforms/fabric/shared/client`.
- Forge: `platforms/forge/shared/entrypoints` and `platforms/forge/shared/mixins`, applied by
  `platforms/forge/shared.gradle` and, for 1.16.5 to 1.20.1, by `platforms/forge/modern/shared.gradle`.
- Forge 1.8.9 and 1.12.2: `platforms/forge/legacy`, two standalone builds. They have no mixins: `GameTransformer` puts the calls
  into the game and `GameHooks` answers them; the `mixin` packages are left out.
- NeoForge: `platforms/neoforge/shared/entrypoints` and `platforms/neoforge/shared/metadata`, applied by
  `platforms/neoforge/shared.gradle`; 1.20.1 has a build script of its own and the entry point of Forge 1.20.1.

An entry point owns a `GameClient`, registers `keys()`, forwards the client tick and outgoing chat, and
calls `start()`. Nothing in this directory may import a class of a loader.

The Java package is still `org.universaltranslator.fabric`, from the time when only Fabric used these sources.

## Layers

- `common`: everything that is the same in every version, including the service logos.
- `api/<first>-<last>` or `api/<version>`: the few classes through which `common` reaches the game.

The directory name is the whole rule: `api/1.20-1.21.5` is compiled by 1.20 through 1.21.5. `layers.gradle`
reads the names against its list of versions, and an unreadable name fails the build. There is no other table.

| Where the game changed | Classes with a copy on each side |
| --- | --- |
| 1.4.7 → 1.5.1 | `ChatLinesMixin`, which keeps the messages itself before; `PictureFile` |
| 1.6.1 | `ResourceLocation` and `OverlayLine` stand in for the game's own up to 1.5.2; `GameTextsReader`, `PlayerName`, `GameGui` |
| 1.7.2 | `Component`, `Style` and `ChatFormatting` stand in for the texts of the game up to 1.6.4; `Styles`, `Texts`, `ServerAddress`, `NewKey`, `GameLog` |
| 1.7.4 | `GlobalKeys`, `WindowScale` |
| 1.8 | `GameThread`, `BufferBuilder`, `ChatRows` and `KeyCombos` do what the game does not up to 1.7.10; `GameBox`, `Pictures`, `Corner`, `Quads`, `PlayerNames`, `BookViewScreenMixin` |
| 1.8.2 | `Corner`, `Quads`, `HoverText`, `WindowScale` |
| 1.9 | `ButtonSound`, `FolderOpener`, `BossBarHudContextMixin` |
| 1.11, 1.12 | `LanguageCode`; `GameTooltip`, `Narration`, `ScreenMixin` |
| 1.13 | `InputConstants`, `KeyCodes`, `Window`, `GuiEventListener` and `ScreenParts` stand in for what LWJGL 3 and the widgets brought; `GameBox`, `Clipboard`, `ChosenKey`, `LanguageFormat`, `FolderOpener`, `SettingsEntryButton` |
| 1.14 | `BookEditScreenMixin`, `Narration`, `Pictures`, `ScreenParts`, `SettingsEntryMixin`, `SpokenBox`; `AbstractWidget` and `AbstractButton` stand in for the game's own in 1.13.x |
| 1.15 | `BoxTextMixin`, `CommandSuggestionsMixin`, `GameWindow`, `TextRendererMixin` |
| 1.16 | everything that draws or styles a text (`GamePainter`, `GameScreen`, `Styles`, `Texts`, `TextBox`, `BookViewScreenMixin`, the text mixins …); `ColoredText` and `ChatRow` write styles as formatting codes up to 1.15.2 |
| 1.16.2 | `BookViewScreenMixin`, `ChatLinesMixin`, `TextRendererMixin`, `TextWidthMixin`, `Texts`; `FormattedCharSequence` and `WrappedText` stand in for the game's own up to 1.16.1 |
| 1.17 | `Pictures`, `Quads`, `ScreenParts`, `SettingsEntryMixin`, `SpokenBox`, `SpokenButton` |
| 1.18.2 | `GameLog` |
| 1.19 | `GameResources`, `LanguageFiles`, `LiteralText`, `Texts` |
| 1.19.1 | `ChatLinesMixin`, `ChatSender`, `GameGui`, `Narration` |
| 1.19.3 | `ChatSender`, `SpokenBox`, `SpokenButton`, `WidgetPlace` |
| 1.19.4 | `ClientLanguageMixin`, `TextRendererMixin` |
| 1.20 | `DrawnButton`, `GamePainter`, `GameScreen`, `InGameHudStatusIndicatorMixin`, `Pictures`, `ScreenBase`, `ScreenMixin`, `SplashRendererMixin`, `TextArea`, `TextBox` |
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

## Names

Up to 1.19.4 some classes and methods did the same under another name. A copy of a source that differs in
nothing but such a word is not written: the source uses the newer name, `names/<versions>/all.properties` (or
`fabric.properties`, `forge.properties`) lists the older one, and `names.gradle` exchanges them in a copy under
`build/generated/client-names` before compiling. From 1.20 on there is no table and the sources are compiled as
they are. A bare method name is exchanged in every file, so only add one that means the same everywhere; what
stands inside a text stays, because a mixin names the methods of all versions itself.

Forge 1.8.9 and 1.12.2 have names of their own: `names/<version>/names.tiny` lists the released name, the SRG name and the
one used here for every class and member the shared sources touch, and the build turns it into the mappings ForgeGradle
reads. A method the game declares in an interface is listed there too.

The sources up to 1.16.x are compiled for Java 8, so `common` and every range that covers them keep to Java 8.

A mixin that names a method under two names (`method = {"a", "b"}`) covers versions that renamed it; the build
fails only when none of them exists.

`validateDualLayerApiParity` rejects duplicated, missing and single-copy files, and compares the copies of
neighbouring ranges member by member; a member that differs on purpose is listed there with its reason.
