package com.minemenu.compat;

import net.minecraft.client.option.KeyBinding;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** 1.21.9+: key categories are objects; one per mod (MineMenu, MineBoost, MineXray), created once. Label key:
 *  key.category.NAME.keys (the build copies it from key.categories.NAME in the lang files). */
public final class KeyCategories {
    private static final Map<String, KeyBinding.Category> CATEGORIES = new HashMap<>();

    private KeyCategories() {
    }

    public static synchronized KeyBinding.Category of(String name) {
        return CATEGORIES.computeIfAbsent(name, n -> KeyBinding.Category.create(Identifier.of(n, "keys")));
    }
}
