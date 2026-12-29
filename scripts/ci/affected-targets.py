#!/usr/bin/env python3
"""Decide which build.yml targets a run must build (#221).

The authoritative target list is scripts/ci/build-targets.json. This script turns it into the
platform_matrix / legacy_matrix outputs consumed by build.yml via fromJSON:

  --mode all        push main, or workflow_dispatch without targets: every target
  --mode requested  workflow_dispatch targets=...: only the named targets (legacy = all 7 legacy
                    targets, release = no build targets; release-assets is gated separately by plan)
  --mode changed    pull_request: map git diff paths to the targets they can affect

The path map is deliberately conservative. Anything not known to be documentation, website,
downloads or a tree that only legacy-targets.yml builds falls back to every target. Shared layers
that are compiled by more than one loader (Forge 1.21 / modern sources are reused by NeoForge)
expand to every consumer, never to just the directory name.

Empty matrices are represented by a one-entry sentinel {"target": "none", ...}. GitHub rejects
{"include": []}; the corresponding build job has a job-level if on the count output so the sentinel
never runs. ci-status accepts a skipped matrix job only when its count is exactly 0.
"""

import argparse
import json
import sys
from pathlib import Path

DEFAULT_GROUPS = Path(__file__).with_name("build-targets.json")
GROUPS = ("platform", "legacy")


def load_groups(path):
    with open(path, encoding="utf-8") as handle:
        groups = json.load(handle)
    for name in GROUPS:
        if not isinstance(groups.get(name), list):
            raise ValueError("build-targets.json 缺少 %s 清單" % name)
    return groups


def names_of(groups, *group_names):
    return {entry["target"] for name in group_names for entry in groups[name]}


def _under(path, prefix):
    return path == prefix or path.startswith(prefix + "/")


def _shared_26_targets(groups):
    # platforms/shared/26.x and the layers it mounts from platforms/fabric/shared are compiled by all
    # three loaders. NeoForge 26.x is only in legacy-targets.yml today; the prefix is listed so that
    # adding one to build.yml will not silently miss changes.
    return {
        name for name in names_of(groups, *GROUPS)
        if name.startswith(("fabric-26.", "forge-26.", "neoforge-26."))
    }


def _fabric_targets(path, groups):
    fabric = {name for name in names_of(groups, *GROUPS) if name.startswith("fabric-")}
    if _under(path, "platforms/fabric/26.x"):
        return {"fabric-26.x"} & fabric
    # Fabric 1.20.x compiles two layers that live in the 1.21 tree (rootForLayer in
    # platforms/fabric/legacy/shared.gradle): the shared settings screens and input/pre-1.21.9.
    # Everything else under 1.21 is only compiled by fabric-1.21.x.
    if _under(path, "platforms/fabric/1.21/shared/screens/1.20.1-1.21.11") or _under(
        path, "platforms/fabric/1.21/shared/input/pre-1.21.9"
    ):
        return {"fabric-1.21.x", "fabric-1.20.x", "fabric-1.20.1"} & fabric
    if _under(path, "platforms/fabric/1.21"):
        return {"fabric-1.21.x"} & fabric
    if _under(path, "platforms/fabric/1.20"):
        return {"fabric-1.20.x", "fabric-1.20.1"} & fabric
    if _under(path, "platforms/fabric/1.19"):
        return {"fabric-1.19.x", "fabric-1.19.2"} & fabric
    if _under(path, "platforms/fabric/1.17-1.18"):
        return {"fabric-1.17-1.18.x"} & fabric
    if _under(path, "platforms/fabric/1.16"):
        return {"fabric-1.16.x", "fabric-1.16.5"} & fabric
    # These trees are only built by legacy-targets.yml (schedule / workflow_dispatch), never by
    # build.yml. Their shared directories are not compiled by any build.yml target either.
    for prefix in (
        "platforms/fabric/1.0-1.8",
        "platforms/fabric/1.8-1.12",
        "platforms/fabric/1.0-1.12",
        "platforms/fabric/1.13",
        "platforms/fabric/1.14-1.15",
    ):
        if _under(path, prefix):
            return set()
    # Keep in sync with sourceDirs in platforms/shared/26.x/sources.gradle.
    for prefix in (
        "platforms/fabric/shared/base",
        "platforms/fabric/shared/common",
        "platforms/fabric/shared/settings/modern",
    ):
        if _under(path, prefix):
            return fabric | _shared_26_targets(groups)
    # platforms/fabric/shared, legacy, modmenu, bundles and any unknown Fabric path: every Fabric
    # target in build.yml is safer than guessing that a shared file is unused.
    return fabric


