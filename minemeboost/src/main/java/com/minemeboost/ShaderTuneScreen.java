package com.minemeboost;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/** 8.0: start the mine-shader tuner (pick an FPS target) and see what it found. */
public class ShaderTuneScreen extends Screen {
    private static int targetIndex = 0;
    private final Screen parent;

    public ShaderTuneScreen(Screen parent) {
        super(Text.translatable("minemeboost.shader_tune.title"));
        this.parent = parent;
    }

    private static Text targetLabel() {
        int t = ShaderTuner.TARGETS[targetIndex];
        return Text.translatable("minemeboost.shader_tune.target", t == 0 ? Text.translatable("minemeboost.shader_tune.target_auto") : Text.literal(t + " FPS"));
    }

    @Override
    protected void init() {
        int y = this.height - 52;
        int cx = this.width / 2;
        if (ShaderTuner.running()) {
            addDrawableChild(ButtonWidget.builder(Text.translatable("minemeboost.shader_tune.cancel").formatted(Formatting.RED), b -> {
                ShaderTuner.cancel(this.client);
                clearAndInit();
            }).dimensions(cx - 100, y, 200, 20).build());
        } else {
            Text why = ShaderTuner.unavailable(this.client);
            ButtonWidget start = ButtonWidget.builder(Text.translatable("minemeboost.shader_tune.start").formatted(Formatting.LIGHT_PURPLE), b ->
                    ShaderTuner.start(this.client, ShaderTuner.TARGETS[targetIndex])).dimensions(cx - 152, y, 150, 20)
                    .tooltip(Tooltip.of(why != null ? why : Text.translatable("minemeboost.shader_tune.start_tip"))).build();
            start.active = why == null;
            addDrawableChild(start);
            addDrawableChild(ButtonWidget.builder(targetLabel(), b -> {
                targetIndex = (targetIndex + 1) % ShaderTuner.TARGETS.length;
                b.setMessage(targetLabel());
            }).dimensions(cx + 2, y, 150, 20).tooltip(Tooltip.of(Text.translatable("minemeboost.shader_tune.target_tip"))).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close()).dimensions(cx - 75, y + 24, 150, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = this.width / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, this.title.copy().formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), cx, 10, 0xFFFFFF);
        int y = 28;
        ShaderTuner.Result r = ShaderTuner.lastResult();
        if (r == null || ShaderTuner.running()) {
            for (String key : List.of("minemeboost.shader_tune.about1", "minemeboost.shader_tune.about2", "minemeboost.shader_tune.about3", "minemeboost.shader_tune.about4")) {
                for (var line : this.textRenderer.wrapLines(Text.translatable(key), Math.min(360, this.width - 40))) {
                    context.drawCenteredTextWithShadow(this.textRenderer, line, cx, y, 0xDDDDDD);
                    y += 11;
                }
                y += 4;
            }
            return;
        }
        // Results
        context.drawCenteredTextWithShadow(this.textRenderer, Text.translatable("minemeboost.shader_tune.result_target", r.target(), Math.round(r.baseline())).formatted(Formatting.GRAY), cx, y, 0xFFFFFF);
        y += 16;
        for (ShaderTuner.Run run : r.profiles()) {
            boolean chosen = run.label().equals(r.base());
            MutableText line = Text.literal(String.format("%-9s %5.0f FPS   1%% %4.0f   ", run.label(), run.avg(), run.low()))
                    .append(Text.literal(run.pass() ? "✔" : "✘").formatted(run.pass() ? Formatting.GREEN : Formatting.RED));
            if (chosen) line = Text.literal("▶ ").formatted(Formatting.LIGHT_PURPLE).append(line);
            context.drawCenteredTextWithShadow(this.textRenderer, line, cx, y, chosen ? 0xFFFFFF : 0xAAAAAA);
            y += 11;
        }
        if (!r.features().isEmpty()) {
            y += 6;
            List<String> kept = new ArrayList<>();
            List<String> skipped = new ArrayList<>();
            for (ShaderTuner.Run run : r.features()) (run.pass() ? kept : skipped).add(ShaderTuner.optionName(run.label()).getString());
            if (!kept.isEmpty()) y = wrap(context, Text.translatable("minemeboost.shader_tune.kept", String.join(", ", kept)).formatted(Formatting.GREEN), cx, y);
            if (!skipped.isEmpty()) y = wrap(context, Text.translatable("minemeboost.shader_tune.skipped", String.join(", ", skipped)).formatted(Formatting.DARK_GRAY), cx, y);
        }
        y += 6;
        String name = r.base() + (r.added().isEmpty() ? "" : " + " + r.added().size());
        y = wrap(context, Text.translatable("minemeboost.shader_tune.final", name, Math.round(r.finalAvg()), Math.round(r.finalLow())).formatted(Formatting.LIGHT_PURPLE), cx, y);
        if (r.potatoTooSlow()) y = wrap(context, Text.translatable("minemeboost.shader_tune.too_slow").formatted(Formatting.GOLD), cx, y);
        wrap(context, Text.translatable("minemeboost.shader_tune.saved").formatted(Formatting.GRAY), cx, y + 2);
    }

    private int wrap(DrawContext context, Text text, int cx, int y) {
        for (var line : this.textRenderer.wrapLines(text, Math.min(380, this.width - 30))) {
            context.drawCenteredTextWithShadow(this.textRenderer, line, cx, y, 0xFFFFFF);
            y += 11;
        }
        return y;
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }
}
