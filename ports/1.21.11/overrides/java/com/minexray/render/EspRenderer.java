package com.minexray.render;

import com.minexray.MineXrayClient;
import com.minexray.XrayConfig;
import com.minexray.XrayMode;
import com.minexray.scan.MeshData;
import com.minexray.scan.ScanCache;
import com.minexray.scan.SectionData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Draws the scanned geometry (Ore ESP, Block ESP, Fluid View, Cave Finder).
 *
 * <p>Minecraft 1.21.11 version: the lines and faces each section's mesh holds are sent as vanilla gizmos that
 * ignore occlusion, once per client tick (vanilla keeps drawing them every frame until the next tick). Same choice
 * of sections as in 1.21.1: the radius per mode, the block limit (nearest sections first), large caves only. The
 * distance fade is applied to each line's colour here instead of in a shader.
 */
public final class EspRenderer {
    /** For tests and the Overview page: layers drawn last tick. */
    public static int drawCalls;
    public static int drawnEspBlocks;
    private static final List<SectionData>[] selected = newLists();
    private static int lastChanges = -1;
    private static long lastCameraSection = Long.MIN_VALUE;
    private static int lastLayersKey;

    private EspRenderer() {
    }

    @SuppressWarnings("unchecked")
    private static List<SectionData>[] newLists() {
        List<SectionData>[] lists = new List[MeshData.LAYERS];
        for (int i = 0; i < lists.length; i++) {
            lists[i] = new ArrayList<>();
        }
        return lists;
    }

    /** 1.21.1 registered a shader here; gizmos need none. */
    public static void registerShader() {
    }

    public static void reset() {
        for (List<SectionData> list : selected) {
            list.clear();
        }
        lastChanges = -1;
        drawCalls = 0;
        drawnEspBlocks = 0;
    }

    /** Every client tick (MineXrayClient). */
    public static void render(MinecraftClient client) {
        XrayConfig config = XrayConfig.get();
        boolean esp = MineXrayClient.active(XrayMode.ORE_ESP) || MineXrayClient.active(XrayMode.BLOCK_ESP);
        boolean fluid = MineXrayClient.active(XrayMode.FLUID_VIEW);
        boolean cave = MineXrayClient.active(XrayMode.CAVE_FINDER);
        if (!esp && !fluid && !cave) {
            if (drawCalls != 0 || drawnEspBlocks != 0) {
                reset();
            }
            return;
        }
        if (!com.minemenu.esp.LineRenderer.canDraw(client)) {
            return;
        }
        Vec3d camera = client.gameRenderer.getCamera().getCameraPos();
        int espRadius = MineXrayClient.radius(MineXrayClient.espRadius(config));
        int fluidRadius = MineXrayClient.radius(config.fluidRadius);
        int caveRadius = MineXrayClient.radius(config.caveRadius);
        long cameraSection = ChunkSectionPos.asLong((int) Math.floor(camera.x) >> 4, (int) Math.floor(camera.y) >> 4, (int) Math.floor(camera.z) >> 4);
        int layersKey = java.util.Objects.hash(esp, fluid, cave, espRadius, fluidRadius, caveRadius, config.blockLimit, config.caveLargeOnly, config.caveMinVolume);
        if (ScanCache.changes() != lastChanges || cameraSection != lastCameraSection || layersKey != lastLayersKey) {
            lastChanges = ScanCache.changes();
            lastCameraSection = cameraSection;
            lastLayersKey = layersKey;
            select(camera, esp ? espRadius : 0, fluid ? fluidRadius : 0, cave ? caveRadius : 0, config);
        }
        int layersDrawn = 0;
        // Faces first, lines on top.
        int[] order = {MeshData.ESP_FILL, MeshData.FLUID_FILL, MeshData.CAVE_LINES, MeshData.FLUID_LINES, MeshData.ESP_LINES};
        for (int layer : order) {
            boolean on = layer <= MeshData.ESP_FILL ? esp : layer <= MeshData.FLUID_FILL ? fluid : cave;
            if (!on || selected[layer].isEmpty()) {
                continue;
            }
            int radius = layer <= MeshData.ESP_FILL ? espRadius : layer <= MeshData.FLUID_FILL ? fluidRadius : caveRadius;
            draw(layer, camera, config, radius);
            layersDrawn++;
        }
        drawCalls = layersDrawn;
    }

    private static boolean isLines(int layer) {
        return layer == MeshData.ESP_LINES || layer == MeshData.FLUID_LINES || layer == MeshData.CAVE_LINES;
    }

