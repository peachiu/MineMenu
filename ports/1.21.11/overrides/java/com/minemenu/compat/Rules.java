package com.minemenu.compat;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.rule.GameRule;
import net.minecraft.world.rule.GameRules;

/**
 * The game rules MineMenu reads and changes, for Minecraft 1.21.11: the rewritten game rules (net.minecraft.world.rule),
 * with new names and ids. doFireTick became a number (fire spread radius around players, 0 = off).
 */
public final class Rules {
    public enum Rule {
        KEEP_INVENTORY(GameRules.KEEP_INVENTORY), DAYLIGHT_CYCLE(GameRules.ADVANCE_TIME), WEATHER_CYCLE(GameRules.ADVANCE_WEATHER),
        MOB_SPAWNING(GameRules.DO_MOB_SPAWNING), MOB_GRIEFING(GameRules.DO_MOB_GRIEFING), FIRE_TICK(null),
        INSOMNIA(GameRules.SPAWN_PHANTOMS), NATURAL_REGENERATION(GameRules.NATURAL_HEALTH_REGENERATION), IMMEDIATE_RESPAWN(GameRules.DO_IMMEDIATE_RESPAWN),
        ANNOUNCE_ADVANCEMENTS(GameRules.ANNOUNCE_ADVANCEMENTS), SHOW_DEATH_MESSAGES(GameRules.SHOW_DEATH_MESSAGES), MOB_LOOT(GameRules.DO_MOB_LOOT),
        TILE_DROPS(GameRules.DO_TILE_DROPS), PATROL_SPAWNING(GameRules.SPAWN_PATROLS), TRADER_SPAWNING(GameRules.SPAWN_WANDERING_TRADERS),
        DISABLE_RAIDS(GameRules.DISABLE_RAIDS), ENTITY_DROPS(GameRules.ENTITY_DROPS);

        private final GameRule<Boolean> rule; // null: FIRE_TICK, a number rule

        Rule(GameRule<Boolean> rule) {
            this.rule = rule;
        }

        /** The name for /gamerule. */
        public String command() {
            return (rule != null ? rule : GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER).toShortString();
        }

        /** The value for /gamerule to switch it on or off. */
        public String commandValue(boolean on) {
            if (rule == null) return on ? String.valueOf(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER.getDefaultValue()) : "0";
            return on ? "true" : "false";
        }
    }

    private Rules() {
    }

    /** The /gamerule name of "percentage of players that must sleep". */
    public static String sleepPercentageCommand() {
        return GameRules.PLAYERS_SLEEPING_PERCENTAGE.toShortString();
    }

    private static GameRules rules(MinecraftServer server) {
        return server.getOverworld().getGameRules();
    }

    public static boolean get(MinecraftServer server, Rule rule) {
        return get(server.getOverworld(), rule);
    }

    public static boolean get(ServerWorld world, Rule rule) {
        if (rule.rule == null) return world.getGameRules().getValue(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER) != 0;
        return world.getGameRules().getValue(rule.rule);
    }

    public static void set(MinecraftServer server, Rule rule, boolean value) {
        if (rule.rule == null) {
            rules(server).setValue(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, value ? GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER.getDefaultValue() : 0, server);
            return;
        }
        rules(server).setValue(rule.rule, value, server);
    }
}
