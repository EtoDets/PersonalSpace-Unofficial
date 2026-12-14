package me.eigenraven.personalspace.client.gui;

import me.eigenraven.personalspace.data.PersonalSpaceData;
import me.eigenraven.personalspace.network.CreateDimensionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;


public class PersonalSpaceScreen extends Screen {
    private static final int PANEL_WIDTH = 460;
    private static final int PANEL_HEIGHT = 300;
    private static final int PREVIEW_WIDTH = 190;
    private static final int PREVIEW_HEIGHT = 210;
    private static final int PREVIEW_GAP = 10;

    private static final int MIN_GROUND_LEVEL = 1;
    private static final int MAX_GROUND_LEVEL = 240;
    private static final int MIN_CHUNKS_VALUE = 0;
    private static final int MAX_CHUNKS_VALUE = 16;

    private PersonalSpaceData.WorldType selectedType = PersonalSpaceData.WorldType.VOID;
    private int selectedHeight = 64;

    private long timeOfDay = 6000L;

    private int skyRed = 80;
    private int skyGreen = 120;
    private int skyBlue = 255;

    private String biomeName = "minecraft:plains";

    private boolean treesEnabled = false;
    private boolean foliageEnabled = false;
    private boolean weatherEnabled = false;
    private boolean cloudsEnabled = true;

    private String layersPreset = "minecraft:obsidian,1";
    private String platformBlock = "minecraft:smooth_stone";

    private int boundaryChunksX = 0;
    private int boundaryChunksZ = 0;
    private int gapChunks = 0;

    private String boundaryBlock = "minecraft:barrier";
    private String roadBlock = "minecraft:air";
    private String roadEdgeBlock = "minecraft:air";
    private String roadCenterBlock = "minecraft:air";
    private PersonalSpaceData.RoadMode roadMode = PersonalSpaceData.RoadMode.SOLID;
    private String centerMarkerBlock = "minecraft:glowstone";

    private boolean centerMarkerEnabled = false;

    private WorldPreset selectedPreset = WorldPreset.VOID;
    private AdvancedPage advancedPage = AdvancedPage.WORLD;

    private final Level level;
    private final BlockPos portalPos;

    private EditBox heightField;
    private EditBox biomeField;
    private EditBox skyHexField;
    private String skyHexInput;
    private IntSliderButton skyRedSlider;
    private IntSliderButton skyGreenSlider;
    private IntSliderButton skyBlueSlider;
    private boolean syncingSkyColor;

    private EditBox layersPresetField;
    private EditBox boundaryBlockField;
    private EditBox roadBlockField;
    private EditBox centerMarkerBlockField;
    private EditBox boundaryChunksXField;
    private EditBox boundaryChunksZField;
    private EditBox gapChunksField;

    private Button createButton;

    public PersonalSpaceScreen(Level level, BlockPos portalPos) {
        super(text("create"));
        this.level = level;
        this.portalPos = portalPos;
    }

    private enum WorldPreset {
        VOID("preset.void"),
        FLAT("preset.flat"),
        NIGHT_VOID("preset.night_void"),
        ROAD_GRID("preset.road_grid");

        private final String translationKey;

        WorldPreset(String translationKey) {
            this.translationKey = translationKey;
        }
    }

    private enum AdvancedPage {
        WORLD,
        BLOCKS
    }

    private static Component text(String key) {
        return Component.translatable("gui.personalspace." + key);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.personalspace." + key, args);
    }