def _forge_targets(path, groups):
    all_names = names_of(groups, *GROUPS)
    forge_family = {
        name for name in all_names
        if name.startswith("forge-") or name.startswith("neoforge-")
    }
    if _under(path, "platforms/forge/26.x"):
        # NeoForge 26.x takes pack.mcmeta from here; today none of those targets are in build.yml,
        # but keeping the prefix here means adding one will not silently miss changes.
        return {
            name for name in all_names
            if name.startswith("forge-26.") or name.startswith("neoforge-26.")
        }
    if _under(path, "platforms/forge/1.21"):
        # NeoForge 1.21.x reuses platforms/forge/1.21/shared (and its family layers).
        return {
            name for name in all_names
            if name.startswith("forge-1.21.") or name.startswith("neoforge-1.21.")
        }
    if _under(path, "platforms/forge/modern"):
        modern = {
            "platforms/forge/modern/1.16.5": {"forge-1.16.5"},
            "platforms/forge/modern/1.18.2": {"forge-1.18.2"},
            "platforms/forge/modern/1.19.2": {"forge-1.19.2"},
            "platforms/forge/modern/1.20.1": {"forge-1.20.1", "neoforge-1.20.1"},
        }
        for prefix, names in modern.items():
            if _under(path, prefix):
                return names & all_names
        # modern/shared or an unlisted modern path is consumed by all modern Forge targets;
        # neoforge-1.20.1 also builds from the modern tree.
        return {
            "forge-1.16.5", "forge-1.18.2", "forge-1.19.2", "forge-1.20.1", "neoforge-1.20.1",
        } & all_names
    if _under(path, "platforms/forge/legacy"):
        # Standalone Forge 1.8.9 / 1.12.2 live only in legacy-targets.yml, not in build.yml.
        return set()
    # platforms/forge/shared (screens/widgets/runtime/common used by Forge and NeoForge),
    # platforms/forge/shared.gradle, and unknown Forge paths: every Forge-family target.
    return forge_family


def _neoforge_targets(path, groups):
    neo = {name for name in names_of(groups, *GROUPS) if name.startswith("neoforge-")}
    if _under(path, "platforms/neoforge/1.20.1"):
        return {"neoforge-1.20.1"} & neo
    if _under(path, "platforms/neoforge/1.21"):
        return {name for name in neo if name.startswith("neoforge-1.21.")}
    if _under(path, "platforms/neoforge/1.20") or _under(path, "platforms/neoforge/26.x"):
        # NeoForge 1.20.4+/26.x are built only by legacy-targets.yml, never by build.yml.
        return set()
    # platforms/neoforge/shared, shared.gradle and unknown NeoForge paths: every NeoForge target
    # in build.yml. Shared entrypoints/metadata layers are cross-version by design.
    return neo


def targets_for_path(path, groups):
    path = str(path).strip().replace("\\", "/")
    while path.startswith("./"):
        path = path[2:]
    all_names = names_of(groups, *GROUPS)
    # gradle/jar-contents.gradle packs these two files into every platform JAR.
    if path == "docs/en/THIRD_PARTY_OFFLINE.md":
        return set(all_names)
    if path.startswith(("docs/", "website/", "downloads/")):
        return set()
    if path == ".gitignore" or path.endswith(".md"):
        return set()
    if path.startswith("LICENSE"):
        return set(all_names)
    if path.startswith("platforms/"):
        parts = path.split("/")
        if len(parts) >= 2 and parts[1] == "fabric":
            return _fabric_targets(path, groups)
        if len(parts) >= 2 and parts[1] == "forge":
            return _forge_targets(path, groups)
        if len(parts) >= 2 and parts[1] == "neoforge":
            return _neoforge_targets(path, groups)
        if _under(path, "platforms/shared/26.x"):
            return _shared_26_targets(groups)
        return set(all_names)
    # translator-core, build.gradle, settings.gradle, gradle.properties, gradle/, wrapper files,
    # .github/ (workflow itself), scripts/ and anything unrecognised: conservative full build.
    return set(all_names)


