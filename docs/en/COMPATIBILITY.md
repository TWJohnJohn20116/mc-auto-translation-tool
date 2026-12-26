# Compatibility matrix

[简体中文](../Zh-cn/COMPATIBILITY.md) · [繁體中文](../Zh-tw/COMPATIBILITY.md) · [English](COMPATIBILITY.md) · [Back to English README](README.md)

This document records only completed validation. “Builds successfully” is not reported as
“compatible.”

## Offline startup and runtime fixes added in 1.3.6

- Compatibility mode no longer repeats newer optional switches after the first offline-engine startup failure, allowing launcher-cached older llama.cpp builds to start.
- Startup exits, timeouts, permissions, missing files, unsupported CPU instructions, and memory-pressure termination now produce focused diagnostics using only the current attempt's appended log output.
- The 1.21.x Forge and NeoForge release targets are validated on Java 21. Do not substitute Java 25: an older LWJGL native layer may terminate before a Java stack trace can be produced.
- Remove every older `MCAutoTranslationTool-*` copy from the `mods` directory when updating (the wildcard already covers all older releases, whatever their version number); keep exactly one JAR matching the game version and loader.

## Settings selection fix added in 1.3.5

- Custom settings text now always uses explicit opaque ARGB colors, so provider names and the
  selected provider remain visible on Minecraft versions that honor the alpha byte.
- A source validation task rejects six-digit transparent text colors in every settings selection
  implementation shared by the published Fabric, Forge, and NeoForge targets.

## Offline runtime and interface fixes added in 1.3.4

- When a Windows game directory contains Chinese or other non-ASCII characters, the verified GGUF
  model is exposed to the native engine through a same-volume hard link, with a one-time compatibility
  copy fallback, so llama.cpp does not receive a mojibake model path.
- Android ARM64 Java launchers are no longer mistaken for Ubuntu ARM64. They select the checksum-pinned
  official Android ARM64 build from the same llama.cpp release, and install the executable engine in
  private app storage instead of a shared-storage `noexec` mount.
- Path handling, platform selection, and native library lookup are covered by the shared core tests.
  Full Android in-game results still depend on launcher permissions, Android version, and available RAM.

## Current release validation

This table describes the current release (`<mod_version>` from `gradle.properties`); the per-version
fix notes for 1.3.6 / 1.3.5 / 1.3.4 are in the sections above.