    @Override
    protected void init() {
        super.init();

        int panelHeight = getPanelHeight();
        int panelX = (width - getPanelWidth()) / 2;
        int panelY = (height - panelHeight) / 2;

        int panelLeft = panelX + 8;
        int top = panelY + 30;
        int widgetWidth = getPanelWidth() - 16;
        int columnWidth = (widgetWidth - 8) / 2;
        int left = panelLeft;

        if (advancedPage == AdvancedPage.WORLD) {

        CycleButton<PersonalSpaceData.WorldType> worldTypeButton =
                CycleButton.<PersonalSpaceData.WorldType>builder(this::worldTypeName)
                        .withValues(PersonalSpaceData.WorldType.VOID, PersonalSpaceData.WorldType.FLAT)
                        .withInitialValue(selectedType)
                        .create(
                                left,
                                top,
                                columnWidth,
                                20,
                                text("world_type"),
                                (button, value) -> selectedType = value
                        );

        worldTypeButton.setTooltip(Tooltip.create(text("world_type.tooltip")));
        addRenderableWidget(worldTypeButton);

        CycleButton<WorldPreset> presetButton =
                CycleButton.<WorldPreset>builder(preset -> text(preset.translationKey))
                        .withValues(
                                WorldPreset.VOID,
                                WorldPreset.FLAT,
                                WorldPreset.NIGHT_VOID,
                                WorldPreset.ROAD_GRID
                        )
                        .withInitialValue(selectedPreset)
                        .create(
                                left,
                                top + 28,
                                columnWidth,
                                20,
                                text("preset"),
                                (button, value) -> {
                                    selectedPreset = value;
                                    applyPreset(value);
                                    boundaryChunksXField = null;
                                    boundaryChunksZField = null;
                                    gapChunksField = null;
                                    skyHexInput = null;
                                    rebuildPersonalSpaceWidgets();
                                }
                        );

        presetButton.setTooltip(Tooltip.create(text(selectedPreset.translationKey + ".tooltip")));
        addRenderableWidget(presetButton);

        heightField = new EditBox(
                font,
                left,
                top + 68,
                columnWidth,
                20,
                text("ground_height")
        );
        heightField.setValue(Integer.toString(selectedHeight));
        heightField.setMaxLength(3);
        heightField.setFilter(value -> value.isEmpty() || value.matches("\\d{1,3}"));
        heightField.setResponder(value -> {
            if (hasValidHeight()) {
                selectedHeight = getClampedHeight();
            }

            updateCreateButtonState();
        });
        heightField.setTooltip(Tooltip.create(text(
                "height.tooltip",
                MIN_GROUND_LEVEL,
                MAX_GROUND_LEVEL
        )));
        addRenderableWidget(heightField);

        int smallButtonWidth = (columnWidth - 18) / 4;

        addRenderableWidget(Button.builder(
                Component.literal("-16"),
                button -> changeHeight(-16)
        ).bounds(left, top + 92, smallButtonWidth, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("-1"),
                button -> changeHeight(-1)
        ).bounds(left + smallButtonWidth + 6, top + 92, smallButtonWidth, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("+1"),
                button -> changeHeight(1)
        ).bounds(left + (smallButtonWidth + 6) * 2, top + 92, smallButtonWidth, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("+16"),
                button -> changeHeight(16)
        ).bounds(left + (smallButtonWidth + 6) * 3, top + 92, smallButtonWidth, 20).build());

        addRenderableWidget(Button.builder(text("layers"), button -> openLayersEditor())
                .bounds(left, top + 142, columnWidth, 20).build());
        addRenderableWidget(Button.builder(text("structure_settings"), button -> {
            advancedPage = AdvancedPage.BLOCKS;
            rebuildPersonalSpaceWidgets();
        }).bounds(left, top + 166, columnWidth, 20).build());
        addWorldAdvancedWidgets(panelLeft + columnWidth + 8, top, columnWidth);
        } else {
            addBlocksAdvancedWidgets(left, top, widgetWidth);
        }

        int createButtonY = panelY + panelHeight - 26;

        createButton = Button.builder(
                text("create_and_teleport"),
                button -> {
                    if (!hasValidHeight() || !hasValidChunkSettings() || !hasValidSkyHex()) {
                        updateCreateButtonState();
                        return;
                    }

                    selectedHeight = getClampedHeight();

                    PacketDistributor.sendToServer(new CreateDimensionPacket(
                            selectedType,
                            selectedHeight,
                            portalPos,
                            level.dimension().location(),

                            timeOfDay,
                            skyRed,
                            skyGreen,
                            skyBlue,

                            biomeName,

                            treesEnabled,
                            foliageEnabled,
                            weatherEnabled,
                            cloudsEnabled,

                            layersPreset,
                            boundaryChunksX,
                            boundaryChunksZ,
                            gapChunks,

                            boundaryBlock,
                            roadBlock,
                            roadEdgeBlock,
                            roadCenterBlock,
                            roadMode,
                            centerMarkerBlock,

                            centerMarkerEnabled,
                            selectedType == PersonalSpaceData.WorldType.FLAT
                                    || (selectedType == PersonalSpaceData.WorldType.VOID && selectedPreset == WorldPreset.ROAD_GRID),
                            platformBlock
                    ));

                    Minecraft.getInstance().setScreen(null);
                }
        ).bounds(panelLeft, createButtonY, widgetWidth, 20).build();

        addRenderableWidget(createButton);
        updateCreateButtonState();
    }