    private static void draw(int layer, Vec3d camera, XrayConfig config, int radius) {
        float fadeStart = config.fade ? radius * 0.45f : 0f;
        float fadeEnd = config.fade ? radius : 0f;
        float width = Math.max(1f, config.lineWidth);
        for (SectionData data : selected[layer]) {
            int[] v = data.mesh().layers[layer];
            double ox = data.baseX, oy = data.baseY, oz = data.baseZ;
            if (isLines(layer)) {
                for (int i = 0; i + 7 < v.length; i += 8) {
                    Vec3d a = new Vec3d(Float.intBitsToFloat(v[i]) + ox, Float.intBitsToFloat(v[i + 1]) + oy, Float.intBitsToFloat(v[i + 2]) + oz);
                    Vec3d b = new Vec3d(Float.intBitsToFloat(v[i + 4]) + ox, Float.intBitsToFloat(v[i + 5]) + oy, Float.intBitsToFloat(v[i + 6]) + oz);
                    int color = fade(v[i + 3], a, camera, fadeStart, fadeEnd);
                    if ((color >>> 24) > 4) {
                        GizmoDrawing.line(a, b, color, width).ignoreOcclusion();
                    }
                }
            } else {
                for (int i = 0; i + 15 < v.length; i += 16) {
                    Vec3d a = new Vec3d(Float.intBitsToFloat(v[i]) + ox, Float.intBitsToFloat(v[i + 1]) + oy, Float.intBitsToFloat(v[i + 2]) + oz);
                    Vec3d b = new Vec3d(Float.intBitsToFloat(v[i + 4]) + ox, Float.intBitsToFloat(v[i + 5]) + oy, Float.intBitsToFloat(v[i + 6]) + oz);
                    Vec3d c = new Vec3d(Float.intBitsToFloat(v[i + 8]) + ox, Float.intBitsToFloat(v[i + 9]) + oy, Float.intBitsToFloat(v[i + 10]) + oz);
                    Vec3d d = new Vec3d(Float.intBitsToFloat(v[i + 12]) + ox, Float.intBitsToFloat(v[i + 13]) + oy, Float.intBitsToFloat(v[i + 14]) + oz);
                    int color = fade(v[i + 3], a, camera, fadeStart, fadeEnd);
                    if ((color >>> 24) > 4) {
                        GizmoDrawing.quad(a, b, c, d, DrawStyle.filled(color)).ignoreOcclusion();
                    }
                }
            }
        }
    }

    /** The distance fade the 1.21.1 shader did: full colour up to fadeStart, gone at fadeEnd. */
    private static int fade(int argb, Vec3d pos, Vec3d camera, float fadeStart, float fadeEnd) {
        if (fadeEnd <= 0f) {
            return argb;
        }
        double distance = pos.distanceTo(camera);
        if (distance <= fadeStart) {
            return argb;
        }
        float k = (float) Math.max(0.0, 1.0 - (distance - fadeStart) / Math.max(1.0, fadeEnd - fadeStart));
        int alpha = Math.round((argb >>> 24) * k);
        return alpha << 24 | (argb & 0xFFFFFF);
    }

    private static void select(Vec3d camera, int espRadius, int fluidRadius, int caveRadius, XrayConfig config) {
        for (List<SectionData> list : selected) {
            list.clear();
        }
        List<SectionData> espSections = new ArrayList<>();
        Set<Long> largeCaves = config.caveLargeOnly && caveRadius > 0 ? CaveRegions.large(config.caveMinVolume) : null;
        for (SectionData data : ScanCache.all()) {
            MeshData mesh = data.mesh();
            if (mesh == null) {
                continue;
            }
            double d = distance(data, camera);
            if (espRadius > 0 && (mesh.has(MeshData.ESP_LINES) || mesh.has(MeshData.ESP_FILL)) && d <= espRadius + 14) {
                espSections.add(data);
            }
            if (fluidRadius > 0 && d <= fluidRadius + 14) {
                add(MeshData.FLUID_LINES, data);
                add(MeshData.FLUID_FILL, data);
            }
            if (caveRadius > 0 && d <= caveRadius + 14 && mesh.has(MeshData.CAVE_LINES) && (largeCaves == null || largeCaves.contains(data.key))) {
                add(MeshData.CAVE_LINES, data);
            }
        }
        // Block limit: the nearest sections' blocks first.
        espSections.sort((a, b) -> Double.compare(distance(a, camera), distance(b, camera)));
        int blocks = 0;
        for (SectionData data : espSections) {
            if (blocks >= config.blockLimit) {
                break;
            }
            blocks += data.mesh().espBlocks;
            add(MeshData.ESP_LINES, data);
            add(MeshData.ESP_FILL, data);
        }
        drawnEspBlocks = blocks;
    }

    private static void add(int layer, SectionData data) {
        if (data.mesh().has(layer)) {
            selected[layer].add(data);
        }
    }

    private static double distance(SectionData data, Vec3d camera) {
        double dx = data.baseX + 8 - camera.x, dy = data.baseY + 8 - camera.y, dz = data.baseZ + 8 - camera.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
