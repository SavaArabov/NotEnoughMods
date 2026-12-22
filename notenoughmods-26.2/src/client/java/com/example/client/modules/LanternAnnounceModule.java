package com.example.client.modules;

import com.example.client.Module;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public class LanternAnnounceModule extends Module {
    private static final String TEXT = "\u00A7e\u00A7lLANTERN";

    private boolean inTunnels = false;
    private int tickCounter = 0;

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

            // Check the scoreboard twice per second
            if (++tickCounter < 10) {
                return;
            }
            tickCounter = 0;

            boolean now = readSidebar(client).toLowerCase().contains("glacite tunnels");
            if (now && !inTunnels && isEnabled()) {
                // fade in 0 ticks, stay 40 ticks (2 seconds), fade out 10 ticks
                client.gui.hud.setTimes(0, 40, 10);
                client.gui.hud.setTitle(Component.literal(TEXT));
            }
            inTunnels = now;
        });
    }

    /** Returns all sidebar lines joined with " | ". */
    private String readSidebar(Minecraft client) {
        Scoreboard board = client.level.getScoreboard();
        Objective sidebar = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (sidebar == null) {
            return "";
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
