package com.minemenu.compat;

import java.util.HashMap;
import java.util.Map;

/**
 * Saved hack and macro keys are raw key codes. Minecraft 1.21 uses GLFW key codes; Minecraft 26.x moved to SDL and
 * uses SDL scancodes. A config saved on one is converted the first time the other loads it, so the keys stay put.
 */
public final class KeyCodes {
    /** The key codes this Minecraft version uses ("glfw" here; the 26.x build says "sdl"). */
    public static final String FORMAT = "glfw";
    private static final Map<Integer, Integer> GLFW_TO_SDL = new HashMap<>();
    private static final Map<Integer, Integer> SDL_TO_GLFW = new HashMap<>();

    static {
        for (int i = 0; i < 26; i++) pair(65 + i, 4 + i); // A-Z
        for (int i = 1; i <= 9; i++) pair(48 + i, 29 + i); // 1-9
        pair(48, 39); // 0
        int[][] pairs = {
                {257, 40}, {256, 41}, {259, 42}, {258, 43}, {32, 44}, {45, 45}, {61, 46}, {91, 47}, {93, 48}, {92, 49},
                {59, 51}, {39, 52}, {96, 53}, {44, 54}, {46, 55}, {47, 56}, {280, 57},
                {283, 70}, {281, 71}, {284, 72}, {260, 73}, {268, 74}, {266, 75}, {261, 76}, {269, 77}, {267, 78},
                {262, 79}, {263, 80}, {264, 81}, {265, 82}, {282, 83}, {331, 84}, {332, 85}, {333, 86}, {334, 87},
                {335, 88}, {320, 98}, {330, 99}, {162, 100}, {348, 101}, {336, 103},
                {341, 224}, {340, 225}, {342, 226}, {343, 227}, {345, 228}, {344, 229}, {346, 230}, {347, 231}};
        for (int[] p : pairs) pair(p[0], p[1]);
        for (int i = 0; i < 12; i++) pair(290 + i, 58 + i); // F1-F12
        for (int i = 0; i < 12; i++) pair(302 + i, 104 + i); // F13-F24
        for (int i = 1; i <= 9; i++) pair(320 + i, 88 + i); // keypad 1-9
    }

    private KeyCodes() {
    }

    private static void pair(int glfw, int sdl) {
        GLFW_TO_SDL.put(glfw, sdl);
        SDL_TO_GLFW.put(sdl, glfw);
    }

    /** {@code saved} was written as {@code from} ("glfw" when it's missing): the code this version uses for that key. */
    public static int convert(int saved, String from) {
        String source = from == null ? "glfw" : from;
        if (saved <= 0 || source.equals(FORMAT)) {
            return saved; // unbound, or a scancode-only key (kept as it is)
        }
        Map<Integer, Integer> table = FORMAT.equals("sdl") ? GLFW_TO_SDL : SDL_TO_GLFW;
        return table.getOrDefault(saved, -1);
    }
}