def affected_names(paths, groups):
    cleaned = [str(path).strip() for path in paths if str(path).strip()]
    if not cleaned:
        # An empty diff means the change information is unavailable, not that nothing is affected.
        return names_of(groups, *GROUPS)
    selected = set()
    for path in cleaned:
        selected |= targets_for_path(path, groups)
    return selected


def resolve_requested(requested, groups):
    known = names_of(groups, *GROUPS)
    if requested is None:
        return set(known)
    normalized = "".join(str(requested).split())
    if normalized == "":
        return set(known)
    names = [name for name in normalized.split(",") if name]
    if not names:
        raise ValueError("targets 只給了逗號或空白，沒有指定任何目標")
    keywords = {"legacy", "release"}
    unknown = [name for name in names if name not in known and name not in keywords]
    if unknown:
        raise ValueError("不存在的目標：" + "、".join(unknown))
    selected = set()
    for name in names:
        if name == "legacy":
            selected |= names_of(groups, "legacy")
        elif name != "release":
            selected.add(name)
    return selected


def select_names(groups, mode, requested="", changed_paths=None):
    if mode == "all":
        return names_of(groups, *GROUPS)
    if mode == "requested":
        return resolve_requested(requested, groups)
    if mode == "changed":
        return affected_names(changed_paths or [], groups)
    raise ValueError("未知的 mode：" + str(mode))


def build_outputs(groups, selected):
    all_names = names_of(groups, *GROUPS)
    selected = set(selected) & all_names
    platform_entries = [dict(entry) for entry in groups["platform"] if entry["target"] in selected]
    legacy_entries = [dict(entry) for entry in groups["legacy"] if entry["target"] in selected]
    platform_matrix = {
        "include": platform_entries or [{"target": "none", "java": "21", "bundle": False}]
    }
    legacy_matrix = {
        "include": legacy_entries or [{"target": "none", "java": "21"}]
    }
    return {
        "platform_matrix": json.dumps(platform_matrix, separators=(",", ":")),
        "platform_count": str(len(platform_entries)),
        "legacy_matrix": json.dumps(legacy_matrix, separators=(",", ":")),
        "legacy_count": str(len(legacy_entries)),
    }


def parse_args(argv):
    parser = argparse.ArgumentParser(description="Select build.yml targets for this run")
    parser.add_argument("--groups", default=str(DEFAULT_GROUPS))
    parser.add_argument("--mode", choices=("all", "requested", "changed"), required=True)
    parser.add_argument("--requested", default="")
    parser.add_argument("--paths-file", type=Path)
    parser.add_argument("--github-output", type=Path)
    return parser.parse_args(argv)


def main(argv=None):
    try:
        args = parse_args(argv)
        groups = load_groups(args.groups)
        changed_paths = None
        if args.mode == "changed":
            if args.paths_file is None:
                changed_paths = sys.stdin.read().splitlines()
            else:
                changed_paths = args.paths_file.read_text(encoding="utf-8").splitlines()
        selected = select_names(groups, args.mode, args.requested, changed_paths)
        outputs = build_outputs(groups, selected)
    except (OSError, ValueError, KeyError, TypeError) as error:
        print("::error::affected-targets: %s" % error, file=sys.stderr)
        return 1
    if args.github_output is not None:
        with args.github_output.open("a", encoding="utf-8") as handle:
            for key, value in outputs.items():
                handle.write("%s=%s\n" % (key, value))
        print("::notice::本次建置 %d 個目標（平台 %s、舊版 %s）" % (
            len(selected), outputs["platform_count"], outputs["legacy_count"]))
        if selected:
            print("目標：" + "、".join(sorted(selected)))
        else:
            print("沒有需要建置的目標；platform-build／legacy-build 會依 count=0 整批略過")
    else:
        json.dump(outputs, sys.stdout, ensure_ascii=False, separators=(",", ":"))
        sys.stdout.write("\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