    private void applyPreset(WorldPreset preset) {
        switch (preset) {
            case VOID -> {
                selectedType = PersonalSpaceData.WorldType.VOID;
                selectedHeight = 64;

                timeOfDay = 6000L;

                skyRed = 80;
                skyGreen = 120;
                skyBlue = 255;

                biomeName = "minecraft:plains";

                treesEnabled = false;
                foliageEnabled = false;
                weatherEnabled = false;
                cloudsEnabled = true;

                layersPreset = "minecraft:obsidian,1";

                boundaryChunksX = 0;
                boundaryChunksZ = 0;
                gapChunks = 0;

                boundaryBlock = "minecraft:barrier";
                roadBlock = "minecraft:air";
                roadEdgeBlock = "minecraft:air";
                roadCenterBlock = "minecraft:air";
                roadMode = PersonalSpaceData.RoadMode.SOLID;
                centerMarkerBlock = "minecraft:glowstone";

                centerMarkerEnabled = false;
            }

            case FLAT -> {
                selectedType = PersonalSpaceData.WorldType.FLAT;
                selectedHeight = 64;

                timeOfDay = 6000L;

                skyRed = 100;
                skyGreen = 150;
                skyBlue = 255;

                biomeName = "minecraft:plains";

                treesEnabled = true;
                foliageEnabled = true;
                weatherEnabled = true;
                cloudsEnabled = true;

                layersPreset = "minecraft:bedrock,1;minecraft:dirt,127;minecraft:grass_block,1";

                boundaryChunksX = 0;
                boundaryChunksZ = 0;
                gapChunks = 0;

                boundaryBlock = "minecraft:barrier";
                roadBlock = "minecraft:air";
                roadEdgeBlock = "minecraft:air";
                roadCenterBlock = "minecraft:air";
                roadMode = PersonalSpaceData.RoadMode.SOLID;
                centerMarkerBlock = "minecraft:glowstone";

                centerMarkerEnabled = false;
            }

            case NIGHT_VOID -> {
                selectedType = PersonalSpaceData.WorldType.VOID;
                selectedHeight = 80;

                timeOfDay = 18000L;

                skyRed = 10;
                skyGreen = 15;
                skyBlue = 35;

                biomeName = "minecraft:the_void";

                treesEnabled = false;
                foliageEnabled = false;
                weatherEnabled = false;
                cloudsEnabled = false;

                layersPreset = "minecraft:obsidian,1";

                boundaryChunksX = 0;
                boundaryChunksZ = 0;
                gapChunks = 0;

                boundaryBlock = "minecraft:barrier";
                roadBlock = "minecraft:air";
                roadEdgeBlock = "minecraft:air";
                roadCenterBlock = "minecraft:air";
                roadMode = PersonalSpaceData.RoadMode.SOLID;
                centerMarkerBlock = "minecraft:end_rod";

                centerMarkerEnabled = false;
            }

            case ROAD_GRID -> {
                selectedType = PersonalSpaceData.WorldType.VOID;
                platformBlock = "minecraft:smooth_stone";
                selectedHeight = 64;

                timeOfDay = 6000L;

                skyRed = 120;
                skyGreen = 170;
                skyBlue = 255;

                biomeName = "minecraft:plains";

                treesEnabled = false;
                foliageEnabled = false;
                weatherEnabled = false;
                cloudsEnabled = true;

                layersPreset = "minecraft:bedrock,1;minecraft:dirt,127;minecraft:grass_block,1";

                boundaryChunksX = 2;
                boundaryChunksZ = 2;
                gapChunks = 1;

                boundaryBlock = "minecraft:white_concrete";
                roadBlock = "minecraft:air";
                roadEdgeBlock = "minecraft:air";
                roadCenterBlock = "minecraft:air";
                roadMode = PersonalSpaceData.RoadMode.SOLID;
                centerMarkerBlock = "minecraft:sea_lantern";

                centerMarkerEnabled = true;
            }

        }
    }

    private void openLayersEditor() {
        Minecraft.getInstance().setScreen(new PersonalSpaceLayersScreen(
                this,
                layersPreset,
                value -> {
                    layersPreset = value;
                    rebuildPersonalSpaceWidgets();
                }
        ));
    }

    private void addWorldAdvancedWidgets(int left, int top, int widgetWidth) {
        int halfWidth = (widgetWidth - 8) / 2;

        CycleButton<Long> timeButton = CycleButton.<Long>builder(value -> text(switch (value.intValue()) {
                    case 1000 -> "settings.time.morning";
                    case 12000 -> "settings.time.evening";
                    case 18000 -> "settings.time.night";
                    default -> "settings.time.day";
                }))
                .withValues(1000L, 6000L, 12000L, 18000L)
                .withInitialValue(timeOfDay)
                .create(left, top + 10, halfWidth, 20, text("time"),
                        (button, value) -> timeOfDay = value);
        timeButton.setTooltip(Tooltip.create(text("time.tooltip")));
        addRenderableWidget(timeButton);

        biomeField = new EditBox(
                font,
                left,
                top + 42,
                widgetWidth,
                20,
                text("biome")
        );
        biomeField.setValue(biomeName);
        biomeField.setMaxLength(80);
        biomeField.setFilter(value -> value.isEmpty() || value.matches("[a-z0-9_:.\\-/]+"));
        biomeField.setResponder(value -> {
            if (!value.isBlank()) {
                biomeName = value.trim();
            }
        });
        biomeField.setTooltip(Tooltip.create(text("biome.tooltip")));
        addRenderableWidget(biomeField);

        skyRedSlider = addRenderableWidget(createColorSlider(left, top + 74, widgetWidth, "settings.sky_r", skyRed, value -> skyRed = value));
        skyGreenSlider = addRenderableWidget(createColorSlider(left, top + 96, widgetWidth, "settings.sky_g", skyGreen, value -> skyGreen = value));
        skyBlueSlider = addRenderableWidget(createColorSlider(left, top + 118, widgetWidth, "settings.sky_b", skyBlue, value -> skyBlue = value));

        skyHexField = new EditBox(font, left, top + 142, widgetWidth - 30, 20, Component.literal("HEX"));
        skyHexField.setMaxLength(7);
        skyHexField.setFilter(value -> value.matches("#?[0-9a-fA-F]{0,6}"));
        skyHexField.setValue(skyHexInput == null ? skyHexValue() : skyHexInput);
        skyHexField.setResponder(value -> {
            if (syncingSkyColor) return;
            skyHexInput = value;
            if (value.matches("#[0-9a-fA-F]{6}")) {
                int color = Integer.parseInt(value.substring(1), 16);
                skyRed = color >> 16 & 255;
                skyGreen = color >> 8 & 255;
                skyBlue = color & 255;
                skyRedSlider.setIntValue(skyRed);
                skyGreenSlider.setIntValue(skyGreen);
                skyBlueSlider.setIntValue(skyBlue);
            }
            updateCreateButtonState();
        });
        addRenderableWidget(skyHexField);

        addRenderableWidget(CycleButton.onOffBuilder(treesEnabled)
                .create(
                        left,
                        top + 168,
                        halfWidth,
                        20,
                        text("trees"),
                        (button, value) -> treesEnabled = value
                ));

        addRenderableWidget(CycleButton.onOffBuilder(foliageEnabled)
                .create(
                        left + halfWidth + 8,
                        top + 168,
                        halfWidth,
                        20,
                        text("foliage"),
                        (button, value) -> foliageEnabled = value
                ));

        addRenderableWidget(CycleButton.onOffBuilder(weatherEnabled)
                .create(
                        left,
                        top + 192,
                        halfWidth,
                        20,
                        text("weather"),
                        (button, value) -> weatherEnabled = value
                ));

        addRenderableWidget(CycleButton.onOffBuilder(cloudsEnabled)
                .create(
                        left + halfWidth + 8,
                        top + 192,
                        halfWidth,
                        20,
                        text("clouds"),
                        (button, value) -> cloudsEnabled = value
                ));

        addRenderableWidget(CycleButton.onOffBuilder(centerMarkerEnabled)
                .create(
                        left,
                        top + 216,
                        halfWidth,
                        20,
                        text("center_marker"),
                        (button, value) -> centerMarkerEnabled = value
                ));

    }

