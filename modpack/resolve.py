#!/usr/bin/env python3
"""Picks the newest stable version of each mod for Minecraft 1.21.1 + Fabric on Modrinth (plus their required
dependencies) and writes mods.lock.json: file name, download URL, hashes and size. Run it to update the modpack;
make_mrpack.py only reads the lock file, so a release is always built from the exact files that were tested."""
import json
import sys
import urllib.request

GAME = "1.21.1"
API = "https://api.modrinth.com/v2"
UA = {"User-Agent": "MineMeBoostXray-modpack-builder"}
# What the pack is for: more FPS, shaders, and quality of life. (Client side only.)
MODS = ["fabric-api", "sodium", "iris", "lithium", "ferrite-core", "immediatelyfast", "entityculling", "modernfix",
        "dynamic-fps", "modmenu", "sodium-extra", "reeses-sodium-options"]
# Shader packs that look good and still run on weak PCs (they go in shaderpacks/, off until you pick one).
# (slug, part of the file name to pick when a pack comes in several sizes)
SHADERS = [("makeup-ultra-fast-shaders", ""), ("complementary-reimagined", ""), ("sildurs-vibrant-shaders", " Lite"),
           ("miniature-shader", ""), ("drdestens-shaders", "")]


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=UA)) as r:
        return json.load(r)


def newest(project, loader="fabric", file_part=""):
    versions = get(f'{API}/project/{project}/version?game_versions=%5B%22{GAME}%22%5D&loaders=%5B%22{loader}%22%5D')
    versions = [v for v in versions if any(file_part in f["filename"] for f in v["files"])]
    stable = [v for v in versions if v["version_type"] == "release"] or versions
    return stable[0] if stable else None


def main():
    lock, todo, done = [], list(MODS), set()
    while todo:
        slug = todo.pop(0)
        project = get(f"{API}/project/{slug}")
        if project["id"] in done:
            continue
        done.add(project["id"])
        version = newest(slug)
        if version is None:
            sys.exit(f"No {GAME} Fabric version of {slug}")
        file = next(f for f in version["files"] if f["primary"]) if any(f["primary"] for f in version["files"]) else version["files"][0]
        lock.append({"slug": project["slug"], "name": project["title"], "version": version["version_number"],
                     "client": project["client_side"], "server": project["server_side"],
                     "file": file["filename"], "url": file["url"], "sha1": file["hashes"]["sha1"],
                     "sha512": file["hashes"]["sha512"], "size": file["size"]})
        for dep in version["dependencies"]:
            if dep["dependency_type"] == "required" and dep.get("project_id"):
                todo.append(dep["project_id"])
    for slug, part in SHADERS:
        project = get(f"{API}/project/{slug}")
        version = newest(slug, "iris", part)
        if version is None:
            sys.exit(f"No {GAME} Iris version of {slug}")
        file = next(f for f in version["files"] if part in f["filename"])
        lock.append({"slug": project["slug"], "name": project["title"], "version": version["version_number"], "folder": "shaderpacks",
                     "client": project["client_side"], "server": project["server_side"],
                     "file": file["filename"], "url": file["url"], "sha1": file["hashes"]["sha1"],
                     "sha512": file["hashes"]["sha512"], "size": file["size"]})
    loader = next(l["loader"]["version"] for l in get(f"https://meta.fabricmc.net/v2/versions/loader/{GAME}") if l["loader"]["stable"])
    out = {"minecraft": GAME, "fabric_loader": loader, "mods": lock}
    with open("mods.lock.json", "w") as f:
        json.dump(out, f, indent=2)
    print(f"Fabric Loader {loader}")
    for m in lock:
        print(f"  {m['name']} {m['version']} ({m['file']})")


if __name__ == "__main__":
    main()
