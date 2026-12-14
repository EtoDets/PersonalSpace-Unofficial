package me.eigenraven.personalspace.client.gui;

import me.eigenraven.personalspace.client.ClientPersonalSpaceSettings;
import me.eigenraven.personalspace.network.UpdatePersonalSpaceSettingsPacket;
import me.eigenraven.personalspace.network.UsePortalPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;


public final class PortalTeleportConfirmScreen extends Screen {
    private final BlockPos portalPos;
    private final ResourceLocation clickedLevelId;
    private final Component dimensionName;
    private final boolean personalSpaceLevel;
    private final ClientPersonalSpaceSettings.Settings originalSettings;
    private boolean saved;

    private int selectedTime;
    private int selectedRed;
    private int selectedGreen;
    private int selectedBlue;

    private String lockedBiomeName;
    private boolean lockedTreesEnabled;
    private boolean lockedFoliageEnabled;
    private boolean selectedWeatherEnabled;
    private boolean selectedCloudsEnabled;
    private String lockedLayersPreset;

    private Button timeButton;

    private static final long[] TIME_VALUES = {
            1000L,
            6000L,
            12000L,
            18000L
    };

    private enum TimePreset {
        MORNING("settings.time.morning"),
        DAY("settings.time.day"),
        EVENING("settings.time.evening"),
        NIGHT("settings.time.night");

        private final String key;

        TimePreset(String key) {
            this.key = key;
        }
    }

    private static final TimePreset[] TIME_PRESETS = {
            TimePreset.MORNING,
            TimePreset.DAY,
            TimePreset.EVENING,
            TimePreset.NIGHT
    };

    public PortalTeleportConfirmScreen(
            BlockPos portalPos,
            ResourceLocation clickedLevelId,
            Component dimensionName,
            boolean settings
    ) {
        super(Component.translatable("screen.personalspace.portal.title"));
        this.portalPos = portalPos;
        this.clickedLevelId = clickedLevelId;
        this.dimensionName = dimensionName;
        this.personalSpaceLevel = settings;
        this.originalSettings = settings ? ClientPersonalSpaceSettings.get(clickedLevelId) : null;

        if (personalSpaceLevel) {
            ClientPersonalSpaceSettings.Settings current = originalSettings;

            this.selectedTime = snapTimeToPreset(current.timeOfDay());
            this.selectedRed = current.skyRed();
            this.selectedGreen = current.skyGreen();
            this.selectedBlue = current.skyBlue();

            this.lockedBiomeName = current.biomeName();
            this.lockedTreesEnabled = current.treesEnabled();
            this.lockedFoliageEnabled = current.foliageEnabled();

            this.selectedWeatherEnabled = current.weatherEnabled();
            this.selectedCloudsEnabled = current.cloudsEnabled();

            this.lockedLayersPreset = current.layersPreset();
        }
    }

    private static Component settingsText(String key) {
        return Component.translatable("gui.personalspace." + key);
    }

    private static Component settingsText(String key, Object... args) {
        return Component.translatable("gui.personalspace." + key, args);
    }

    private static Component onOff(boolean value) {
        return value ? settingsText("on") : settingsText("off");
    }

    @Override
    protected void init() {
        super.init();

        int centerX = width / 2;
        int panelWidth = personalSpaceLevel ? Math.min(290, Math.max(220, width - 20)) : 240;
        int left = centerX - panelWidth / 2;
        int columnWidth = (panelWidth - 5) / 2;
        int startY = personalSpaceLevel
                ? Math.max(8, height / 2 - 116)
                : height / 2 - 45;

        addRenderableWidget(Button.builder(
                Component.translatable("screen.personalspace.portal.enter"),
                button -> {
                    PacketDistributor.sendToServer(new UsePortalPacket(
                            portalPos,
                            clickedLevelId
                    ));

                    onClose();
                }
        ).bounds(left, startY + (personalSpaceLevel ? 30 : 45), panelWidth, 20).build());

        if (!personalSpaceLevel) {
            addRenderableWidget(Button.builder(
                    Component.translatable("gui.cancel"),
                    button -> Minecraft.getInstance().setScreen(null)
            ).bounds(left, startY + 75, panelWidth, 20).build());

            return;
        }

        timeButton = Button.builder(
                getTimeButtonText(),
                button -> cycleTime()
        ).bounds(left, startY + 53, panelWidth, 20).build();

        addRenderableWidget(timeButton);

        addRenderableWidget(new IntSliderButton(
                left,
                startY + 76,
                columnWidth,
                20,
                0,
                255,
                selectedRed,
                value -> settingsText("settings.sky_r", value),
                value -> {
                    selectedRed = value;
                    preview();
                }
        ));

        addRenderableWidget(new IntSliderButton(
                left + columnWidth + 5,
                startY + 76,
                columnWidth,
                20,
                0,
                255,
                selectedGreen,
                value -> settingsText("settings.sky_g", value),
                value -> {
                    selectedGreen = value;
                    preview();
                }
        ));

        addRenderableWidget(new IntSliderButton(
                left,
                startY + 99,
                columnWidth,
                20,
                0,
                255,
                selectedBlue,
                value -> settingsText("settings.sky_b", value),
                value -> {
                    selectedBlue = value;
                    preview();
                }
        ));

        addRenderableWidget(Button.builder(
                settingsText("settings.weather", onOff(selectedWeatherEnabled)),
                button -> {
                    selectedWeatherEnabled = !selectedWeatherEnabled;
                    button.setMessage(settingsText("settings.weather", onOff(selectedWeatherEnabled)));
                    preview();
                }
        ).bounds(left, startY + 122, columnWidth, 20).build());

        addRenderableWidget(Button.builder(
                settingsText("settings.clouds", onOff(selectedCloudsEnabled)),
                button -> {
                    selectedCloudsEnabled = !selectedCloudsEnabled;
                    button.setMessage(settingsText("settings.clouds", onOff(selectedCloudsEnabled)));
                    preview();
                }
        ).bounds(left + columnWidth + 5, startY + 122, columnWidth, 20).build());

        addRenderableWidget(Button.builder(
                settingsText("settings.save"),
                button -> {
                    selectedTime = snapTimeToPreset(selectedTime);
                    preview();

                    PacketDistributor.sendToServer(new UpdatePersonalSpaceSettingsPacket(
                            selectedTime,
                            selectedRed,
                            selectedGreen,
                            selectedBlue,
                            lockedBiomeName,
                            lockedTreesEnabled,
                            lockedFoliageEnabled,
                            selectedWeatherEnabled,
                            selectedCloudsEnabled,
                            lockedLayersPreset
                    ));

                    saved = true;
                    onClose();
                }
        ).bounds(left, startY + 145, columnWidth, 20).build());

        addRenderableWidget(Button.builder(
                settingsText("settings.cancel"),
                button -> onClose()
        ).bounds(left + columnWidth + 5, startY + 145, columnWidth, 20).build());

        addRenderableWidget(Button.builder(
                Component.translatable("screen.personalspace.delete.button"),
                button -> Minecraft.getInstance().setScreen(
                        new DeletePersonalSpaceConfirmScreen(this, clickedLevelId)
                )
        ).bounds(left, startY + 168, panelWidth, 20).build());

        preview();
    }

