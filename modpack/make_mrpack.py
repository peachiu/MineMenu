#!/usr/bin/env python3
"""Builds the MineMeBoostXray modpack (.mrpack, the Modrinth pack format) from mods.lock.json and our own jar.

    python3 modpack/make_mrpack.py <MineMeBoostXray jar> <version> <output.mrpack> [mine-shader zip]

The pack lists the other mods by their Modrinth download links and hashes (the launcher downloads and checks them);
MineMeBoostXray itself is inside the pack (overrides/mods), since it isn't on Modrinth, and so is
our own shader pack, mine-shader (overrides/shaderpacks, from 8.0). Import it in the Modrinth
App, Prism Launcher or ATLauncher; it sets up Minecraft 1.21.1 with the Fabric Loader too."""
import json
import os
import sys
import zipfile


def main():
    jar, version, out = sys.argv[1], sys.argv[2], sys.argv[3]
    shader = sys.argv[4] if len(sys.argv) > 4 else None
    here = os.path.dirname(os.path.abspath(__file__))
    with open(os.path.join(here, "mods.lock.json")) as f:
        lock = json.load(f)
    files = []
    for mod in lock["mods"]:
        files.append({
            "path": mod.get("folder", "mods") + "/" + mod["file"],
            "hashes": {"sha1": mod["sha1"], "sha512": mod["sha512"]},
            "env": {"client": "required", "server": "unsupported"},
            "downloads": [mod["url"]],
            "fileSize": mod["size"],
        })
    index = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": version,
        "name": "MineMeBoostXray Modpack",
        "summary": "MineMeBoostXray with Fabric, Sodium, Iris, Lithium, other FPS mods, our own mine-shader and 5 light shader packs for Minecraft "
                   + lock["minecraft"] + ".",
        "files": files,
        "dependencies": {"minecraft": lock["minecraft"], "fabric-loader": lock["fabric_loader"]},
    }
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(index, indent=2))
        z.write(jar, "overrides/mods/" + os.path.basename(jar))
        if shader:
            z.write(shader, "overrides/shaderpacks/" + os.path.basename(shader))
    extra = " + " + os.path.basename(shader) if shader else ""
    print(f"{out}: Minecraft {lock['minecraft']}, Fabric Loader {lock['fabric_loader']}, {len(files)} files + {os.path.basename(jar)}{extra}")


if __name__ == "__main__":
    main()
