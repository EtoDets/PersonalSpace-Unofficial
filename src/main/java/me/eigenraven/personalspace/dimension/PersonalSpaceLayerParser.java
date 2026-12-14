package me.eigenraven.personalspace.dimension;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public final class PersonalSpaceLayerParser {
    private PersonalSpaceLayerParser() {
    }

    public record Layer(BlockState state, int count) {
    }

    public static List<Layer> parse(String preset) {
        List<Layer> layers = new ArrayList<>();

        if (preset == null || preset.isBlank()) {
            return layers;
        }

        String[] parts = preset.split(";");

        for (String rawPart : parts) {
            String part = rawPart.trim();

            if (part.isEmpty()) {
                continue;
            }

            String blockId = part;
            int count = 1;

            int commaIndex = part.lastIndexOf(',');
            int starIndex = part.lastIndexOf('*');

            int separatorIndex = Math.max(commaIndex, starIndex);

            if (separatorIndex >= 0) {
                blockId = part.substring(0, separatorIndex).trim();

                try {
                    count = Integer.parseInt(part.substring(separatorIndex + 1).trim());
                } catch (NumberFormatException ignored) {
                    count = 1;
                }
            }

            if (count <= 0) {
                continue;
            }

            ResourceLocation id = ResourceLocation.tryParse(blockId);

            if (id == null) {
                continue;
            }

            var block = BuiltInRegistries.BLOCK.getOptional(id);
            if (block.isEmpty()) {
                continue;
            }

            layers.add(new Layer(block.get().defaultBlockState(), Math.min(count, 256)));
        }

        return layers;
    }
}