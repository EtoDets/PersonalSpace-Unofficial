package me.eigenraven.personalspace.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class PersonalSpaceLayersScreen extends Screen {
    private static final int PANEL_WIDTH = 460;
    private static final int PANEL_HEIGHT = 330;
    private static final int MAX_LAYERS = 8;
    private static final int MAX_LAYER_BLOCKS = 256;

    private final Screen parent;
    private final Consumer<String> onSaved;
    private final List<LayerEntry> layers = new ArrayList<>();

    public PersonalSpaceLayersScreen(Screen parent, String preset, Consumer<String> onSaved) {
        super(text("layers_editor.title"));
        this.parent = parent;
        this.onSaved = onSaved;
        readPreset(preset);
    }

    private static Component text(String key) {
        return Component.translatable("gui.personalspace." + key);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.personalspace." + key, args);
    }

    private void readPreset(String preset) {
        if (preset != null) {
            for (String raw : preset.split(";")) {
                String[] parts = raw.trim().split(",");
                if (parts.length != 2 || parts[0].isBlank()) {
                    continue;
                }
                try {
                    int count = Integer.parseInt(parts[1].trim());
                    if (count > 0) {
                        layers.add(new LayerEntry(parts[0].trim(), Mth.clamp(count, 1, MAX_LAYER_BLOCKS)));
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        if (layers.isEmpty()) {
            layers.add(new LayerEntry("minecraft:stone", 1));
        }

    }

    @Override
    protected void init() {
        super.init();

        int panelX = (width - PANEL_WIDTH) / 2;
        int panelY = (height - PANEL_HEIGHT) / 2;
        int left = panelX + 16;
        int top = panelY + 42;

        for (int i = 0; i < layers.size(); i++) {
            int row = layers.size() - 1 - i;
            LayerEntry layer = layers.get(row);
            int y = top + i * 28;

            addRenderableWidget(Button.builder(
                    Component.literal("   ").append(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(layer.blockId)).getName()),
                    button -> Minecraft.getInstance().setScreen(new PersonalSpaceBlockPickerScreen(
                            this,
                            text("layers_editor.block", row + 1),
                            layer.blockId,
                            value -> {
                                layer.blockId = value;
                                rebuild();
                            }
                    ))
            ).bounds(left, y, 260, 20).build());

            EditBox count = new EditBox(font, left + 266, y, 48, 20, text("layers_editor.count"));
            count.setValue(Integer.toString(layer.count));
            count.setMaxLength(3);
            count.setFilter(value -> value.isEmpty() || value.matches("\\d{1,3}"));
            count.setResponder(value -> {
                try {
                    layer.count = Mth.clamp(Integer.parseInt(value), 1, MAX_LAYER_BLOCKS);
                } catch (NumberFormatException ignored) {
                }
            });
            count.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                    text("layers_editor.count.tooltip", 1, MAX_LAYER_BLOCKS)));
            addRenderableWidget(count);

            addRenderableWidget(Button.builder(Component.literal("↑"), button -> moveLayer(row, 1))
                    .bounds(left + 320, y, 20, 20).build());
            addRenderableWidget(Button.builder(Component.literal("↓"), button -> moveLayer(row, -1))
                    .bounds(left + 346, y, 20, 20).build());
            addRenderableWidget(Button.builder(Component.literal("×"), button -> removeLayer(row))
                    .bounds(left + 372, y, 20, 20).build());
        }

        int buttonY = panelY + PANEL_HEIGHT - 30;
        addRenderableWidget(Button.builder(text("layers_editor.add"), button -> addLayer())
                .bounds(left, buttonY, 120, 20).build());
        addRenderableWidget(Button.builder(text("layers_editor.cancel"), button -> Minecraft.getInstance().setScreen(parent))
                .bounds(panelX + PANEL_WIDTH - 220, buttonY, 95, 20).build());
        addRenderableWidget(Button.builder(text("layers_editor.save"), button -> save())
                .bounds(panelX + PANEL_WIDTH - 115, buttonY, 99, 20).build());
    }

    private void addLayer() {
        if (layers.size() < MAX_LAYERS) {
            layers.add(new LayerEntry("minecraft:stone", 1));
            rebuild();
        }
    }

    private void removeLayer(int index) {
        if (layers.size() > 1) {
            layers.remove(index);
            rebuild();
        }
    }

    private void moveLayer(int index, int delta) {
        int target = index + delta;
        if (target >= 0 && target < layers.size()) {
            LayerEntry entry = layers.remove(index);
            layers.add(target, entry);
            rebuild();
        }
    }

    private void rebuild() {
        clearWidgets();
        init();
    }

    private void save() {
        StringBuilder preset = new StringBuilder();
        for (LayerEntry layer : layers) {
            if (preset.length() > 0) {
                preset.append(';');
            }
            preset.append(layer.blockId).append(',').append(Mth.clamp(layer.count, 1, MAX_LAYER_BLOCKS));
        }
        onSaved.accept(preset.toString());
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x66000000);
        int panelX = (width - PANEL_WIDTH) / 2;
        int panelY = (height - PANEL_HEIGHT) / 2;
        graphics.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xCC101010);
        graphics.drawCenteredString(font, text("layers_editor.title"), width / 2, panelY + 10, 0xFFFFFF);
        graphics.drawCenteredString(font, text("layers_editor.subtitle"), width / 2, panelY + 24, 0xA0A0A0);
        super.render(graphics, mouseX, mouseY, partialTick);

        int left = panelX + 16;
        int top = panelY + 42;
        for (int i = 0; i < layers.size(); i++) {
            LayerEntry layer = layers.get(layers.size() - 1 - i);
            var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(layer.blockId));
            if (block != null) {
                graphics.renderItem(new ItemStack(block), left + 3, top + i * 28 + 2);
            }
        }
    }

    @Override
    protected void renderBlurredBackground(float partialTick) {
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final class LayerEntry {
        private String blockId;
        private int count;

        private LayerEntry(String blockId, int count) {
            this.blockId = blockId;
            this.count = count;
        }
    }
}
