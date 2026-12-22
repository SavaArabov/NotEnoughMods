package com.example.client.modules;

import com.example.client.Module;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class LanternAnnounceModule extends Module {
    private static final String TEXT = "LANTERN";
    private static final float SCALE = 8.0f;
    private static final long SHOW_MS = 3000;

    private boolean inTunnels = false;
    private long showUntil = 0;
    private int tickCounter = 0;
    private String lastDebug = "";

    public LanternAnnounceModule() {
        super("lantern_announce", "Lantern Announce",
                "Shows a huge \"LANTERN\" on screen when you enter the Glacite Tunnels.", "Mining");
    }

    @Override
    public void init(KeyMapping.Category category) {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.getConnection() == null) {
                inTunnels = false;
                return;
            }
            if (++tickCounter < 20) {
                return;
            }
            tickCounter = 0;

            boolean now = isInGlaciteTunnels(client);
            if (now && !inTunnels && isEnabled()) {
                showUntil = System.currentTimeMillis() + SHOW_MS;
                client.player.sendSystemMessage(Component.literal("Lantern Announce: entered Glacite Tunnels"));
            }
            inTunnels = now;
        });

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.SUBTITLES,
                Identifier.fromNamespaceAndPath("notenoughmods", "lantern_announce"),
                (graphics, delta) -> {
                    if (!isEnabled() || System.currentTimeMillis() > showUntil) {
                        return;
                    }
                    Minecraft client = Minecraft.getInstance();
                    int sw = client.getWindow().getGuiScaledWidth();
                    int sh = client.getWindow().getGuiScaledHeight();
                    int textWidth = client.font.width(TEXT);

                    graphics.pose().pushMatrix();
                    graphics.pose().translate(sw / 2.0f, sh / 3.0f);
                    graphics.pose().scale(SCALE, SCALE);
                    graphics.text(client.font, Component.literal(TEXT), -textWidth / 2, -4, 0xFFFFFF55);
                    graphics.pose().popMatrix();
                });
    }

    private boolean isInGlaciteTunnels(Minecraft client) {
        boolean found = false;
        for (PlayerInfo info : client.getConnection().getOnlinePlayers()) {
            Component name = info.getTabListDisplayName();
            if (name == null) {
                continue;
            }
            String text = name.getString();
            String lower = text.toLowerCase();
            if (lower.contains("area") || lower.contains("glacite")) {
                if (!text.equals(lastDebug)) {
                    lastDebug = text;
                    client.player.sendSystemMessage(Component.literal("Lantern debug: [" + text + "]"));
                }
                if (lower.contains("glacite tunnels")) {
                    found = true;
                }
            }
        }
        return found;
    }
}
