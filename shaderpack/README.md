# mine-shader

MineMeBoostXray's own shader pack for **Iris** (Minecraft 1.21.1). Made to look good while staying light: about
15 KB on disk, one shadow pass at most (none on Potato), at most one extra full-screen pass (motion blur), and bloom
taken from the screen's own mipmaps.

## Getting it

- **With the jar:** if Iris is installed, MineMeBoostXray puts `mine-shader.beta.1734.2.zip` in your `shaderpacks`
  folder by itself on startup. It doesn't switch shaders on for you.
- **With the modpack:** it's already in `shaderpacks/`.
- **On its own:** `mine-shader.beta.1734.2.zip` is on the Releases page. Put it in `.minecraft/shaderpacks`.

Then: **Options → Video Settings → Shader Packs → mine-shader.beta.1734.2 → Shader Pack Settings**.

## The menu

At the top, **Profile**: Potato, Low, Balanced (the default), Normal, Ultra. Under it:

| Page | Options |
|---|---|
| Lighting | Shadows, shadow softness, shadow darkness, warm sunlight, shadow quality (512-3072), shadow distance, sun angle |
| World | Waving plants, waving leaves, water (simple / waves + sky reflection / + sun glints), fog |
| Camera | Motion blur (strength, quality), bloom (strength), vignette |
| Colours | Brightness, colour, contrast, warmth |

| Profile | Shadows | Motion blur | Bloom | Water | For |
|---|---|---|---|---|---|
| Potato | off | off | off | simple | very weak PCs, laptops on battery |
| Low | sharp, 512, 48 blocks | off | off | waves | integrated graphics |
| Balanced | soft, 1024, 64 blocks | off | on | waves | most PCs ("metade metade") |
| Normal | soft, 1536, 96 blocks | 4 samples | on | + glints | a decent graphics card |
| Ultra | very soft, 2048, 128 blocks | 8 samples | on | + glints | a good graphics card |

Changing one option after picking a profile shows the profile as "Custom".

## Files

`shaders/` is the pack itself (GLSL 1.20, the classic OptiFine/Iris format): `lib/settings.glsl` holds every option
and its default, `shaders.properties` the profiles and the menu, `lang/` the names in English and Portuguese.
The build (`minemeboost/build.gradle`, task `zipShaderPack`) zips it; the name comes from `shader_pack` in
`minemeboost/gradle.properties`.

Test it in the game: `./gradlew runClientTests -Psuite=shader -PextraMods=<folder with Iris and Sodium>` (in
`minemeboost/`). It applies each profile, takes a screenshot and measures the FPS.
