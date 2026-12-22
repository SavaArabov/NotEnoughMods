package com.example.client;

import net.minecraft.client.KeyMapping;

public abstract class Module {
    private final String id;
    private final String name;
    private final String description;
    private final String category;
    private boolean enabled = true;

    protected Module(String id, String name, String description, String category) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public void toggle() {
        enabled = !enabled;
        ModuleManager.save();
    }

    /** Called once at startup. Register keybinds and events here. */
    public void init(KeyMapping.Category keyCategory) {
    }
}
