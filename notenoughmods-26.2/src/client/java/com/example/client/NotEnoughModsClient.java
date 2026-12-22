package com.example.client;

import com.example.client.modules.FastSwapModule;
import com.example.client.modules.LanternAnnounceModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class NotEnoughModsClient implements ClientModInitializer {
    public static final String MOD_ID = "notenoughmods";

    // The chat closes right after a command runs, so the menu is opened on the next tick
    private boolean openMenuNextTick = false;

    @Override
    public void onInitializeClient() {
        // Add new modules here, one line each
        ModuleManager.register(new FastSwapModule());
        ModuleManager.register(new LanternAnnounceModule());

        ModuleManager.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        ModuleManager.initAll(category);

        // /nem opens the menu
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("nem").executes(context -> {
                    openMenuNextTick = true;
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openMenuNextTick) {
                openMenuNextTick = false;
                client.gui.setScreen(new ConfigScreen());
            }
        });
    }
}