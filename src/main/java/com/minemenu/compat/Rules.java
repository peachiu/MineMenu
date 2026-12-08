package com.minemenu.compat;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.GameRules;

/**
 * The game rules MineMenu reads and changes, for this Minecraft version (1.21-1.21.1). Game rules were rewritten in
 * 1.21.11 (new class, new names, new command ids): each Minecraft version has its own copy of this file.
 */
public final class Rules {
    public enum Rule {
        KEEP_INVENTORY(GameRules.KEEP_INVENTORY), DAYLIGHT_CYCLE(GameRules.DO_DAYLIGHT_CYCLE), WEATHER_CYCLE(GameRules.DO_WEATHER_CYCLE),
        MOB_SPAWNING(GameRules.DO_MOB_SPAWNING), MOB_GRIEFING(GameRules.DO_MOB_GRIEFING), FIRE_TICK(GameRules.DO_FIRE_TICK),
        INSOMNIA(GameRules.DO_INSOMNIA), NATURAL_REGENERATION(GameRules.NATURAL_REGENERATION), IMMEDIATE_RESPAWN(GameRules.DO_IMMEDIATE_RESPAWN),
        ANNOUNCE_ADVANCEMENTS(GameRules.ANNOUNCE_ADVANCEMENTS), SHOW_DEATH_MESSAGES(GameRules.SHOW_DEATH_MESSAGES), MOB_LOOT(GameRules.DO_MOB_LOOT),
        TILE_DROPS(GameRules.DO_TILE_DROPS), PATROL_SPAWNING(GameRules.DO_PATROL_SPAWNING), TRADER_SPAWNING(GameRules.DO_TRADER_SPAWNING),
        DISABLE_RAIDS(GameRules.DISABLE_RAIDS), ENTITY_DROPS(GameRules.DO_ENTITY_DROPS);

        private final GameRules.Key<GameRules.BooleanRule> key;

        Rule(GameRules.Key<GameRules.BooleanRule> key) {
            this.key = key;
        }

        /** The name for /gamerule. */
        public String command() {
            return key.getName();
        }

        /** The value for /gamerule to switch it on or off. */
        public String commandValue(boolean on) {
            return on ? "true" : "false";
        }
    }

    private Rules() {
    }

    /** The /gamerule name of "percentage of players that must sleep". */
    public static String sleepPercentageCommand() {
        return "playersSleepingPercentage";
    }

    public static boolean get(MinecraftServer server, Rule rule) {
        return server.getGameRules().getBoolean(rule.key);
    }

    public static boolean get(ServerWorld world, Rule rule) {
        return world.getGameRules().getBoolean(rule.key);
    }

    public static void set(MinecraftServer server, Rule rule, boolean value) {
        server.getGameRules().get(rule.key).set(value, server);
    }
}
