package com.example.client.modules;

import com.example.client.Module;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class FastSwapModule extends Module {
    private static final int MAX_PAIRS = 12;

    private static final int[] COLORS = {
            0x8800FF00, 0x88FF8800, 0x8800AAFF, 0x88FF00FF, 0x88FFFF00, 0x88FF4444
    };

    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("fastswap.properties");

    private final List<int[]> pairs = new ArrayList<>();
    private int pending = -1;
    private int lastMouseX = 0;
    private int lastMouseY = 0;

    private KeyMapping markKey;
    private KeyMapping resetKey;

    public FastSwapModule() {
        super("fastswap", "FastSwap",
                "Z marks slot pairs in your inventory, Shift + Left Click swaps them.", "Inventory");
    }

    @Override
    public void init(KeyMapping.Category category) {
        loadConfig();

        markKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.notenoughmods.fastswap_mark", InputConstants.Type.KEYSYM, InputConstants.KEY_Z, category));
        resetKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.notenoughmods.fastswap_reset", InputConstants.Type.KEYSYM, -1, category));

        ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof InventoryScreen inv)) {
                return;
            }

            ScreenKeyboardEvents.beforeKeyPress(screen).register((s, keyEvent) -> {
                if (isEnabled() && markKey.matches(keyEvent)) {
                    handleMark(client, inv);
                }
            });

            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                if (!isEnabled() || click.button() != 0 || !client.hasShiftDown()) {
                    return true;
                }
                if (pairs.isEmpty()) {
                    return true;
                }
                Slot hovered = slotAt(inv);
                if (hovered == null || !(hovered.container instanceof Inventory)) {
                    return true;
                }
                int clicked = hovered.getContainerSlot();
                int partner = findPartner(clicked);
                if (partner < 0) {
                    return true;
                }
                doSwap(client, inv, clicked, partner);
                return false;
            });

            ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, tickDelta) -> {
                lastMouseX = mouseX;
                lastMouseY = mouseY;
                if (isEnabled()) {
                    drawMarkers(client, inv, graphics);
                }
            });
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private Slot slotAt(InventoryScreen screen) {
        int left = (screen.width - 176) / 2;
        int top = (screen.height - 166) / 2;

        for (Slot slot : screen.getMenu().slots) {
            int x = left + slot.x;
            int y = top + slot.y;
            if (lastMouseX >= x && lastMouseX < x + 16 && lastMouseY >= y && lastMouseY < y + 16) {
                return slot;
            }
        }
        return null;
    }

    private int findPartner(int clicked) {
        for (int[] p : pairs) {
            if (p[1] == clicked) {
                return p[0];
            }
        }
        int partner = -1;
        int count = 0;
        for (int[] p : pairs) {
            if (p[0] == clicked) {
                partner = p[1];
                count++;
            }
        }
        return count == 1 ? partner : -1;
    }

    private void doSwap(Minecraft client, InventoryScreen screen, int clicked, int partner) {
        if (client.player == null || client.gameMode == null) {
            return;
        }

        int hotbarIndex;
        int targetIndex;
        if (partner <= 8) {
            hotbarIndex = partner;
            targetIndex = clicked;
        } else {
            hotbarIndex = clicked;
            targetIndex = partner;
        }

        AbstractContainerMenu menu = screen.getMenu();
        Slot target = null;
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory && slot.getContainerSlot() == targetIndex) {
                target = slot;
                break;
            }
        }
        if (target == null) {
            return;
        }

        int menuIndex = menu.slots.indexOf(target);
        client.gameMode.handleContainerInput(menu.containerId, menuIndex, hotbarIndex, ContainerInput.SWAP, client.player);
    }

    private boolean isMarked(int slot) {
        for (int[] p : pairs) {
            if (p[0] == slot || p[1] == slot) {
                return true;
            }
        }
        return false;
    }

    private void handleMark(Minecraft client, InventoryScreen screen) {
        if (client.player == null) {
            return;
        }

        Slot hovered = slotAt(screen);
        if (hovered == null || !(hovered.container instanceof Inventory)
                || hovered.getContainerSlot() < 0 || hovered.getContainerSlot() > 35) {
            say(client, "hover an item in your inventory or hotbar and press Z.");
            return;
        }

        int s = hovered.getContainerSlot();

        if (s == pending) {
            pending = -1;
            say(client, "cancelled.");
            return;
        }

        if (pending < 0) {
            if (isMarked(s)) {
                pairs.removeIf(p -> p[0] == s || p[1] == s);
                saveConfig();
                say(client, "slot unmarked.");
            } else {
                if (pairs.size() >= MAX_PAIRS) {
                    say(client, "maximum of " + MAX_PAIRS + " pairs reached.");
                    return;
                }
                pending = s;
                say(client, "first item marked. Now press Z on its partner (one of the two must be in the hotbar).");
            }
            return;
        }

        int hotbarSlot;
        int otherSlot;
        if (pending <= 8 && s > 8) {
            hotbarSlot = pending;
            otherSlot = s;
        } else if (s <= 8 && pending > 8) {
            hotbarSlot = s;
            otherSlot = pending;
        } else if (pending <= 8 && s <= 8) {
            hotbarSlot = pending;
            otherSlot = s;
        } else {
            say(client, "one of the two items must be in your hotbar.");
            return;
        }

        for (int[] p : pairs) {
            if (p[1] == otherSlot) {
                say(client, "that slot is already paired. Press Z on it with nothing pending to unmark it.");
                return;
            }
        }

        pairs.add(new int[]{hotbarSlot, otherSlot});
        pending = -1;
        saveConfig();
        say(client, "pair " + pairs.size() + " created. Shift + Left Click either slot to swap.");
    }

    private void say(Minecraft client, String message) {
        if (client.player != null) {
            client.player.sendSystemMessage(Component.literal("FastSwap: " + message));
        }
    }

    private void drawMarkers(Minecraft client, InventoryScreen screen, GuiGraphicsExtractor graphics) {
        graphics.nextStratum();

        int left = (screen.width - 176) / 2;
        int top = (screen.height - 166) / 2;
        int[] lines = new int[36];

        for (int i = 0; i < pairs.size(); i++) {
            int[] p = pairs.get(i);
            int color = COLORS[i % COLORS.length];
            String label = Integer.toString(i + 1);

            for (Slot slot : screen.getMenu().slots) {
                if (!(slot.container instanceof Inventory)) {
                    continue;
                }
                int index = slot.getContainerSlot();
                if (index < 0 || index > 35 || (index != p[0] && index != p[1])) {
                    continue;
                }
                int x = left + slot.x;
                int y = top + slot.y;

                graphics.fill(x, y, x + 16, y + 16, color);
                graphics.text(client.font, Component.literal(label), x + 1, y + 1 + lines[index] * 8, 0xFFFFFFFF);
                lines[index]++;
            }
        }

        if (pending >= 0) {
            for (Slot slot : screen.getMenu().slots) {
                if (slot.container instanceof Inventory && slot.getContainerSlot() == pending) {
                    int x = left + slot.x;
                    int y = top + slot.y;
                    graphics.fill(x, y, x + 16, y + 16, 0x88FFFFFF);
                    graphics.text(client.font, Component.literal("?"), x + 1, y + 1, 0xFFFFFFFF);
                }
            }
        }
    }

    private void onTick(Minecraft client) {
        if (client.player == null) {
            return;
        }
        while (resetKey.consumeClick()) {
            pairs.clear();
            pending = -1;
            saveConfig();
            say(client, "all pairs reset.");
        }
    }

    private void loadConfig() {
        if (!Files.exists(CONFIG)) {
            return;
        }
        try (InputStream in = Files.newInputStream(CONFIG)) {
            Properties props = new Properties();
            props.load(in);
            String data = props.getProperty("pairs", "").trim();
            if (data.isEmpty()) {
                return;
            }
            for (String entry : data.split(",")) {
                String[] parts = entry.trim().split(":");
                if (parts.length != 2) {
                    continue;
                }
                int h = Integer.parseInt(parts[0].trim());
                int o = Integer.parseInt(parts[1].trim());
                if (h >= 0 && h <= 8 && o >= 0 && o <= 35 && h != o && pairs.size() < MAX_PAIRS) {
                    pairs.add(new int[]{h, o});
                }
            }
        } catch (IOException | NumberFormatException ignored) {
        }
    }

    private void saveConfig() {
        StringBuilder sb = new StringBuilder();
        for (int[] p : pairs) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(p[0]).append(':').append(p[1]);
        }
        Properties props = new Properties();
        props.setProperty("pairs", sb.toString());
        try (OutputStream out = Files.newOutputStream(CONFIG)) {
            props.store(out, "FastSwap pairs (hotbarSlot:otherSlot)");
        } catch (IOException ignored) {
        }
    }
}