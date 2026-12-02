package com.minemenu.ui;

import com.minemenu.core.CheatConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Command Palette (Ctrl+K): type a few letters, pick with the arrow keys or the mouse, Enter runs it.
 * Searches every hack, action, screen, FPS preset, waypoint and macro by name.
 *
 * <p>8.0.0-beta.1735: each row has a key button on the right. Click it (or press Tab on the selected row), then press
 * a key: that key now switches the hack on and off while playing (Esc cancels, Backspace removes the key).
 */
public class CommandPalette extends Screen {
    private static final int WIDTH = 360;
    private static final int KEY_W = 46;
    private static final int ROW = 13;
    private final @Nullable Screen parent;
    private TextFieldWidget field;
    private List<MenuEntry> results = List.of();
    private int selected;
    /** The entry waiting for its key (null = none). */
    private @Nullable MenuEntry waitingKey;
    private Text status = Text.empty();
    private long statusUntil;
    private boolean swallowChar;

    public CommandPalette(@Nullable Screen parent) {
        super(Text.translatable("minemenu.text.command_palette"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        String text = field != null ? field.getText() : "";
        field = new TextFieldWidget(this.textRenderer, (this.width - WIDTH) / 2, 30, WIDTH, 20, Text.translatable("minemenu.text.search"));
        field.setPlaceholder(Text.translatable("minemenu.text.type_a_hack_action_preset_or").formatted(Formatting.DARK_GRAY));
        field.setMaxLength(64);
        field.setText(text);
        field.setChangedListener(t -> refresh());
        addDrawableChild(field);
        setInitialFocus(field);
        refresh();
    }

    private void refresh() {
        String query = field.getText().trim().toLowerCase(Locale.ROOT);
        List<MenuEntry> found = new ArrayList<>();
        for (MenuEntry entry : MenuEntries.all()) {
            if (entry.matches(query)) {
                found.add(entry);
            }
        }
        // Names that start with what you typed first, then favorites, then the rest.
        found.sort(Comparator.<MenuEntry>comparingInt(e -> e.name().toLowerCase(Locale.ROOT).startsWith(query) ? 0 : 1)
                .thenComparingInt(e -> CheatConfig.get().isFavorite(e.id()) ? 0 : 1));
        int maxRows = Math.max(3, (this.height - 56 - 32) / ROW); // room for the key/status line and the description
        results = found.subList(0, Math.min(maxRows, found.size()));
        selected = Math.min(selected, Math.max(0, results.size() - 1));
    }

    private static boolean canHaveKey(MenuEntry entry) {
        return entry.kind() != MenuEntry.Kind.MACRO; // macros have their own keys (Macros screen)
    }

    private void showStatus(Text text) {
        status = text;
        statusUntil = System.currentTimeMillis() + 6000;
    }

    private void bindKey(MenuEntry entry, int keyCode, int scanCode) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            showStatus(Text.translatable("minemenu.palette.key_cancelled").formatted(Formatting.GRAY));
        } else if (keyCode == GLFW.GLFW_KEY_BACKSPACE || keyCode == GLFW.GLFW_KEY_DELETE) {
            CheatConfig.get().keys.remove(entry.id());
            CheatConfig.markDirty();
            showStatus(Text.translatable("minemenu.palette.key_removed", entry.name()).formatted(Formatting.YELLOW));
        } else {
            int key = com.minemenu.core.Keys.encode(keyCode, scanCode);
            if (key == -1) {
                showStatus(Text.translatable("minemenu.palette.key_unknown").formatted(Formatting.RED));
            } else {
                CheatConfig.get().keys.put(entry.id(), key);
                CheatConfig.markDirty();
                List<String> conflicts = com.minemenu.core.Keys.conflicts(this.client, key, entry.id());
                MutableText text = Text.translatable(entry.kind() == MenuEntry.Kind.HACK ? "minemenu.palette.key_set_hack" : "minemenu.palette.key_set",
                        com.minemenu.core.Keys.name(key), entry.name()).formatted(Formatting.GREEN);
                if (!conflicts.isEmpty()) {
                    text.append(Text.literal("  ")).append(Text.translatable("minemenu.text.this_key_is_also_s", String.join(", ", conflicts)).formatted(Formatting.RED));
                }
                showStatus(text);
            }
        }
        waitingKey = null;
        swallowChar = true; // the key may also arrive as a typed letter: keep it out of the search box
    }

