package com.minemeboost;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 8.0: puts mine-shader (MineMeBoostXray's own Iris shader pack, inside the jar) in the shaderpacks folder when Iris
 * is installed, so it shows up in Options > Video Settings > Shader Packs. It doesn't switch shaders on or pick it:
 * that stays the player's choice. A pack with the same name is never overwritten (it could hold the player's edits).
 *
 * <p>Runs before the game starts (preLaunch), before Iris reads its settings: if the player had picked an older
 * mine-shader, Iris is pointed at the new one and the player's options for the old one are copied over.
 */
public final class ShaderPackInstaller implements PreLaunchEntrypoint {
    private static final Pattern OLD_PACK = Pattern.compile("mine-shader\\.beta\\.[0-9.]+\\.zip");

    @Override
    public void onPreLaunch() {
        install();
    }

    static void install() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return;
        try {
            String name = read("/assets/minemeboost/shaderpack.txt").trim();
            if (name.isEmpty() || name.contains("/") || name.contains("..")) return;
            Path game = FabricLoader.getInstance().getGameDir();
            Path folder = game.resolve("shaderpacks");
            Path target = folder.resolve(name + ".zip");
            if (!Files.exists(target)) {
                try (InputStream in = ShaderPackInstaller.class.getResourceAsStream("/assets/minemeboost/shaderpacks/" + name + ".zip")) {
                    if (in == null) return;
                    Files.createDirectories(folder);
                    Path tmp = folder.resolve(name + ".zip.tmp");
                    Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                }
            }
            switchFromOlder(game.resolve("config").resolve("iris.properties"), folder, name + ".zip");
            removeOlder(folder, name + ".zip");
        } catch (Exception e) {
            // Never stop the game over this; the pack is also on the Releases page.
            org.slf4j.LoggerFactory.getLogger("minemeboost").warn("Couldn't put mine-shader in shaderpacks: {}", e.toString());
        }
    }

    /** If Iris is set to an older mine-shader, switch it to this one (its options come along). */
    private static void switchFromOlder(Path irisConfig, Path folder, String pack) throws Exception {
        if (!Files.isRegularFile(irisConfig)) return;
        List<String> lines = Files.readAllLines(irisConfig, StandardCharsets.ISO_8859_1);
        List<String> out = new ArrayList<>();
        String old = null;
        for (String line : lines) {
            if (line.startsWith("shaderPack=")) {
                String value = line.substring("shaderPack=".length()).trim();
                if (OLD_PACK.matcher(value).matches() && !value.equals(pack)) {
                    old = value;
                    line = "shaderPack=" + pack;
                }
            }
            out.add(line);
        }
        if (old == null) return;
        Path oldOptions = folder.resolve(old + ".txt");
        Path newOptions = folder.resolve(pack + ".txt");
        if (Files.isRegularFile(oldOptions) && !Files.exists(newOptions)) Files.copy(oldOptions, newOptions);
        Files.write(irisConfig, out, StandardCharsets.ISO_8859_1);
        org.slf4j.LoggerFactory.getLogger("minemeboost").info("Iris switched from {} to {}", old, pack);
    }

    /** Older mine-shader zips (ours, by name) are removed so the Shader Packs list only shows the current one.
     *  Their options files (.txt) stay. */
    private static void removeOlder(Path folder, String pack) throws Exception {
        try (var files = Files.list(folder)) {
            for (Path file : files.toList()) {
                String fileName = file.getFileName().toString();
                if (OLD_PACK.matcher(fileName).matches() && !fileName.equals(pack) && Files.isRegularFile(file)) {
                    Files.delete(file);
                    org.slf4j.LoggerFactory.getLogger("minemeboost").info("Removed the older {}", fileName);
                }
            }
        }
    }

    private static String read(String resource) throws Exception {
        try (InputStream in = ShaderPackInstaller.class.getResourceAsStream(resource)) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
