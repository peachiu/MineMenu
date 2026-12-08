package com.minemenu.compat;

import com.minemenu.core.Guard;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Minecraft 1.21.10 stand-in for the 1.21.11 gizmos ({@code GizmoDrawing}, {@code DrawStyle}, {@code TextGizmo}) the
 * ESP, X-Ray overlays, labels and health bars use (rewrite.txt points them here). Shapes sent during a client tick stay
 * until the next tick (like 1.21.11's tick gizmos); shapes sent while drawing a frame (e.g. from the HUD) are drawn
 * once, in the next frame. Drawn after the world, through walls when ignoreOcclusion() was asked for.
 */
public final class Gizmos {
    private static final int LINE = 0, QUAD = 1, TEXT = 2;

    private static final class Shape implements Handle {
        int kind;
        double[] p;
        int color;
        float width;
        String text;
        boolean seeThrough;

        @Override
        public Handle ignoreOcclusion() {
            seeThrough = true;
            return this;
        }
    }

    /** What GizmoDrawing returns. */
    public interface Handle {
        Handle ignoreOcclusion();
    }

    private static List<Shape> tickShapes = new ArrayList<>();
    private static List<Shape> nextTick = new ArrayList<>();
    private static List<Shape> frameShapes = new ArrayList<>();
    private static boolean inTick;
    private static boolean registered;

    private Gizmos() {
    }

    private static Shape add(Shape s) {
        register();
        if (inTick) nextTick.add(s); else frameShapes.add(s);
        return s;
    }

    private static synchronized void register() {
        if (registered) return;
        registered = true;
        ClientTickEvents.START_CLIENT_TICK.register(c -> { inTick = true; nextTick = new ArrayList<>(); });
        ClientTickEvents.END_CLIENT_TICK.register(c -> { inTick = false; tickShapes = nextTick; });
        WorldRenderEvents.END_MAIN.register(context -> Guard.run("gizmos", () -> draw(context.matrices())));
    }

    // ----- 1.21.11 API -----

    public static final class GizmoDrawing {
        private GizmoDrawing() {
        }

        public static Handle line(Vec3d a, Vec3d b, int argb, float width) {
            Shape s = new Shape();
            s.kind = LINE;
            s.p = new double[]{a.x, a.y, a.z, b.x, b.y, b.z};
            s.color = argb;
            s.width = width;
            return add(s);
        }

        public static Handle quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, DrawStyle style) {
            Shape s = new Shape();
            s.kind = QUAD;
            s.p = new double[]{a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, d.x, d.y, d.z};
            s.color = style.fill;
            return add(s);
        }

        public static Handle box(Box box, DrawStyle style) {
            List<Shape> parts = new ArrayList<>();
            double x1 = box.minX, y1 = box.minY, z1 = box.minZ, x2 = box.maxX, y2 = box.maxY, z2 = box.maxZ;
            if ((style.fill >>> 24) != 0) {
                Vec3d[] c = {new Vec3d(x1, y1, z1), new Vec3d(x2, y1, z1), new Vec3d(x2, y1, z2), new Vec3d(x1, y1, z2),
                        new Vec3d(x1, y2, z1), new Vec3d(x2, y2, z1), new Vec3d(x2, y2, z2), new Vec3d(x1, y2, z2)};
                int[][] faces = {{0, 1, 2, 3}, {4, 7, 6, 5}, {0, 4, 5, 1}, {1, 5, 6, 2}, {2, 6, 7, 3}, {3, 7, 4, 0}};
                for (int[] f : faces) parts.add((Shape) quad(c[f[0]], c[f[1]], c[f[2]], c[f[3]], DrawStyle.filled(style.fill)));
            }
            if ((style.stroke >>> 24) != 0) {
                double[][] e = {{x1, y1, z1, x2, y1, z1}, {x2, y1, z1, x2, y1, z2}, {x2, y1, z2, x1, y1, z2}, {x1, y1, z2, x1, y1, z1},
                        {x1, y2, z1, x2, y2, z1}, {x2, y2, z1, x2, y2, z2}, {x2, y2, z2, x1, y2, z2}, {x1, y2, z2, x1, y2, z1},
                        {x1, y1, z1, x1, y2, z1}, {x2, y1, z1, x2, y2, z1}, {x2, y1, z2, x2, y2, z2}, {x1, y1, z2, x1, y2, z2}};
                for (double[] l : e) parts.add((Shape) line(new Vec3d(l[0], l[1], l[2]), new Vec3d(l[3], l[4], l[5]), style.stroke, style.width));
            }
            return () -> {
                for (Shape s : parts) s.seeThrough = true;
                return parts.isEmpty() ? null : parts.get(0);
            };
        }

        public static Handle text(String text, Vec3d at, TextGizmo.Style style) {
            Shape s = new Shape();
            s.kind = TEXT;
            s.p = new double[]{at.x, at.y, at.z};
            s.color = (style.color >>> 24) == 0 ? 0xFF000000 | style.color : style.color;
            s.width = style.scale;
            s.text = text;
            return add(s);
        }
    }

    public static final class DrawStyle {
        final int stroke, fill;
        final float width;

        private DrawStyle(int stroke, float width, int fill) {
            this.stroke = stroke;
            this.width = width;
            this.fill = fill;
        }

        public static DrawStyle stroked(int color, float width) {
            return new DrawStyle(color, width, 0);
        }

        public static DrawStyle filled(int color) {
            return new DrawStyle(0, 1f, color);
        }

        public static DrawStyle filledAndStroked(int stroke, float width, int fill) {
            return new DrawStyle(stroke, width, fill);
        }
    }

    public static final class TextGizmo {
        private TextGizmo() {
        }

        public static final class Style {
            final int color;
            final float scale;

            private Style(int color, float scale) {
                this.color = color;
                this.scale = scale;
            }

            public static Style centered(int color) {
                return new Style(color, 0.32f);
            }

            public Style scaled(float scale) {
                return new Style(color, scale);
            }
        }
    }

    // ----- drawing -----

    private static final RenderPipeline LINES_THROUGH = RenderPipeline.builder(RenderPipelines.RENDERTYPE_LINES_SNIPPET)
            .withLocation(Identifier.of("minemeboost", "pipeline/gizmo_lines_through"))
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).build();
    private static final RenderPipeline QUADS_THROUGH = RenderPipeline.builder(RenderPipelines.POSITION_COLOR_SNIPPET)
            .withLocation(Identifier.of("minemeboost", "pipeline/gizmo_quads_through"))
            .withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS)
            .withBlend(BlendFunction.TRANSLUCENT).withCull(false)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).build();
    private static final RenderPipeline QUADS = RenderPipeline.builder(RenderPipelines.POSITION_COLOR_SNIPPET)
            .withLocation(Identifier.of("minemeboost", "pipeline/gizmo_quads"))
            .withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS)
            .withBlend(BlendFunction.TRANSLUCENT).withCull(false).withDepthWrite(false).build();
    private static final RenderLayer[] LINE_LAYERS = new RenderLayer[11];
    private static final RenderLayer[] LINE_LAYERS_THROUGH = new RenderLayer[11];
    private static final RenderLayer QUAD_LAYER = RenderLayer.of("minemeboost_gizmo_quads", 1 << 16, false, true, QUADS,
            RenderLayer.MultiPhaseParameters.builder().layering(RenderPhase.VIEW_OFFSET_Z_LAYERING).build(false));
    private static final RenderLayer QUAD_LAYER_THROUGH = RenderLayer.of("minemeboost_gizmo_quads_through", 1 << 16, false, true, QUADS_THROUGH,
            RenderLayer.MultiPhaseParameters.builder().build(false));

    private static RenderLayer lineLayer(float width, boolean through) {
        int w = Math.max(1, Math.min(10, Math.round(width)));
        RenderLayer[] cache = through ? LINE_LAYERS_THROUGH : LINE_LAYERS;
        if (cache[w] == null) {
            cache[w] = RenderLayer.of("minemeboost_gizmo_lines_" + (through ? "through_" : "") + w, 1 << 16, false, true,
                    through ? LINES_THROUGH : RenderPipelines.LINES,
                    RenderLayer.MultiPhaseParameters.builder().lineWidth(new RenderPhase.LineWidth(OptionalDouble.of(w)))
                            .layering(RenderPhase.VIEW_OFFSET_Z_LAYERING).build(false));
        }
        return cache[w];
    }

    private static void draw(MatrixStack matrices) {
        List<Shape> frame = frameShapes;
        frameShapes = new ArrayList<>();
        if (tickShapes.isEmpty() && frame.isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        Vec3d cam = client.gameRenderer.getCamera().getPos();
        VertexConsumerProvider.Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();
        MatrixStack.Entry entry = matrices.peek();
        for (List<Shape> list : List.of(tickShapes, frame)) {
            for (Shape s : list) {
                if (s.kind == QUAD) {
                    VertexConsumer vc = consumers.getBuffer(s.seeThrough ? QUAD_LAYER_THROUGH : QUAD_LAYER);
                    for (int i = 0; i < 12; i += 3) {
                        vc.vertex(entry, (float) (s.p[i] - cam.x), (float) (s.p[i + 1] - cam.y), (float) (s.p[i + 2] - cam.z)).color(s.color);
                    }
                }
            }
            for (Shape s : list) {
                if (s.kind == LINE) {
                    VertexConsumer vc = consumers.getBuffer(lineLayer(s.width, s.seeThrough));
                    float x1 = (float) (s.p[0] - cam.x), y1 = (float) (s.p[1] - cam.y), z1 = (float) (s.p[2] - cam.z);
                    float x2 = (float) (s.p[3] - cam.x), y2 = (float) (s.p[4] - cam.y), z2 = (float) (s.p[5] - cam.z);
                    float nx = x2 - x1, ny = y2 - y1, nz = z2 - z1;
                    float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                    if (len < 1e-6f) continue;
                    nx /= len; ny /= len; nz /= len;
                    vc.vertex(entry, x1, y1, z1).color(s.color).normal(entry, nx, ny, nz);
                    vc.vertex(entry, x2, y2, z2).color(s.color).normal(entry, nx, ny, nz);
                }
            }
        }
        consumers.draw();
        for (List<Shape> list : List.of(tickShapes, frame)) {
            for (Shape s : list) {
                if (s.kind == TEXT) {
                    DebugRenderer.drawString(matrices, consumers, s.text, s.p[0], s.p[1], s.p[2], s.color, s.width / 16f, true, 0f, s.seeThrough);
                }
            }
        }
        consumers.draw();
    }
}
