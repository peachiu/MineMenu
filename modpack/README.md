# MineMeBoostXray Modpack

A ready-made pack: **Minecraft 1.21.1 + Fabric Loader + MineMeBoostXray + FPS mods**. Each release has it as
`MineMeBoostXray-<version>-Modpack.mrpack` next to the normal jar.

## What's in it

The exact versions are in `mods.lock.json`:

- **Performance:** Sodium, Lithium, FerriteCore, ImmediatelyFast, Entity Culling, ModernFix, Dynamic FPS;
- **Shaders:** Iris;
- **Options:** Sodium Extra, Reese's Sodium Options, Mod Menu;
- **Required by the others:** Fabric API, Text Placeholder API;
- **And MineMeBoostXray itself.**

With Sodium, MineXray's Classic X-Ray is off (use Ore ESP). With Iris, MineBoost's Render Scale and Impostors switch themselves off, since Iris has its own.

## Importing it

- **Modrinth App:** **+** (Create instance) → **Import** → choose the `.mrpack` file.
- **Prism Launcher:** **Add Instance** → **Import** → choose the `.mrpack` file.
- **ATLauncher:** **Import** → choose the file.

The official Minecraft launcher can't import packs; for it, use the normal jar (see the main README).

## For developers

- `python3 resolve.py`: picks the newest stable version of each mod for 1.21.1 Fabric (and their required dependencies) and writes `mods.lock.json`. Test the result before committing.
- `python3 make_mrpack.py <jar> <version> <out.mrpack>`: builds the pack; the release workflow runs it.
