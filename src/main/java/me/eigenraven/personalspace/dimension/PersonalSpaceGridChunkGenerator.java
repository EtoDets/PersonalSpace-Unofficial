package me.eigenraven.personalspace.dimension;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.eigenraven.personalspace.registry.PSChunkGenerators;
import me.eigenraven.personalspace.data.PersonalSpaceData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.util.RandomSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public class PersonalSpaceGridChunkGenerator extends ChunkGenerator {
    private record RoadSettings(String edge, String center, String mode) {
        private static final MapCodec<RoadSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.optionalFieldOf("edge", "minecraft:white_concrete").forGetter(RoadSettings::edge),
                Codec.STRING.optionalFieldOf("center", "minecraft:white_concrete").forGetter(RoadSettings::center),
                Codec.STRING.optionalFieldOf("mode", "SOLID").forGetter(RoadSettings::mode)
        ).apply(instance, RoadSettings::new));
    }

    private record TerrainSettings(String mode, String platform, boolean trees, boolean foliage) {
        private static final MapCodec<TerrainSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.optionalFieldOf("mode", "FLAT").forGetter(TerrainSettings::mode),
                Codec.STRING.optionalFieldOf("platform", "minecraft:smooth_stone").forGetter(TerrainSettings::platform),
                Codec.BOOL.optionalFieldOf("trees", false).forGetter(TerrainSettings::trees),
                Codec.BOOL.optionalFieldOf("foliage", false).forGetter(TerrainSettings::foliage)
        ).apply(instance, TerrainSettings::new));
    }

    public static final MapCodec<PersonalSpaceGridChunkGenerator> CODEC =
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter((PersonalSpaceGridChunkGenerator generator) -> generator.source),
                    Codec.INT.fieldOf("min_y").forGetter(generator -> generator.minY),
                    Codec.INT.fieldOf("height").forGetter(generator -> generator.height),
                    Codec.INT.fieldOf("ground_y").forGetter(generator -> generator.groundY),
                    Codec.STRING.fieldOf("layers_preset").forGetter(generator -> generator.layersPreset),
                    Codec.INT.fieldOf("plot_chunks_x").forGetter(generator -> generator.plotChunksX),
                    Codec.INT.fieldOf("plot_chunks_z").forGetter(generator -> generator.plotChunksZ),
                    Codec.INT.fieldOf("gap_chunks").forGetter(generator -> generator.gapChunks),
                    Codec.STRING.fieldOf("boundary_block").forGetter(generator -> generator.boundaryBlock),
                    Codec.STRING.fieldOf("road_block").forGetter(generator -> generator.roadBlock),
                    RoadSettings.CODEC.codec().optionalFieldOf("road_settings", new RoadSettings("minecraft:white_concrete", "minecraft:white_concrete", "SOLID"))
                            .forGetter(generator -> new RoadSettings(generator.roadEdgeBlock, generator.roadCenterBlock, generator.roadMode.name())),
                    Codec.STRING.fieldOf("center_marker_block").forGetter(generator -> generator.centerMarkerBlock),
                    Codec.BOOL.fieldOf("center_marker_enabled").forGetter(generator -> generator.centerMarkerEnabled),
                    Codec.INT.fieldOf("origin_x").forGetter(generator -> generator.originX),
                    Codec.INT.fieldOf("origin_z").forGetter(generator -> generator.originZ),
                    TerrainSettings.CODEC.codec().optionalFieldOf("terrain_settings", new TerrainSettings("FLAT", "minecraft:smooth_stone", false, false))
                            .forGetter(generator -> new TerrainSettings(generator.voidGrid ? "VOID" : "FLAT", generator.platformBlock, generator.trees, generator.foliage))
            ).apply(instance, (source, minY, height, groundY, layersPreset, plotChunksX, plotChunksZ, gapChunks,
                               boundaryBlock, roadBlock, roadSettings, centerMarkerBlock, centerMarkerEnabled,
                               originX, originZ, terrainSettings) -> new PersonalSpaceGridChunkGenerator(
                    source, minY, height, groundY, layersPreset, plotChunksX, plotChunksZ, gapChunks,
                    boundaryBlock, roadBlock, roadSettings, centerMarkerBlock, centerMarkerEnabled,
                    originX, originZ, terrainSettings.mode(), terrainSettings.platform(), terrainSettings.trees(), terrainSettings.foliage())));

    private final BiomeSource source;

    private final int minY;
    private final int height;
    private final int groundY;

    private final String layersPreset;

    private final int plotChunksX;
    private final int plotChunksZ;
    private final int gapChunks;

    private final String boundaryBlock;
    private final String roadBlock;
    private final String roadEdgeBlock;
    private final String roadCenterBlock;
    private final PersonalSpaceData.RoadMode roadMode;
    private final String centerMarkerBlock;

    private final boolean centerMarkerEnabled;

    private final int originX;
    private final int originZ;
    private final boolean voidGrid;
    private final String platformBlock;
    private final boolean trees;
    private final boolean foliage;

    private final List<PersonalSpaceLayerParser.Layer> cachedLayers;
    private final int totalLayerHeight;
    private final int layerStartY;

    private final BlockState plotTopState;
    private final BlockState roadState;
    private final BlockState roadEdgeState;
    private final BlockState roadCenterState;
    private final BlockState boundaryState;
    private final BlockState centerState;
    private final BlockState platformState;

    public PersonalSpaceGridChunkGenerator(
            BiomeSource source,
            int minY,
            int height,
            int groundY,
            String layersPreset,
            int plotChunksX,
            int plotChunksZ,
            int gapChunks,
            String boundaryBlock,
            String roadBlock,
            RoadSettings roadSettings,
            String centerMarkerBlock,
            boolean centerMarkerEnabled,
            int originX,
            int originZ,
            String mode,
            String platformBlock,
            boolean trees,
            boolean foliage
    ) {
        super(source);

        this.source = source;

        this.minY = minY;
        this.height = height;
        this.groundY = Mth.clamp(groundY, minY, minY + height - 1);

        this.layersPreset = layersPreset == null
                ? "minecraft:bedrock,1;minecraft:dirt,127;minecraft:grass_block,1"
                : layersPreset;

        this.plotChunksX = Math.max(0, plotChunksX);
        this.plotChunksZ = Math.max(0, plotChunksZ);
        this.gapChunks = Math.max(0, gapChunks);

        this.boundaryBlock = boundaryBlock;
        this.roadBlock = roadBlock;
        if (roadSettings == null) {
            roadSettings = new RoadSettings(roadBlock, roadBlock, "SOLID");
        }
        this.roadEdgeBlock = roadSettings.edge() == null || roadSettings.edge().isBlank() ? roadBlock : roadSettings.edge();
        this.roadCenterBlock = roadSettings.center() == null || roadSettings.center().isBlank() ? roadBlock : roadSettings.center();
        this.roadMode = parseRoadMode(roadSettings.mode());
        this.centerMarkerBlock = centerMarkerBlock;

        this.centerMarkerEnabled = centerMarkerEnabled;

        this.originX = originX;
        this.originZ = originZ;
        this.voidGrid = "VOID".equalsIgnoreCase(mode);
        this.trees = trees;
        this.foliage = foliage;
        this.platformBlock = platformBlock == null || platformBlock.isBlank()
                ? "minecraft:smooth_stone"
                : platformBlock;

        this.cachedLayers = buildSafeLayers(this.layersPreset);

        int layerHeight = 0;

        for (PersonalSpaceLayerParser.Layer layer : cachedLayers) {
            layerHeight += layer.count();
        }

        int availableLayerHeight = this.groundY - this.minY + 1;
        this.totalLayerHeight = Math.max(1, Math.min(layerHeight, Math.min(height, availableLayerHeight)));
        this.layerStartY = this.groundY - this.totalLayerHeight + 1;

        this.plotTopState = cachedLayers.isEmpty()
                ? Blocks.GRASS_BLOCK.defaultBlockState()
                : cachedLayers.get(cachedLayers.size() - 1).state();

        this.roadState = blockStateFromId(
                this.roadBlock,
                Blocks.COBBLESTONE.defaultBlockState()
        );
        this.roadEdgeState = blockStateFromId(this.roadEdgeBlock, this.roadState);
        this.roadCenterState = blockStateFromId(this.roadCenterBlock, this.roadState);

        this.boundaryState = blockStateFromId(
                this.boundaryBlock,
                Blocks.WHITE_CONCRETE.defaultBlockState()
        );

        this.centerState = blockStateFromId(
                this.centerMarkerBlock,
                Blocks.SEA_LANTERN.defaultBlockState()
        );
        this.platformState = blockStateFromId(this.platformBlock, Blocks.OBSIDIAN.defaultBlockState());
    }

    public PersonalSpaceGridChunkGenerator(
            BiomeSource source, int minY, int height, int groundY, String layersPreset,
            int plotChunksX, int plotChunksZ, int gapChunks, String boundaryBlock, String roadBlock,
            String roadEdgeBlock, String roadCenterBlock, String roadMode, String centerMarkerBlock,
            boolean centerMarkerEnabled, int originX, int originZ
    ) {
        this(source, minY, height, groundY, layersPreset, plotChunksX, plotChunksZ, gapChunks,
                boundaryBlock, roadBlock, new RoadSettings(roadEdgeBlock, roadCenterBlock, roadMode),
                centerMarkerBlock, centerMarkerEnabled, originX, originZ, "FLAT", "minecraft:smooth_stone", false, false);
    }

    public PersonalSpaceGridChunkGenerator(
            BiomeSource source, int minY, int height, int groundY, String layersPreset,
            int plotChunksX, int plotChunksZ, int gapChunks, String boundaryBlock, String roadBlock,
            String centerMarkerBlock, boolean centerMarkerEnabled, int originX, int originZ
    ) {
        this(source, minY, height, groundY, layersPreset, plotChunksX, plotChunksZ, gapChunks,
                boundaryBlock, roadBlock, new RoadSettings(roadBlock, roadBlock, "SOLID"), centerMarkerBlock,
                centerMarkerEnabled, originX, originZ, "FLAT", "minecraft:smooth_stone", false, false);
    }

    public PersonalSpaceGridChunkGenerator(
            BiomeSource source, int minY, int height, int groundY, String layersPreset,
            int plotChunksX, int plotChunksZ, int gapChunks, String boundaryBlock, String roadBlock,
            String roadEdgeBlock, String roadCenterBlock, String roadMode, String centerMarkerBlock,
            boolean centerMarkerEnabled, int originX, int originZ, String mode, String platformBlock,
            boolean trees, boolean foliage
    ) {
        this(source, minY, height, groundY, layersPreset, plotChunksX, plotChunksZ, gapChunks,
                boundaryBlock, roadBlock, new RoadSettings(roadEdgeBlock, roadCenterBlock, roadMode),
                centerMarkerBlock, centerMarkerEnabled, originX, originZ, mode, platformBlock, trees, foliage);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return PSChunkGenerators.PERSONAL_SPACE_GRID.get();
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(
            Blender blender,
            RandomState randomState,
            StructureManager structureManager,
            ChunkAccess chunk
    ) {
        ChunkPos chunkPos = chunk.getPos();

        int minBlockX = chunkPos.getMinBlockX();
        int minBlockZ = chunkPos.getMinBlockZ();

        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();

        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                int worldX = minBlockX + localX;
                int worldZ = minBlockZ + localZ;

                for (int y = layerStartY; y <= groundY; y++) {
                    BlockState state = getStateAt(worldX, y, worldZ);

                    if (!state.isAir()) {
                        mutablePos.set(worldX, y, worldZ);
                        chunk.setBlockState(mutablePos, state, false);
                    }
                }
            }
        }

        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getBaseHeight(
            int x,
            int z,
            Heightmap.Types type,
            LevelHeightAccessor level,
            RandomState randomState
    ) {
        if (voidGrid) {
            return getTopStateAt(x, z).isAir() ? minY : groundY + 1;
        }
        return groundY + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(
            int x,
            int z,
            LevelHeightAccessor level,
            RandomState randomState
    ) {
        BlockState[] states = new BlockState[height];

        for (int i = 0; i < states.length; i++) {
            int y = minY + i;

            states[i] = getStateAt(x, y, z);
        }

        return new NoiseColumn(minY, states);
    }

    @Override
    public void buildSurface(
            WorldGenRegion region,
            StructureManager structureManager,
            RandomState randomState,
            ChunkAccess chunk
    ) {
    }

    @Override
    public void applyCarvers(
            WorldGenRegion region,
            long seed,
            RandomState randomState,
            BiomeManager biomeManager,
            StructureManager structureManager,
            ChunkAccess chunk,
            GenerationStep.Carving carving
    ) {
    }

    @Override
    public void applyBiomeDecoration(
            WorldGenLevel level,
            ChunkAccess chunk,
            StructureManager structureManager
    ) {
        if (voidGrid || (!trees && !foliage)) {
            return;
        }
        ChunkPos pos = chunk.getPos();
        RandomSource random = RandomSource.create(level.getSeed() ^ ((long) pos.x * 341873128712L) ^ ((long) pos.z * 132897987541L));
        if (trees) {
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                    if (!OakTreePositions.candidate(level.getSeed(), x, z)) {
                        continue;
                    }
                    long candidate = ((long) x << 32) | (z & 0xffffffffL);
                    BlockPos base = new BlockPos(x, groundY + 1, z);
                    if (level.getBlockState(base.below()).is(BlockTags.DIRT)) {
                        RandomSource treeRandom = RandomSource.create(level.getSeed() ^ candidate);
                        level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                                .getHolder(TreeFeatures.OAK)
                                .ifPresent(feature -> feature.value().place(level, this, treeRandom, base));
                    }
                }
            }
        }
        if (foliage) {
            for (int i = 0; i < 48; i++) {
                BlockPos base = new BlockPos(pos.getMinBlockX() + random.nextInt(16), groundY + 1, pos.getMinBlockZ() + random.nextInt(16));
                if (level.getBlockState(base.below()).is(Blocks.GRASS_BLOCK) && level.isEmptyBlock(base)) {
                    int variant = random.nextInt(20);
                    BlockState plant = (variant == 0 ? Blocks.DANDELION : variant == 1 ? Blocks.POPPY
                            : variant < 7 ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState();
                    level.setBlock(base, plant, 2);
                }
            }
        }
    }

    @Override
    public void createStructures(
            RegistryAccess registryAccess,
            ChunkGeneratorStructureState structureState,
            StructureManager structureManager,
            ChunkAccess chunk,
            StructureTemplateManager structureTemplateManager
    ) {
    }

    @Override
    public void createReferences(
            WorldGenLevel level,
            StructureManager structureManager,
            ChunkAccess chunk
    ) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
    }

    @Override
    public int getGenDepth() {
        return height;
    }

    @Override
    public int getSeaLevel() {
        return -64;
    }

    @Override
    public int getMinY() {
        return minY;
    }

    @Override
    public void addDebugScreenInfo(
            List<String> lines,
            RandomState randomState,
            BlockPos pos
    ) {
        lines.add("PersonalSpace grid generator");
    }

    private BlockState getStateAt(int worldX, int y, int worldZ) {
        if (y < layerStartY || y > groundY) {
            return Blocks.AIR.defaultBlockState();
        }

        if (voidGrid) {
            return y == groundY ? getTopStateAt(worldX, worldZ) : Blocks.AIR.defaultBlockState();
        }

        if (y == groundY) {
            return getTopStateAt(worldX, worldZ);
        }

        return getLayerStateAtY(y);
    }

    private BlockState getLayerStateAtY(int y) {
        if (cachedLayers.isEmpty()) {
            return Blocks.DIRT.defaultBlockState();
        }

        int relativeY = y - layerStartY;
        int cursor = 0;

        for (PersonalSpaceLayerParser.Layer layer : cachedLayers) {
            cursor += layer.count();

            if (relativeY < cursor) {
                return layer.state();
            }
        }

        return cachedLayers.get(cachedLayers.size() - 1).state();
    }

    private BlockState getTopStateAt(int worldX, int worldZ) {
        int plotBlocksX = plotChunksX * 16;
        int plotBlocksZ = plotChunksZ * 16;
        int gapBlocks = gapChunks * 16;

        int cycleBlocksX = Math.max(1, plotBlocksX + gapBlocks);
        int cycleBlocksZ = Math.max(1, plotBlocksZ + gapBlocks);

        int relX = plotChunksX > 0 ? Math.floorMod(worldX - originX, cycleBlocksX) : 0;
        int relZ = plotChunksZ > 0 ? Math.floorMod(worldZ - originZ, cycleBlocksZ) : 0;

        boolean road = gapChunks > 0 &&
                ((plotChunksX > 0 && relX >= plotBlocksX) ||
                        (plotChunksZ > 0 && relZ >= plotBlocksZ));

        boolean boundary = !road &&
                ((plotChunksX > 0 && (relX == 0 || relX == plotBlocksX - 1)) ||
                        (plotChunksZ > 0 && (relZ == 0 || relZ == plotBlocksZ - 1)));

        boolean center =
                !road && plotChunksX > 0 && plotChunksZ > 0 &&
                        centerMarkerEnabled &&
                        relX == plotBlocksX / 2 &&
                        relZ == plotBlocksZ / 2;

        if (center && !centerState.isAir()) {
            return centerState;
        }

        if (road) {
            if (roadMode == PersonalSpaceData.RoadMode.SOLID) {
                return voidGrid ? roadState : (roadState.isAir() ? plotTopState : roadState);
            }

            boolean gapX = plotChunksX > 0 && relX >= plotBlocksX;
            boolean gapZ = plotChunksZ > 0 && relZ >= plotBlocksZ;
            int gapWidth = gapChunks * 16;
            int offsetX = relX - plotBlocksX;
            int offsetZ = relZ - plotBlocksZ;
            if (gapX && gapZ) {
                boolean edgeX = offsetX == 0 || offsetX == gapWidth - 1;
                boolean edgeZ = offsetZ == 0 || offsetZ == gapWidth - 1;
                BlockState state = edgeX && edgeZ ? roadEdgeState : roadState;
                return voidGrid ? state : (state.isAir() ? plotTopState : state);
            }
            int gapOffset = gapX ? offsetX : offsetZ;
            int alongRoad = gapX ? worldZ : worldX;
            if (gapOffset == 0 || gapOffset == gapWidth - 1) {
                return voidGrid ? roadEdgeState : (roadEdgeState.isAir() ? plotTopState : roadEdgeState);
            }
            if (gapWidth >= 4) {
                int roadCenter = gapWidth / 2;
                if ((gapOffset == roadCenter || gapOffset == roadCenter - 1)
                        && Math.floorMod(alongRoad + 2, 8) < 4) {
                    return voidGrid ? roadCenterState : (roadCenterState.isAir() ? plotTopState : roadCenterState);
                }
            }
            return voidGrid ? roadState : (roadState.isAir() ? plotTopState : roadState);
        }

        if (boundary && !boundaryState.isAir()) {
            return boundaryState;
        }

        return voidGrid ? platformState : plotTopState;
    }

    private static List<PersonalSpaceLayerParser.Layer> buildSafeLayers(String preset) {
        List<PersonalSpaceLayerParser.Layer> layers =
                PersonalSpaceLayerParser.parse(preset);

        if (!layers.isEmpty()) {
            return layers;
        }

        List<PersonalSpaceLayerParser.Layer> fallback = new ArrayList<>();
        fallback.add(new PersonalSpaceLayerParser.Layer(Blocks.BEDROCK.defaultBlockState(), 1));
        fallback.add(new PersonalSpaceLayerParser.Layer(Blocks.DIRT.defaultBlockState(), 3));
        fallback.add(new PersonalSpaceLayerParser.Layer(Blocks.GRASS_BLOCK.defaultBlockState(), 1));
        return fallback;
    }

    private static PersonalSpaceData.RoadMode parseRoadMode(String value) {
        try {
            return PersonalSpaceData.RoadMode.valueOf(value == null ? "SOLID" : value.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return PersonalSpaceData.RoadMode.SOLID;
        }
    }

    private static BlockState blockStateFromId(String blockId, BlockState fallback) {
        ResourceLocation id = ResourceLocation.tryParse(blockId);

        if (id == null) {
            return fallback;
        }

        return BuiltInRegistries.BLOCK
                .getOptional(id)
                .map(block -> block.defaultBlockState())
                .orElse(fallback);
    }
}