| Minecraft | Loader | Java | Build and self-test | Launched to main menu | Full manual in-server regression |
| --- | --- | --- | --- | --- | --- |
| 1.8.9 | Forge 11.15.1.2318 | 8 | Passed | Historical baseline passed | Pending confirmation |
| 1.12.2 | Forge 14.23.5.2860 | 8 | Passed | Historical baseline passed | Pending confirmation |
| All 1.13 releases (1.13–1.13.2), single JAR | Ornithe Loader 0.19.3 / Legacy Fabric Loader 0.16.10 | 8 | Passed; exact Loader selection passed for all three versions | Pending | Pending |
| All 1.14/1.15 releases (1.14-1.15.2), single JAR | Fabric Loader 0.19.3 + Fabric API 0.28.5 | 8 | Passed; exact Loader selection passed for all eight versions | Pending | Pending |
| All 1.16 releases (1.16-1.16.5), single JAR | Fabric Loader 0.19.3 + Fabric API 0.42.0 | 8 | Passed; exact Loader selection passed for all six versions | Pending | Pending |
| 1.16.5 | Fabric Loader 0.19.3 + Fabric API 0.42.0 | 8 | Passed; metadata and Mixins checked | Pending | Pending |
| All 1.17/1.18 releases (1.17-1.18.2), single JAR | Fabric Loader 0.19.3 | 17 | Passed; exact Loader selection passed for all five versions | Pending | Pending |
| 1.16.5 | Forge 36.2.42 | 8 | Passed; SRG and refmap checked | Pending | Pending |
| 1.18.2 | Forge 40.2.21 | 17 | Passed; SRG and refmap checked | Pending | Pending |
| 1.19.2 | Fabric Loader 0.19.3 + Fabric API 0.77.0 | 17 | Passed; metadata and Mixins checked | Pending | Pending |
| All 1.19 releases (1.19-1.19.4), single JAR | Fabric Loader 0.19.3 | 17 | Passed; exact Loader selection passed for all five versions | Pending | Pending |
| 1.19.2 | Forge 43.5.2 | 17 | Passed; SRG and refmap checked | Pending | Pending |
| 1.20.1 | Fabric Loader 0.18.1 + Fabric API 0.92.11 | 17 | Passed | Pending | Pending |
| All 1.20 releases (1.20-1.20.6), single JAR | Fabric Loader 0.15.11+ | 17 / 21 | Passed; exact Loader selection passed for all seven versions | Pending | Pending |
| 1.20.1 | Forge 47.4.10 | 17 | Passed; SRG and refmap checked | Pending | Pending |
| 1.20.1 | NeoForge 47.1.106 | 17 | Passed; metadata, Mixins, and refmap checked | Passed; mod initialized | Pending |
| 1.20.4 | NeoForge 20.4.251 | 17 | Separate JAR; built and published with 1.4.1-beta3; payload differs from other versions | Pending | Pending |
| 1.20.6 | NeoForge 20.6.139 | 21 | Separate JAR; built and published with 1.4.1-beta3; payload differs from other versions | Pending | Pending |
| 1.21–1.21.1 | NeoForge family JAR (21.0.167 / 21.1.248) | 21 | Both members built with 1.4.1-beta3; payload byte-identical entry by entry after excluding metadata; metadata declares the exact union; merged artifact validated by the release workflow | Pending | Pending |
| 1.21.2–1.21.5 | NeoForge family JAR (21.2.1-beta / 21.3.97 / 21.4.157 / 21.5.98) | 21 | All four members built with 1.4.1-beta3; payload byte-identical entry by entry after excluding metadata; metadata declares the exact union; merged artifact validated by the release workflow | Pending | Pending |
| 1.21.6–1.21.8 | NeoForge family JAR (21.6.20-beta / 21.7.25-beta / 21.8.54) | 21 | All three members built with 1.4.1-beta3; payload byte-identical entry by entry after excluding metadata; metadata declares the exact union; merged artifact validated by the release workflow | Pending | Pending |
| 1.21.9–1.21.11 | NeoForge family JAR (21.9.16-beta / 21.10.64 / 21.11.45) | 21 | All three members built with 1.4.1-beta3; payload byte-identical entry by entry after excluding metadata; metadata declares the exact union; merged artifact validated by the release workflow | Pending | Pending |
| 26.1–26.1.2 | NeoForge family JAR (26.1.0.19-beta / 26.1.1.15-beta / 26.1.2.95) | 25 | All three members built with 1.4.1-beta3; payload byte-identical entry by entry after excluding metadata; metadata declares the exact union; merged artifact validated by the release workflow | Pending | Pending |
| 26.2 | NeoForge 26.2.0.59 | 25 | Separate JAR; built and published with 1.4.1-beta3; payload differs from other versions | Pending | Pending |
| 26.3 | NeoForge 26.3.0.115 | 25 | Separate JAR; built and published with 1.4.1-beta3; payload differs from other versions | Pending | Pending |
| 26.4–26.4.1 | NeoForge family JAR (26.4.0.2-beta / 26.4.1.5-beta) | 25 | Both members built with 1.4.1-beta3; payload byte-identical entry by entry after excluding metadata; metadata declares the exact union; merged artifact validated by the release workflow | Pending | Pending |
| 1.21.11 | Fabric Loader 0.18.1 + Fabric API 0.141.4 | 21 | Passed | Historical baseline passed | Pending confirmation |
| All 1.21 releases (1.21–1.21.11), single JAR | Fabric Loader 0.19.3 | 21 | Passed; Loader selection passed for all twelve versions | Pending | Pending |
| 1.21, 1.21.1, 1.21.3–1.21.11 | Forge 51.0.33–61.2.0 | 21 | Compile passed for every published game target; exact metadata ranges | 1.21.11 client initialized and reloaded resources, audio, and atlases | Pending |
| 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 | Forge 62.0.9–68.0.2 | 25 | All targets built and published with 1.4.1-beta3; 26.1–26.1.2 and 26.4–26.4.1 are family JARs with byte-identical payloads and exact union metadata | Pending | Pending |
| 26.1, 26.1.1, 26.1.2, 26.2, 26.3, single JAR | Fabric Loader 0.19.3+ | 25 | Passed; Loader selection passed for all five versions | 26.1 baseline passed | Pending |
| 26.4 single-JAR member | Fabric Loader 0.20.1 + Fabric API 0.169.3+26.4 | 25 | Passed CI build and prepare-release validation | Pending | Pending |
| 26.4.1 single-JAR member | Fabric Loader 0.20.1 + Fabric API 0.170.1+26.4.1 | 25 | Included in 1.4.1-beta3; build and prepare-release validation subject to this release CI result | Pending | Pending |

