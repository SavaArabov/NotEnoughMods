package com.example.client.modules;

import com.example.client.Module;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public class LanternAnnounceModule extends Module {
    private static final String TEXT = "LANTERN";
    private static final float SCALE = 8.0f;
    private static final long SHOW_MS = 3000;

    private boolean inTunnels = false;
    private boolean startedPrinted = false;
    private long showUntil = 0;
    private int tickCounter = 0;
    private String lastSidebar = null;

    public LanternAnnounceModule() {
        super("lantern_announce", "Lantern Announce",
                "Shows a huge \"LANTERN\" on screen when you enter the Glacite Tunnels.", "Mining");
    }

    @Override
    public void init(KeyMapping.Category category) {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) {
                inTunnels = false;
                return;
            }

            if (!startedPrinted) {
                startedPrinted = true;
                client.player.sendSystemMessage(Component.literal("Lantern debug: module running"));
            }

            if (++tickCounter < 10) {
                return;
            }
            tickCounter = 0;

            String sidebar = readSidebar(client);

            // Debug: prints all sidebar lines whenever they change
            if (!sidebar.equals(lastSidebar)) {
                lastSidebar = sidebar;
                client.player.sendSystemMessage(Component.literal("Lantern debug: sidebar [" + sidebar + "]"));
            }

            boolean now = sidebar.toLowerCase().contains("glacite tunnels");
            if (now && !inTunnels && isEnabled()) {
                showUntil = System.currentTimeMillis() + SHOW_MS;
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

    /** Returns all sidebar lines joined with " | ". */
    private String readSidebar(Minecraft client) {
        Scoreboard board = client.level.getScoreboard();
        Objective sidebar = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (sidebar == null) {
            return "no sidebar";
        }
        StringBuilder sb = new StringBuilder();
        for (PlayerScoreEntry entry : board.listPlayerScores(sidebar)) {
            String owner = entry.owner();
            PlayerTeam team = board.getPlayersTeam(owner);
            String line = team != null
                    ? PlayerTeam.formatNameForTeam(team, Component.literal(owner)).getString()
                    : owner;
            line = line.trim();
            if (!line.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(" | ");
                }
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