    @Override
    public void onClose() {
        if (originalSettings != null && !saved) {
            ClientPersonalSpaceSettings.set(clickedLevelId, originalSettings.timeOfDay(),
                    originalSettings.skyRed(), originalSettings.skyGreen(), originalSettings.skyBlue(),
                    originalSettings.biomeName(), originalSettings.treesEnabled(),
                    originalSettings.foliageEnabled(), originalSettings.weatherEnabled(), originalSettings.cloudsEnabled(),
                    originalSettings.layersPreset());
        }
        super.onClose();
    }

    private void preview() {
        if (!personalSpaceLevel) {
            return;
        }

        ClientPersonalSpaceSettings.set(
                clickedLevelId,
                selectedTime,
                selectedRed,
                selectedGreen,
                selectedBlue,
                lockedBiomeName,
                lockedTreesEnabled,
                lockedFoliageEnabled,
                selectedWeatherEnabled,
                selectedCloudsEnabled,
                lockedLayersPreset
        );
    }

    private static int snapTimeToPreset(long rawTime) {
        long normalized = rawTime % 24000L;

        if (normalized < 0L) {
            normalized += 24000L;
        }

        int bestIndex = 0;
        long bestDistance = Long.MAX_VALUE;
        for (int i = 0; i < TIME_VALUES.length; i++) {
            long distance = Math.abs(TIME_VALUES[i] - normalized);
            if (distance < bestDistance) {
                bestDistance = distance;
                bestIndex = i;
            }
        }
        return (int) TIME_VALUES[bestIndex];
    }

    private int getTimeIndex() {
        long normalized = selectedTime % 24000L;

        if (normalized < 0L) {
            normalized += 24000L;
        }

        int bestIndex = 0;
        long bestDistance = Long.MAX_VALUE;

        for (int i = 0; i < TIME_VALUES.length; i++) {
            long distance = Math.abs(TIME_VALUES[i] - normalized);

            if (distance < bestDistance) {
                bestDistance = distance;
                bestIndex = i;
            }
        }

        return bestIndex;
    }

    private Component getTimeButtonText() {
        return settingsText("settings.time", settingsText(TIME_PRESETS[getTimeIndex()].key));
    }

    private void cycleTime() {
        int nextIndex = (getTimeIndex() + 1) % TIME_VALUES.length;
        selectedTime = (int) TIME_VALUES[nextIndex];

        if (timeButton != null) {
            timeButton.setMessage(getTimeButtonText());
        }

        preview();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderPersonalSpaceBackground(graphics);

        int centerX = width / 2;
        int panelWidth = personalSpaceLevel ? Math.min(290, Math.max(220, width - 20)) : 240;
        int left = centerX - panelWidth / 2;
        int startY = personalSpaceLevel ? Math.max(8, height / 2 - 116) : height / 2 - 45;
        int boxHeight = personalSpaceLevel ? 232 : 120;

        graphics.fill(left - 5, startY - 8, left + panelWidth + 5, startY + boxHeight, 0xCC101010);
        graphics.fill(left - 3, startY - 6, left + panelWidth + 3, startY + boxHeight - 2, 0xCC303030);

        graphics.drawCenteredString(
                font,
                title,
                centerX,
                startY + 5,
                0xFFFFFF
        );

        graphics.drawCenteredString(
                font,
                dimensionName,
                centerX,
                startY + (personalSpaceLevel ? 16 : 25),
                0xA0D8FF
        );

        if (personalSpaceLevel) {
            graphics.fill(left, startY + 190, left + panelWidth, startY + 198, 0xFFFFFFFF);
            graphics.fill(left + 1, startY + 191, left + panelWidth - 1, startY + 197,
                    0xFF000000 | (selectedRed << 16) | (selectedGreen << 8) | selectedBlue);

            graphics.drawString(
                    font,
                    settingsText("settings.worldgen_locked"),
                    left,
                    startY + 200,
                    0x777777,
                    false
            );

            graphics.drawString(
                    font,
                    settingsText("settings.locked_biome", lockedBiomeName),
                    left,
                    startY + 212,
                    0x777777,
                    false
            );
        }

        super.render(graphics, mouseX, mouseY, partialTick);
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
}