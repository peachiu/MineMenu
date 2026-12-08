package com.minemeboost;

import com.mineboost.BoostConfig;
import com.mineboost.BoostScreen;
import com.mineboost.MineBoostClient;
import com.minemenu.CheatState;
import com.minemenu.MineMenuClient;
import com.minemenu.MineMenuScreen;
import net.fabricmc.api.ClientModInitializer;

/** Starts both mods and MineXray, then joins their menus with the MineMenu / MineBoost / MineXray tabs. */
public class MineMeBoostClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        new MineMenuClient().onInitializeClient();
        new MineBoostClient().onInitializeClient();

        MineMenuClient.openMenuOverride = Hub::openLastTab;
        MineMenuScreen.tabs = screen -> Hub.tabButtons(Hub.Tab.MINEMENU);
        BoostScreen.tabs = screen -> Hub.tabButtons(Hub.Tab.MINEBOOST);

        // Only one FPS counter at a time: whichever is on greys out the other.
        MineMenuScreen.otherFpsCounterOn = () -> BoostConfig.get().fpsOverlay;
        MineMenuScreen.otherFpsCounterReason = "minemeboost.fps_lock.minemenu";
        BoostScreen.otherFpsCounterOn = CheatState::fpsVisible;
        BoostScreen.otherFpsCounterReason = "minemeboost.fps_lock.mineboost";

        // 3.4: the Command Palette and macros can also apply FPS presets and open MineBoost's tools.
        com.minemenu.ui.MenuEntries.extra = MineMeBoostClient::boostEntries;
        // Menu animations switch themselves off on the slowest presets.
        com.minemenu.ui.Theme.lowEndPreset = () -> com.mineboost.Preset.TOASTER.isActive(net.minecraft.client.MinecraftClient.getInstance())
                || com.mineboost.Preset.POTATO.isActive(net.minecraft.client.MinecraftClient.getInstance());
        // "Reset everything" in MineMenu's settings resets MineBoost's settings too (after the backup).
        com.minemenu.ui.MenuSettingsScreen.resetBoost = () -> com.mineboost.BoostConfig.replaceKeepingHistory(new com.mineboost.BoostConfig());
        // 3.6: MineXray (X-ray and ESP), after the Command Palette entries above so it adds its own to them.
        XrayBridge.install();
        com.minexray.MineXrayClient.init();
        XrayBridge.connect();
        // 8.0: "Tune mine-shader for this PC" in MineBoost > Tools and the Command Palette.
        com.mineboost.tools.BoostToolsScreen.extraLabel = net.minecraft.text.Text.translatable("minemeboost.shader_tune.button").formatted(net.minecraft.util.Formatting.LIGHT_PURPLE);
        com.mineboost.tools.BoostToolsScreen.extraTooltip = net.minecraft.text.Text.translatable("minemeboost.shader_tune.start_tip");
        com.mineboost.tools.BoostToolsScreen.extraScreen = ShaderTuneScreen::new;
        ShaderTuner.init();
        com.minemenu.ui.WhatsNewScreen.VERSION = "8.0.0-beta.1736";
        com.minemenu.ui.WhatsNewScreen.LINES = java.util.List.of("minexray.whats_new.title", "", "minexray.whats_new.keys", "", "minexray.whats_new.tune", "", "minexray.whats_new.shader", "",
                "minexray.whats_new.modpack", "", "minexray.whats_new.admin");
    }

    private static java.util.List<com.minemenu.ui.MenuEntry> boostEntries() {
        java.util.List<com.minemenu.ui.MenuEntry> list = new java.util.ArrayList<>();
        for (com.mineboost.Preset preset : com.mineboost.Preset.values()) {
            list.add(new com.minemenu.ui.MenuEntry("preset:" + preset.name(), com.mineboost.Tr.get("minemeboost.entry.preset", "Preset:") + " " + preset.displayName(), preset.description(),
                    null, com.minemenu.ui.MenuEntry.Kind.PRESET, null, (client, parent) -> preset.apply(client), true));
        }
        list.add(new com.minemenu.ui.MenuEntry("boost:lag_doctor", com.mineboost.Tr.get("minemeboost.entry.lag_doctor", "Lag Doctor (30 s)"),
                com.mineboost.Tr.get("minemeboost.entry.lag_doctor.desc", "Find out what costs you FPS."), null,
                com.minemenu.ui.MenuEntry.Kind.SCREEN, null, (client, parent) -> {
                    client.setScreen(null);
                    com.mineboost.doctor.LagDoctor.start(30);
                }, true));
        list.add(new com.minemenu.ui.MenuEntry("boost:battery", com.mineboost.Tr.get("minemeboost.entry.battery", "Battery Saver (toggle)"),
                com.mineboost.Tr.get("minemeboost.entry.battery.desc", "30 FPS, lower Render Scale and fewer particles."), null,
                com.minemenu.ui.MenuEntry.Kind.ACTION, null, (client, parent) -> {
                    com.mineboost.BoostConfig.get().batterySaver = !com.mineboost.BoostConfig.get().batterySaver;
                    com.mineboost.BoostConfig.save();
                }, true));
        list.add(new com.minemenu.ui.MenuEntry("boost:shader_tune", com.mineboost.Tr.get("minemeboost.shader_tune.button", "Tune mine-shader for this PC"),
                com.mineboost.Tr.get("minemeboost.shader_tune.start_tip", "Tests every profile on your PC and saves the best settings."), null,
                com.minemenu.ui.MenuEntry.Kind.SCREEN, null, (client, parent) -> client.setScreen(new ShaderTuneScreen(parent)), true));
        list.add(new com.minemenu.ui.MenuEntry("boost:tools", com.mineboost.Tr.get("minemeboost.entry.tools", "MineBoost Tools..."),
                com.mineboost.Tr.get("minemeboost.entry.tools.desc", "Lag Doctor, A/B test, memory, context rules, FPS profiles."), null,
                com.minemenu.ui.MenuEntry.Kind.SCREEN, null, (client, parent) -> client.setScreen(new com.mineboost.tools.BoostToolsScreen(parent)), true));
        return list;
    }
}