    private void addBlocksAdvancedWidgets(int left, int top, int widgetWidth) {
        int columnWidth = (widgetWidth - 8) / 2;
        int fieldWidth = columnWidth - 48;

        boundaryChunksXField = createIntField(left + 24, top + 10, fieldWidth, "boundary_x", boundaryChunksX,
                MIN_CHUNKS_VALUE, MAX_CHUNKS_VALUE, value -> boundaryChunksX = value);
        boundaryChunksZField = createIntField(left + 24, top + 44, fieldWidth, "boundary_z", boundaryChunksZ,
                MIN_CHUNKS_VALUE, MAX_CHUNKS_VALUE, value -> boundaryChunksZ = value);
        gapChunksField = createIntField(left + 24, top + 78, fieldWidth, "gap", gapChunks,
                MIN_CHUNKS_VALUE, MAX_CHUNKS_VALUE, value -> gapChunks = value);

        addRenderableWidget(createBlockPickerButton(left, top + 112, columnWidth, "boundary_block", boundaryBlock,
                value -> boundaryBlock = value));
        addRenderableWidget(createBlockPickerButton(left, top + 136, columnWidth, "road_block", roadBlock,
                value -> roadBlock = value));
        addRenderableWidget(createBlockPickerButton(left, top + 160, columnWidth, "center_block", centerMarkerBlock,
                value -> centerMarkerBlock = value));
        int right = left + columnWidth + 8;
        addRenderableWidget(createBlockPickerButton(right, top + 10, columnWidth, "road_edge_block", roadEdgeBlock,
                value -> roadEdgeBlock = value));
        addRenderableWidget(createBlockPickerButton(right, top + 34, columnWidth, "road_center_block", roadCenterBlock,
                value -> roadCenterBlock = value));
        addRenderableWidget(createBlockPickerButton(left, top + 184, columnWidth, "platform_block", platformBlock,
                value -> platformBlock = value));
        addRenderableWidget(CycleButton.<PersonalSpaceData.RoadMode>builder(this::roadModeName)
                .withValues(PersonalSpaceData.RoadMode.ROAD, PersonalSpaceData.RoadMode.SOLID)
                .withInitialValue(roadMode)
                .create(right, top + 58, columnWidth, 20, text("road_mode"),
                        (button, value) -> roadMode = value));
        addRenderableWidget(boundaryChunksXField);
        addRenderableWidget(boundaryChunksZField);
        addRenderableWidget(gapChunksField);
        addChunkButtons(boundaryChunksXField);
        addChunkButtons(boundaryChunksZField);
        addChunkButtons(gapChunksField);

        addRenderableWidget(Button.builder(text("back_to_world"), button -> {
            advancedPage = AdvancedPage.WORLD;
            rebuildPersonalSpaceWidgets();
        }).bounds(right, top + 214, columnWidth, 20).build());
    }

    private IntSliderButton createColorSlider(int x, int y, int width, String key, int value, IntValueSetter setter) {
        return new IntSliderButton(x, y, width, 20, 0, 255, value, number -> text(key, number), number -> {
            setter.set(number);
            skyHexInput = skyHexValue();
            syncingSkyColor = true;
            skyHexField.setValue(skyHexInput);
            syncingSkyColor = false;
            updateCreateButtonState();
        });
    }

    private String skyHexValue() {
        return String.format(java.util.Locale.ROOT, "#%02X%02X%02X", skyRed, skyGreen, skyBlue);
    }

    private boolean hasValidSkyHex() {
        return skyHexInput == null || skyHexInput.matches("#[0-9a-fA-F]{6}");
    }

