package com.minemeboost;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * 8.0: puts mine-shader (MineMeBoostXray's own Iris shader pack, inside the jar) in the shaderpacks folder when Iris
 * is installed, so it shows up in Options > Video Settings > Shader Packs. It doesn't switch shaders on or pick it:
 * that stays the player's choice. A pack with the same name is never overwritten (it could hold the player's edits).
 */
final class ShaderPackInstaller {
    private ShaderPackInstaller() {
    }

    static void install() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return;
        try {
            String name = read("/assets/minemeboost/shaderpack.txt").trim();
            if (name.isEmpty() || name.contains("/") || name.contains("..")) return;
            Path folder = FabricLoader.getInstance().getGameDir().resolve("shaderpacks");
            Path target = folder.resolve(name + ".zip");
            if (Files.exists(target)) return;
            try (InputStream in = ShaderPackInstaller.class.getResourceAsStream("/assets/minemeboost/shaderpacks/" + name + ".zip")) {
                if (in == null) return;
                Files.createDirectories(folder);
                Path tmp = folder.resolve(name + ".zip.tmp");
                Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
        } catch (Exception e) {
            // Never stop the game over this; the pack is also on the Releases page.
            org.slf4j.LoggerFactory.getLogger("minemeboost").warn("Couldn't put mine-shader in shaderpacks: {}", e.toString());
        }
    }

    private static String read(String resource) throws Exception {
        try (InputStream in = ShaderPackInstaller.class.getResourceAsStream(resource)) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
