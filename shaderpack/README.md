# mine-shader

MineMeBoostXray's own shader pack for **Iris** (Minecraft 1.21.1). Made to look good while staying light: about
27 KB on disk. Effects that cost a full-screen pass (reflections, sun rays, motion blur) only run when they're on,
and on Potato there isn't even a shadow pass.

## Getting it

- **With the jar:** if Iris is installed, MineMeBoostXray puts `mine-shader.beta.1734.6.zip` in your `shaderpacks`
  folder by itself on startup. It doesn't switch shaders on for you. If you were using an older mine-shader, Iris
  is switched to the new one, your options come along, and the older mine-shader zips are removed.
- **With the modpack:** it's already in `shaderpacks/`.
- **On its own:** `mine-shader.beta.1734.6.zip` is on the Releases page. Put it in `.minecraft/shaderpacks`.

Then: **Options → Video Settings → Shader Packs → mine-shader.beta.1734.6 → Shader Pack Settings**.

## Tuned for your PC

Options → Video Settings → Shader Packs → **★ Tune mine-shader for this PC** (top left), or MineBoost → Tools, or "tune" in the Command Palette. In about 2 minutes it:

1. measures your FPS without shaders, then each profile;
2. keeps the best profile that holds the FPS target, with 15% to spare and a 1% low above 60% of the target;
3. tries the next profile's effects one by one and keeps those that fit;
4. saves the result as mine-shader's Custom settings, with a report in `config/minemeboost/shader-tune.md`.

The FPS target is automatic (about 45% of the FPS without shaders, 30-60) or one you pick.

## The menu

At the top, **Profile**: Potato, Low, Balanced (the default), Normal, Ultra. Under it:

| Page | Options |
|---|---|
| Lighting | Shadows, shadow softness, quality (512-3072), distance, darkness, sun angle, warm sunlight; flickering torches, warm torch light; glowing blocks (ores sparkle, lava, torches and lamps glow) and their strength |
| Sky | Clouds (vanilla / soft and animated / none), amount, speed; northern lights and their brightness; twinkling stars; shooting stars; sun rays (strength, quality); lens flare |
| Water | Water style (simple / waves + sky reflection / + sun glints); real reflections (the world, the sky and the sun mirrored in water and puddles) and their quality; wave height and speed; underwater wobble; caustics |
| World | Waving plants, waving leaves, lava and lily pads moving, wind; puddles in the rain; fog |
| Camera | Motion blur (strength, quality), bloom (strength), depth of field (strength), vignette, chromatic aberration, sharpen |
| Colours | Brightness, colour, contrast, warmth |

| Profile | Shadows | Sky | Water | Camera | For |
|---|---|---|---|---|---|
| Potato | off | vanilla clouds | simple | nothing extra | very weak PCs, laptops on battery |
| Low | sharp, 512 | vanilla clouds, twinkling stars | waves | vignette | integrated graphics |
| Balanced | soft, 1024 | soft clouds, northern lights, shooting stars | waves, caustics | bloom, vignette | most PCs |
| Normal | soft, 1536 | + sun rays, lens flare | + real reflections, glints, puddles | + motion blur, sharpen | a decent graphics card |
| Ultra | very soft, 3072, 160 blocks | everything, sun rays at 32 samples | reflections at 32 steps | + depth of field, chromatic aberration, motion blur at 12 samples | a strong graphics card |

Ultra switches every effect on at its highest quality. The strengths (bloom, motion blur, sun rays...) stay at
values that look good; turn them up yourself if you like. Changing one option after picking a profile shows the
profile as "Custom".

## Files

`shaders/` is the pack itself (GLSL 1.20, the classic OptiFine/Iris format):

- `lib/settings.glsl`: every option and its default;
- `shaders.properties`: the profiles and the menu;
- `lang/`: the names in English and Portuguese;
- `lib/sky.glsl`: clouds, northern lights, shooting stars;
- `composite.fsh`: reflections;
- `composite1.fsh`: sun rays;
- `composite2.fsh`: motion blur;
- `final.fsh`: bloom, depth of field, lens flare, colours.

The build (`minemeboost/build.gradle`, task `zipShaderPack`) zips it; the name comes from `shader_pack` in
`minemeboost/gradle.properties`.

Check that it compiles: `python3 shaderpack/tools/check_shaders.py` (needs `glslang-tools`). It compiles every
program with a strict GLSL compiler, under each profile plus everything on and everything off. Graphics card drivers
are stricter than Mesa, the software renderer the in-game test runs on: a pack can load there and still fail on a
real PC. The release workflow runs this check before building.

Test it in the game: `./gradlew runClientTests -Psuite=shader -PextraMods=<folder with Iris and Sodium> -PrunExtra=<run folder>`
(in `minemeboost/`). It applies each profile (read from `shaders.properties`), checks that Iris really uses the pack,
takes a screenshot and measures the FPS, then shows Ultra's effects in their own scenes: sunset with sun rays,
reflections on a pond, the night sky, glowing blocks, under water and rain.