    private void runSelected() {
        if (selected < 0 || selected >= results.size()) {
            return;
        }
        MenuEntry entry = results.get(selected);
        this.client.setScreen(parent);
        MenuEntries.run(this.client, parent, entry);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (waitingKey != null) {
            bindKey(waitingKey, keyCode, scanCode);
            return true;
        }
        swallowChar = false;
        if (keyCode == GLFW.GLFW_KEY_TAB && selected >= 0 && selected < results.size() && canHaveKey(results.get(selected))) {
            waitingKey = results.get(selected);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN) {
            selected = Math.min(results.size() - 1, selected + 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_UP) {
            selected = Math.max(0, selected - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            runSelected();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (waitingKey != null || swallowChar) {
            swallowChar = false;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int left = (this.width - WIDTH) / 2;
        int index = (int) ((mouseY - 56) / ROW);
        if (mouseX >= left && mouseX <= left + WIDTH && mouseY >= 56 && index >= 0 && index < results.size()) {
            selected = index;
            MenuEntry entry = results.get(index);
            if (mouseX >= left + WIDTH - KEY_W && canHaveKey(entry)) {
                // The key button: right-click removes the key, left-click waits for one.
                if (button == 1) {
                    bindKey(entry, GLFW.GLFW_KEY_BACKSPACE, 0);
                } else {
                    waitingKey = waitingKey == entry ? null : entry;
                }
                return true;
            }
            waitingKey = null;
            runSelected();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int left = (this.width - WIDTH) / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, Text.translatable("minemenu.text.command_palette").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD),
                this.width / 2, 14, 0xFFFFFF);
        int y = 56;
        for (int i = 0; i < results.size(); i++) {
            MenuEntry entry = results.get(i);
            boolean hover = mouseX >= left && mouseX <= left + WIDTH && mouseY >= y && mouseY < y + ROW;
            if (i == selected || hover) {
                context.fill(left - 2, y - 2, left + WIDTH + 2, y + ROW - 2, i == selected ? 0x80FF55FF : 0x40FFFFFF);
            }
            String kind = switch (entry.kind()) {
                case HACK -> entry.isOn() != null && entry.isOn().getAsBoolean() ? "ON " : "OFF"; // short tags, same in every language
                case ACTION -> "run";
                case SCREEN -> "open";
                case PRESET -> "FPS";
                case WAYPOINT -> "go";
                case MACRO -> "macro";
            };
            int kindColor = kind.equals("ON ") ? 0x55FF55 : kind.equals("OFF") ? 0xFF5555 : 0xAAAAAA;
            context.drawTextWithShadow(this.textRenderer, Text.literal(com.minemenu.core.Tr.get("minemenu.palette." + kind.trim().toLowerCase(java.util.Locale.ROOT), kind)), left, y, kindColor);
            Text name = Text.literal((CheatConfig.get().isFavorite(entry.id()) ? "★ " : "") + entry.name());
            context.drawTextWithShadow(this.textRenderer, name, left + 34, y, 0xFFFFFF);
            if (entry.category() != null) {
                Text cat = Text.literal(entry.category().displayName()).formatted(entry.category().color());
                context.drawTextWithShadow(this.textRenderer, cat, left + WIDTH - KEY_W - 6 - this.textRenderer.getWidth(cat), y, 0xFFFFFF);
            }
            if (canHaveKey(entry)) {
                int kx = left + WIDTH - KEY_W;
                boolean keyHover = mouseX >= kx && mouseX <= left + WIDTH && mouseY >= y - 2 && mouseY < y + ROW - 2;
                boolean waiting = waitingKey == entry;
                Integer key = CheatConfig.get().keys.get(entry.id());
                context.fill(kx, y - 2, left + WIDTH, y + ROW - 3, waiting ? 0xC0FFAA00 : keyHover ? 0xA0505050 : 0x70303030);
                String label = waiting ? "..." : key != null ? com.minemenu.core.Keys.name(key) : "+ " + com.minemenu.core.Tr.get("minemenu.palette.key", "key");
                if (this.textRenderer.getWidth(label) > KEY_W - 4) label = this.textRenderer.trimToWidth(label, KEY_W - 8) + "…";
                int color = waiting ? 0x000000 : key != null ? 0xFFFF55 : 0x888888;
                context.drawText(this.textRenderer, label, kx + (KEY_W - this.textRenderer.getWidth(label)) / 2, y, color, !waiting);
            }
            y += ROW;
        }
        if (waitingKey != null) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.translatable("minemenu.palette.press_key", waitingKey.name()).formatted(Formatting.GOLD),
                    this.width / 2, this.height - 26, 0xFFFFFF);
        } else if (System.currentTimeMillis() < statusUntil) {
            context.drawCenteredTextWithShadow(this.textRenderer, status, this.width / 2, this.height - 26, 0xFFFFFF);
        } else if (!results.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.translatable("minemenu.palette.key_hint").formatted(Formatting.DARK_GRAY),
                    this.width / 2, this.height - 26, 0xFFFFFF);
        }
        if (results.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.translatable("minemenu.text.nothing_found").formatted(Formatting.GRAY), this.width / 2, 60, 0xFFFFFF);
        } else if (selected >= 0 && selected < results.size()) {
            String description = results.get(selected).description();
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(description.length() > 90 ? description.substring(0, 88) + "..." : description)
                    .formatted(Formatting.GRAY), this.width / 2, this.height - 14, 0xFFFFFF);
        }
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