> The table mixes two kinds of Fabric rows: the single JARs are validated on Fabric Loader 0.19.3,
> while the 1.20.1 and 1.21.11 rows are historical records of the earlier per-version JARs on Loader
> 0.18.1. 1.4 ships only `fabric-all`, whose `fabric.mod.json` declares `fabricloader >= 0.19.3`, so
> an instance below 0.19.3 (including the Legacy Fabric 0.16.10 commonly used on 1.13.2) loads none
> of the embedded implementations. The Minecraft 26.4 and 26.4.1 members require Fabric Loader ≥ 0.20.1;
> the outer 0.19.3 floor only covers older members.

The stable release starts from 54 formally shipped target JARs that share the same translation core
and reduces them to 25 directly installable release JARs (26 release assets together with
`SHA256SUMS.txt`). Additional adjacent-version source targets
are build-tested separately and are not counted as stable downloads. Fabric 1.20.1 completed Loom remapping.
The Forge 1.20.1 artifact was renamed into the SRG runtime namespace and contains a refmap for all
nine Mixin classes. Forge 1.21.11 was adapted to the Forge 7 event bus and Mojmap runtime. Its
development client initialized the 1.3.4 mod and completed resource, audio, and atlas reload before
the automated session was stopped; a full manual in-server regression remains pending.

The 1.3.4 provider factory, custom JSON templates, nested response paths, signing digests, endpoint
and header safety, bounded retries, and configuration migration passed core tests without real keys or
external traffic. End-to-end provider calls still require a user's own account, quota, and region, so
this table does not describe local protocol tests as successful calls to paid APIs.

The single 1.21.x JAR embeds twelve exact-version implementations rather than widening one Mixin
build across incompatible game APIs. Each nested implementation declares one Minecraft version,
and Fabric Loader selects the exact match for 1.21, 1.21.1, 1.21.2, 1.21.3, 1.21.4, 1.21.5,
1.21.6, 1.21.7, 1.21.8, 1.21.9, 1.21.10, or 1.21.11.

Each loader's metadata declares only the member versions that passed build validation: Fabric selects an exact nested implementation, while Forge and NeoForge family JARs are merged only when member payloads are byte-identical entry by entry after excluding metadata, with the Minecraft range written as the union of exact member restrictions (and the NeoForge `neoforge` dependency range as the union of the members' original ranges). Pending launch and in-server checks remain explicitly marked; static identity or a passing build is never reported as in-game validation.

## The principle behind “support every version”

Minecraft generations use different loaders, Java versions, rendering APIs, and text-component
structures. One JAR cannot safely cover every Java Edition version. The project adapts
representative, long-lived versions individually and keeps a separate JAR for each release line.
A target enters the verified table only after build, launch, and in-server interface regression.

Planned candidates, in order:

1. 1.12.2 Cleanroom;
2. 1.7.10 Forge;
3. 1.16.5 Forge;
4. 1.21.1 Fabric/NeoForge;
5. later releases that retain a substantial player base.

“Nearby version” support is never guessed by widening the version range in `fabric.mod.json` or
`mods.toml`. Only members that have each passed their own build validation and whose payloads are
byte-identical entry by entry after excluding metadata are merged into a family JAR at release time,
and its metadata lists each real member by exact version; unmerged versions stay separate. For example,
the 1.20.1 JAR intentionally rejects 1.20.2, and Fabric and Forge JARs are never interchangeable.
Small descriptor or event-ABI changes can otherwise turn into startup Mixin failures. Adjacent versions
still need their own platform adapter and the same build and mapping validation; launch and in-server
regression progress is recorded in the table above.

## In-server regression checklist

- chat, scoreboard, Tab list, Action Bar, titles, and Boss Bar;
- chest/menu titles, item names and Lore, signs, books, entity names, and holographic text;
- mod settings, quest books, recipe screens, and custom modpack title screens before joining a world;
- mod/modpack text rendered through Minecraft's font is captured, while image text and custom renderers remain explicit limitations;
- text entered and sent by the player remains unchanged;
- online and local player names remain unchanged by default, and the player-name translation toggle works; server IP/domain/port always remain unchanged;
- existing Chinese is not translated again, while English fragments can be translated;
- translated-only mode does not overflow with bilingual text, and color options work;
- the `U` control panel and `F8` master toggle work at different window sizes;
- the game stays responsive and keeps the original text while a model downloads or when a download or offline engine fails.