    private EditBox createBlockIdField(
            int x,
            int y,
            int width,
            String labelKey,
            String currentValue,
            StringValueSetter setter
    ) {
        EditBox field = new EditBox(
                font,
                x,
                y,
                width,
                20,
                text(labelKey)
        );

        field.setValue(currentValue);
        field.setMaxLength(80);
        field.setFilter(value -> value.isEmpty() || value.matches("[a-z0-9_:.\\-/]+"));
        field.setResponder(value -> {
            if (!value.isBlank()) {
                setter.set(value.trim());
            }
        });
        field.setTooltip(Tooltip.create(text("block.tooltip", text(labelKey))));

        return field;
    }

    private EditBox createIntField(
            int x,
            int y,
            int width,
            String labelKey,
            int currentValue,
            int minValue,
            int maxValue,
            IntValueSetter setter
    ) {
        EditBox field = new EditBox(font, x, y, width, 20, text(labelKey));
        field.setValue(Integer.toString(currentValue));
        field.setMaxLength(3);
        field.setFilter(value -> value.isEmpty() || value.matches("\\d{1,3}"));

        field.setResponder(value -> {
            try {
                int parsed = Integer.parseInt(value);
                setter.set(parsed);
            } catch (NumberFormatException ignored) {
            }

            updateCreateButtonState();
        });

        field.setTooltip(Tooltip.create(text("int.tooltip", text(labelKey), minValue, maxValue)));
        return field;
    }

