package com.minemenu.core;

import com.minemenu.hud.Macros;
import com.minemenu.ui.CommandPalette;
import com.minemenu.ui.MenuEntries;
import com.minemenu.ui.MenuEntry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * A key for any hack, action or macro (set by right-clicking its button, or with the key button in the Command
 * Palette), plus Ctrl+K for the Command Palette.
 *
 * <p>Since 8.0.0-beta.1735 keys come from the keyboard's own events (KeyboardMixin), only while no menu is open,
 * so no restart is needed. A key the game has no code for (e.g. the dead key ´ on Portuguese keyboards) is saved
 * by its scancode: stored as {@code -(1000 + scancode)}.
 */
public final class Keys {
    private static final int SCANCODE_BASE = 1000;
    private static final ConcurrentLinkedQueue<int[]> presses = new ConcurrentLinkedQueue<>();

    private Keys() {
    }

    /** The value to save for a key press: its key code, or its scancode when the game has no code for it. */
    public static int encode(int keyCode, int scanCode) {
        if (keyCode != GLFW.GLFW_KEY_UNKNOWN) return keyCode;
        return scanCode > 0 ? -(SCANCODE_BASE + scanCode) : -1;
    }

    /** Whether a saved key is this press. */
    public static boolean matches(int saved, int keyCode, int scanCode) {
        if (saved > 0) return saved == keyCode;
        if (saved <= -SCANCODE_BASE) return keyCode == GLFW.GLFW_KEY_UNKNOWN && scanCode == -saved - SCANCODE_BASE;
        return false;
    }

    /** From KeyboardMixin: every key that goes down while no menu is open. */
    public static void onKey(MinecraftClient client, int keyCode, int scanCode, int action, int modifiers) {
        if (action == GLFW.GLFW_PRESS && client.currentScreen == null) {
            presses.add(new int[]{keyCode, scanCode, modifiers});
        }
    }

    public static void tick(MinecraftClient client) {
        Macros.tick(client);
        if (client.currentScreen != null || client.player == null) {
            presses.clear();
            return;
        }
        int[] press;
        while ((press = presses.poll()) != null) {
            int keyCode = press[0];
            int scanCode = press[1];
            boolean ctrl = (press[2] & GLFW.GLFW_MOD_CONTROL) != 0;
            if (ctrl && keyCode == GLFW.GLFW_KEY_K) {
                presses.clear();
                client.setScreen(new CommandPalette(null));
                return;
            }
            if (ctrl) {
                continue; // Ctrl+key combinations belong to other things
            }
            for (Map.Entry<String, Integer> binding : new ArrayList<>(CheatConfig.get().keys.entrySet())) {
                if (matches(binding.getValue(), keyCode, scanCode)) {
                    MenuEntry entry = MenuEntries.byId(binding.getKey());
                    if (entry != null) {
                        MenuEntries.run(client, null, entry);
                    }
                }
            }
            for (CheatConfig.Macro macro : CheatConfig.get().macros) {
                if (matches(macro.key, keyCode, scanCode)) {
                    Macros.run(macro);
                }
            }
        }
    }

    /** Everything else already on {@code key}: Minecraft's own keys, other hacks and macros. */
    public static List<String> conflicts(MinecraftClient client, int key, String exceptId) {
        List<String> list = new ArrayList<>();
        if (key == -1 || key == 0) {
            return list;
        }
        for (KeyBinding binding : client.options.allKeys) {
            if (binding.isUnbound()) continue;
            InputUtil.Key bound = InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey());
            boolean same = key > 0 ? bound.getCategory() == InputUtil.Type.KEYSYM && bound.getCode() == key
                    : bound.getCategory() == InputUtil.Type.SCANCODE && bound.getCode() == -key - SCANCODE_BASE;
            if (same) {
                list.add(net.minecraft.text.Text.translatable(binding.getTranslationKey()).getString());
            }
        }
        for (Map.Entry<String, Integer> binding : CheatConfig.get().keys.entrySet()) {
            if (binding.getValue() == key && !binding.getKey().equals(exceptId)) {
                MenuEntry entry = MenuEntries.byId(binding.getKey());
                list.add(entry != null ? entry.name() : binding.getKey());
            }
        }
        for (CheatConfig.Macro macro : CheatConfig.get().macros) {
            if (macro.key == key && !("macro:" + macro.name).equals(exceptId)) {
                list.add(Tr.format("minemenu.entry.macro", "Macro: %s", macro.name));
            }
        }
        return list;
    }

    public static String name(int key) {
        if (key <= -SCANCODE_BASE) {
            return InputUtil.Type.SCANCODE.createFromCode(-key - SCANCODE_BASE).getLocalizedText().getString();
        }
        return key <= 0 ? Tr.get("minemenu.key.none", "None") : InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
    }
}