    private void addChunkButtons(EditBox field) {
        int y = field.getY();
        int x = field.getX();
        int min = MIN_CHUNKS_VALUE;
        int max = MAX_CHUNKS_VALUE;
        addRenderableWidget(Button.builder(Component.literal("-"), button -> {
            try {
                field.setValue(Integer.toString(Mth.clamp(Integer.parseInt(field.getValue()) - 1, min, max)));
            } catch (NumberFormatException ignored) {
                field.setValue(Integer.toString(min));
            }
        }).bounds(x - 22, y, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+"), button -> {
            try {
                field.setValue(Integer.toString(Mth.clamp(Integer.parseInt(field.getValue()) + 1, min, max)));
            } catch (NumberFormatException ignored) {
                field.setValue(Integer.toString(min));
            }
        }).bounds(x + field.getWidth() + 2, y, 20, 20).build());
    }

    private int getPanelWidth() {
        return Math.min(PANEL_WIDTH, width - 12);
    }

    private int getPanelHeight() {
        return Math.min(PANEL_HEIGHT, height - 8);
    }

    private void rebuildPersonalSpaceWidgets() {
        clearWidgets();
        init();
    }

    private Component worldTypeName(PersonalSpaceData.WorldType type) {
        return switch (type) {
            case VOID -> text("world_type.void");
            case FLAT -> text("world_type.flat");
        };
    }

    private Component roadModeName(PersonalSpaceData.RoadMode mode) {
        return text(mode == PersonalSpaceData.RoadMode.ROAD ? "road_mode.road" : "road_mode.solid");
    }

    private void changeHeight(int delta) {
        int next = Mth.clamp(getHeightOrDefault() + delta, MIN_GROUND_LEVEL, MAX_GROUND_LEVEL);
        selectedHeight = next;

        if (heightField != null) {
            heightField.setValue(Integer.toString(next));
        }

        updateCreateButtonState();
    }

    private int getHeightOrDefault() {
        if (heightField == null) {
            return selectedHeight;
        }

        try {
            return Integer.parseInt(heightField.getValue());
        } catch (NumberFormatException ignored) {
            return selectedHeight;
        }
    }

    private int getClampedHeight() {
        return Mth.clamp(getHeightOrDefault(), MIN_GROUND_LEVEL, MAX_GROUND_LEVEL);
    }

    private boolean hasValidHeight() {
        if (heightField == null) {
            return selectedHeight >= MIN_GROUND_LEVEL && selectedHeight <= MAX_GROUND_LEVEL;
        }

        try {
            int value = Integer.parseInt(heightField.getValue());
            return value >= MIN_GROUND_LEVEL && value <= MAX_GROUND_LEVEL;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private boolean hasValidChunkSettings() {
        return isValidIntValue(boundaryChunksX, MIN_CHUNKS_VALUE, MAX_CHUNKS_VALUE)
                && isValidIntValue(boundaryChunksZ, MIN_CHUNKS_VALUE, MAX_CHUNKS_VALUE)
                && isValidIntValue(gapChunks, MIN_CHUNKS_VALUE, MAX_CHUNKS_VALUE)
                && isValidIntField(boundaryChunksXField, MIN_CHUNKS_VALUE, MAX_CHUNKS_VALUE)
                && isValidIntField(boundaryChunksZField, MIN_CHUNKS_VALUE, MAX_CHUNKS_VALUE)
                && isValidIntField(gapChunksField, MIN_CHUNKS_VALUE, MAX_CHUNKS_VALUE);
    }

    private boolean isValidIntField(EditBox field, int minValue, int maxValue) {
        if (field == null) {
            return true;
        }

        try {
            int value = Integer.parseInt(field.getValue().trim());
            return isValidIntValue(value, minValue, maxValue);
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private boolean isValidIntValue(int value, int minValue, int maxValue) {
        return value >= minValue && value <= maxValue;
    }


    private void updateCreateButtonState() {
        if (createButton != null) {
            createButton.active = hasValidHeight() && hasValidChunkSettings() && hasValidSkyHex();
        }
    }
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderPersonalSpaceBackground(graphics);

        int panelHeight = getPanelHeight();
        int panelX = (width - getPanelWidth()) / 2;
        int panelY = (height - panelHeight) / 2;

        drawLightPanel(graphics, panelX, panelY, getPanelWidth(), panelHeight);

        graphics.drawString(font, text("create"), panelX + 12, panelY + 10, 0x202020, false);
        graphics.drawString(font, advancedPage == AdvancedPage.WORLD ? text("visual_settings") : text("structure_settings.title"),
                panelX + getPanelWidth() / 2 + 4, panelY + 10, 0x404040, false);

        int left = panelX + 8;
        int top = panelY + 30;
        int columnWidth = (getPanelWidth() - 24) / 2;
        if (advancedPage == AdvancedPage.WORLD) {
            int right = left + columnWidth + 8;
            int visualLeft = right;
            graphics.drawString(font, text("ground_height"), left, top + 58, 0x404040, false);
            graphics.drawString(font, hasValidHeight() ? text("portal_y", getClampedHeight() + 1)
                    : text("height_error", MIN_GROUND_LEVEL, MAX_GROUND_LEVEL),
                    left, top + 118, hasValidHeight() ? 0x404040 : 0xAA0000, false);
            graphics.drawString(font, text("time"), visualLeft, top, 0x404040, false);
            graphics.drawString(font, text("biome"), visualLeft, top + 32, 0x404040, false);
            graphics.drawString(font, text("sky_color"), visualLeft, top + 64, 0x404040, false);
            graphics.fill(visualLeft + columnWidth - 24, top + 142, visualLeft + columnWidth - 4, top + 162,
                    0xFF000000 | (skyRed << 16) | (skyGreen << 8) | skyBlue);
        } else {
            int right = left + columnWidth + 8;
            graphics.drawString(font, text("boundary_x_chunks"), left, top, 0x404040, false);
            graphics.drawString(font, text("boundary_z_chunks"), left, top + 34, 0x404040, false);
            graphics.drawString(font, text("gap_chunks"), left, top + 68, 0x404040, false);
            graphics.drawString(font, text("preview.map"), right, top + 82, 0x404040, false);
            renderTopDownMiniMap(graphics, right, top + 94, columnWidth, 90);
        }
        renderPresetPreview(graphics, panelX, panelY, panelHeight);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderPresetPreview(GuiGraphics graphics, int panelX, int panelY, int panelHeight) {
        int previewX = panelX + getPanelWidth() + PREVIEW_GAP;
        int previewY = panelY;

        if (previewX + PREVIEW_WIDTH > width - 6) {
            return;
        }

        int previewHeight = Math.min(Math.max(230, panelHeight), height - previewY - 6);
        if (previewY < 0 || previewHeight < 220) return;

        drawLightPanel(graphics, previewX, previewY, PREVIEW_WIDTH, previewHeight);

        int textX = previewX + 10;
        int y = previewY + 10;

        graphics.drawString(font, text("preview.title"), textX, y, 0x202020, false);
        y += 14;

        graphics.drawString(font, text("preview.map"), textX, y, 0x606060, false);
        y += 10;

        int mapWidth = PREVIEW_WIDTH - 20;
        int mapHeight = 120;

        renderTopDownMiniMap(graphics, previewX + 10, y, mapWidth, mapHeight);

        y += mapHeight + 8;

        graphics.drawString(font, text("preview.preset", text(selectedPreset.translationKey)), textX, y, 0x606060, false);
        y += 12;

        graphics.drawString(font, text("preview.size", boundaryChunksX, boundaryChunksZ), textX, y, 0x606060, false);
        y += 12;

        graphics.drawString(font, text("preview.gap", gapChunks), textX, y, 0x606060, false);
        y += 12;

        graphics.drawString(font, text("preview.type", worldTypeName(selectedType)), textX, y, 0x606060, false);
    }

    private Button createBlockPickerButton(
            int x,
            int y,
            int width,
            String labelKey,
            String currentValue,
            StringValueSetter setter
    ) {
        return Button.builder(
                text("block_picker.button", text(labelKey), shortenBlockIdForPreview(currentValue)),
                button -> Minecraft.getInstance().setScreen(new PersonalSpaceBlockPickerScreen(
                        this,
                        text(labelKey),
                        currentValue,
                        value -> {
                            setter.set(value);
                            rebuildPersonalSpaceWidgets();
                        }
                ))
        ).bounds(x, y, width, 20).build();
    }

    private String shortenForPreview(String value, int maxLength) {
        if (value == null) {
            return "";
        }

        if (value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, Math.max(0, maxLength - 3)) + "...";
    }

    private String getLayerSummary() {
        if (layersPreset == null || layersPreset.isBlank()) {
            return text("layers_editor.empty").getString();
        }

        return shortenForPreview(layersPreset.replace(';', ' '), 52);
    }

    private String shortenBlockIdForPreview(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        String blockId = value;

        int colonIndex = blockId.indexOf(':');

        if (colonIndex >= 0 && colonIndex + 1 < blockId.length()) {
            blockId = blockId.substring(colonIndex + 1);
        }

        return shortenForPreview(blockId, 18);
    }


    private void drawLightPanel(GuiGraphics graphics, int x, int y, int panelWidth, int panelHeight) {
        graphics.fill(x + 2, y + 2, x + panelWidth + 2, y + panelHeight + 2, 0x33000000);
        graphics.fill(x, y, x + panelWidth, y + panelHeight, 0xFFE5E5E5);
        graphics.fill(x, y, x + panelWidth, y + 1, 0xFFFFFFFF);
        graphics.fill(x, y + panelHeight - 1, x + panelWidth, y + panelHeight, 0xFF777777);
        graphics.fill(x, y, x + 1, y + panelHeight, 0xFFFFFFFF);
        graphics.fill(x + panelWidth - 1, y, x + panelWidth, y + panelHeight, 0xFF777777);
    }

    private void renderSimplePresetPreview(GuiGraphics graphics, int x, int y, int width, int height) {
        int cellSize = Math.max(4, Math.min(width, height) / 9);
        int drawWidth = cellSize * 7;
        int drawHeight = cellSize * 7;
        int startX = x + (width - drawWidth) / 2;
        int startY = y + (height - drawHeight) / 2;

        int platformColor = getPlatformPreviewColor();
        int markerColor = getBlockPreviewColor(centerMarkerBlock, 0xFFFFFF55);

        for (int gridZ = 0; gridZ < 7; gridZ++) {
            for (int gridX = 0; gridX < 7; gridX++) {
                drawMiniMapCell(
                        graphics,
                        startX + gridX * cellSize,
                        startY + gridZ * cellSize,
                        cellSize,
                        platformColor
                );
            }
        }

        if (centerMarkerEnabled) {
            drawMiniMapCell(
                    graphics,
                    startX + 3 * cellSize,
                    startY + 3 * cellSize,
                    cellSize,
                    markerColor
            );
        }
    }

    private void renderTopDownMiniMap(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF080808);

        if (selectedType != PersonalSpaceData.WorldType.FLAT
                && selectedPreset != WorldPreset.ROAD_GRID) {
            renderSimplePresetPreview(graphics, x, y, width, height);
            return;
        }

        int plotX = boundaryChunksX * 16;
        int plotZ = boundaryChunksZ * 16;
        int gap = gapChunks * 16;
        int cycleX = Math.max(1, plotX + gap);
        int cycleZ = Math.max(1, plotZ + gap);
        int span = Math.max(48, Math.max(cycleX, cycleZ) * 3);
        int platformColor = getPlatformPreviewColor();
        int boundaryColor = getBlockPreviewColor(boundaryBlock, platformColor);
        int roadColor = getBlockPreviewColor(roadBlock,
                selectedType == PersonalSpaceData.WorldType.VOID ? 0xFF111111 : platformColor);
        int roadEdgeColor = getBlockPreviewColor(roadEdgeBlock, roadColor);
        int roadCenterColor = getBlockPreviewColor(roadCenterBlock, roadColor);
        int markerColor = getBlockPreviewColor(centerMarkerBlock, platformColor);

        for (int py = 0; py < height; py++) {
            for (int px = 0; px < width; px++) {
                int worldX = (px - width / 2) * span / Math.min(width, height) + plotX / 2;
                int worldZ = (py - height / 2) * span / Math.min(width, height) + plotZ / 2;
                int relX = plotX > 0 ? Math.floorMod(worldX, cycleX) : 0;
                int relZ = plotZ > 0 ? Math.floorMod(worldZ, cycleZ) : 0;
                boolean road = gap > 0 && ((plotX > 0 && relX >= plotX) || (plotZ > 0 && relZ >= plotZ));
                boolean center = !road && plotX > 0 && plotZ > 0 && centerMarkerEnabled
                        && relX == plotX / 2 && relZ == plotZ / 2;
                int color = platformColor;
                if (center) {
                    color = markerColor;
                } else if (road) {
                    color = roadColor;
                    if (roadMode == PersonalSpaceData.RoadMode.ROAD) {
                        boolean gapX = plotX > 0 && relX >= plotX;
                        int gapOffset = gapX ? relX - plotX : relZ - plotZ;
                        int alongRoad = gapX ? worldZ : worldX;
                        boolean edge = gap > 0 && (gapOffset == 0 || gapOffset == gap - 1);
                        boolean dashedCenter = gap >= 4
                                && (gapOffset == gap / 2 || gapOffset == gap / 2 - 1)
                                && Math.floorMod(alongRoad + 2, 8) < 4;
                        if (edge) color = roadEdgeColor;
                        if (dashedCenter) color = roadCenterColor;
                    }
                }
                graphics.fill(x + px, y + py, x + px + 1, y + py + 1, color);
            }
        }

        if (!isAirBlock(boundaryBlock)) {
            drawPreviewPlotBoundaries(graphics, x, y, width, height, plotX, plotZ, cycleX, cycleZ,
                    span, boundaryColor);
        }
    }

    private void drawPreviewPlotBoundaries(
            GuiGraphics graphics, int x, int y, int width, int height,
            int plotX, int plotZ, int cycleX, int cycleZ, int span, int color
    ) {
        if (plotX <= 0 && plotZ <= 0) return;

        double scale = (double) Math.min(width, height) / span;
        double originX = x + width / 2 - plotX / 2.0 * scale;
        double originZ = y + height / 2 - plotZ / 2.0 * scale;
        int firstX = plotX > 0 ? (int) Math.floor((x - originX) / (cycleX * scale)) : 0;
        int lastX = plotX > 0 ? (int) Math.ceil((x + width - originX) / (cycleX * scale)) : 0;
        int firstZ = plotZ > 0 ? (int) Math.floor((y - originZ) / (cycleZ * scale)) : 0;
        int lastZ = plotZ > 0 ? (int) Math.ceil((y + height - originZ) / (cycleZ * scale)) : 0;

        for (int gridX = firstX; gridX <= lastX; gridX++) {
            int left = plotX > 0 ? (int) Math.ceil(originX + gridX * cycleX * scale) : x;
            int right = plotX > 0 ? (int) Math.ceil(originX + (gridX * cycleX + plotX) * scale) - 1 : x + width - 1;
            for (int gridZ = firstZ; gridZ <= lastZ; gridZ++) {
                int top = plotZ > 0 ? (int) Math.ceil(originZ + gridZ * cycleZ * scale) : y;
                int bottom = plotZ > 0 ? (int) Math.ceil(originZ + (gridZ * cycleZ + plotZ) * scale) - 1 : y + height - 1;
                int clippedLeft = Math.max(x, left);
                int clippedRight = Math.min(x + width - 1, right);
                int clippedTop = Math.max(y, top);
                int clippedBottom = Math.min(y + height - 1, bottom);
                if (clippedLeft > clippedRight || clippedTop > clippedBottom) continue;
                if (plotX > 0 && left >= x && left < x + width)
                    graphics.fill(left, clippedTop, left + 1, clippedBottom + 1, color);
                if (plotX > 0 && right >= x && right < x + width)
                    graphics.fill(right, clippedTop, right + 1, clippedBottom + 1, color);
                if (plotZ > 0 && top >= y && top < y + height)
                    graphics.fill(clippedLeft, top, clippedRight + 1, top + 1, color);
                if (plotZ > 0 && bottom >= y && bottom < y + height)
                    graphics.fill(clippedLeft, bottom, clippedRight + 1, bottom + 1, color);
            }
        }
    }

    private boolean isAirBlock(String blockId) {
        return blockId == null || blockId.equalsIgnoreCase("minecraft:air") || blockId.equalsIgnoreCase("air");
    }

    private void drawMiniMapCell(GuiGraphics graphics, int x, int y, int size, int color) {
        graphics.fill(x, y, x + size, y + size, 0xFF000000);

        int inset = size >= 5 ? 1 : 0;
        graphics.fill(x + inset, y + inset, x + size - inset, y + size - inset, color);
    }

    private int getPlatformPreviewColor() {
        String topLayerBlock = getTopLayerBlockId();

        if (selectedType == PersonalSpaceData.WorldType.VOID) {
            return selectedPreset == WorldPreset.ROAD_GRID
                    ? getBlockPreviewColor(platformBlock, isAirBlock(platformBlock) ? 0xFF111111 : 0xFF6A6A6A)
                    : 0xFF111111;
        }

        return getBlockPreviewColor(topLayerBlock, 0xFF6A8F3A);
    }

    private String getTopLayerBlockId() {
        if (layersPreset == null || layersPreset.isBlank()) {
            return "minecraft:grass_block";
        }

        String[] layers = layersPreset.split(";");
        if (layers.length == 0) {
            return "minecraft:grass_block";
        }

        String last = layers[layers.length - 1];
        String[] parts = last.split(",");
        if (parts.length < 1) {
            return "minecraft:grass_block";
        }

        return parts[0].trim();
    }

    private int getBlockPreviewColor(String blockId, int fallback) {
        if (blockId == null) {
            return fallback;
        }

        String id = blockId.toLowerCase();

        if (id.contains("air")) return fallback;
        if (id.contains("obsidian")) return 0xFF30243E;
        if (id.contains("white_concrete")) return 0xFFF2F2F2;
        if (id.contains("barrier")) return 0xFFFF5555;
        if (id.contains("glowstone")) return 0xFFFFD54F;
        if (id.contains("sea_lantern")) return 0xFFB3E5FC;
        if (id.contains("end_rod")) return 0xFFF8F8E8;
        if (id.contains("stone_bricks")) return 0xFF8A8A8A;
        if (id.contains("smooth_stone")) return 0xFF9A9A9A;
        if (id.contains("stone")) return 0xFF7A7A7A;
        if (id.contains("deepslate")) return 0xFF4A4A55;
        if (id.contains("light_gray_concrete")) return 0xFFBDBDBD;
        if (id.contains("grass_block")) return 0xFF6FAF45;
        if (id.contains("dirt")) return 0xFF8B5A2B;
        if (id.contains("sand")) return 0xFFE7D28B;
        if (id.contains("snow")) return 0xFFF2F6FF;
        if (id.contains("water")) return 0xFF3F76E4;
        if (id.contains("wood")) return 0xFF8B6B3F;
        if (id.contains("planks")) return 0xFFA67C52;

        return fallback;
    }

    @Override
    protected void renderBlurredBackground(float partialTick) {
    }

    private void renderPersonalSpaceBackground(GuiGraphics graphics) {
        graphics.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @FunctionalInterface
    private interface IntValueSetter {
        void set(int value);
    }

    @FunctionalInterface
    private interface StringValueSetter {
        void set(String value);
    }
}