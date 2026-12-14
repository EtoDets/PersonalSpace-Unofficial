package me.eigenraven.personalspace.network;

import me.eigenraven.personalspace.api.cluster.PersonalSpaceClusterApi;
import me.eigenraven.personalspace.api.cluster.PersonalSpaceClusterResult;
import me.eigenraven.personalspace.api.cluster.PersonalSpaceCreationContext;
import me.eigenraven.personalspace.block.PortalBlock;
import me.eigenraven.personalspace.block.PortalBlockEntity;
import me.eigenraven.personalspace.compat.ftbteams.FTBTeamsCompat;
import me.eigenraven.personalspace.config.PSConfig;
import me.eigenraven.personalspace.data.PersonalSpaceData;
import me.eigenraven.personalspace.dimension.PSDimensions;
import me.eigenraven.personalspace.registry.PSBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import me.eigenraven.personalspace.PersonalSpace;

import java.util.Locale;
import java.util.Optional;

public class CreateDimensionPacket implements CustomPacketPayload {
    public static final Type<CreateDimensionPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PersonalSpace.MODID, "create_dimension")
    );

    public static final StreamCodec<FriendlyByteBuf, CreateDimensionPacket> STREAM_CODEC =
            StreamCodec.ofMember(CreateDimensionPacket::encode, CreateDimensionPacket::decode);
    private final PersonalSpaceData.WorldType type;
    private final int height;
    private final BlockPos sourcePortalPos;
    private final ResourceLocation sourceLevelId;

    private final long timeOfDay;
    private final int skyRed;
    private final int skyGreen;
    private final int skyBlue;

    private final String biomeName;

    private final boolean treesEnabled;
    private final boolean foliageEnabled;
    private final boolean weatherEnabled;
    private final boolean cloudsEnabled;

    private final String layersPreset;
    private final String platformBlock;
    private final int boundaryChunksX;
    private final int boundaryChunksZ;
    private final int gapChunks;

    private final String boundaryBlock;
    private final String roadBlock;
    private final String roadEdgeBlock;
    private final String roadCenterBlock;
    private final PersonalSpaceData.RoadMode roadMode;
    private final String centerMarkerBlock;

    private final boolean centerMarkerEnabled;
    private final boolean repeatingGridEnabled;

    public CreateDimensionPacket(
            PersonalSpaceData.WorldType type,
            int height,
            BlockPos sourcePortalPos,
            ResourceLocation sourceLevelId,
            long timeOfDay,
            int skyRed,
            int skyGreen,
            int skyBlue,
            String biomeName,
            boolean treesEnabled,
            boolean foliageEnabled,
            boolean weatherEnabled,
            boolean cloudsEnabled,
            String layersPreset,
            int boundaryChunksX,
            int boundaryChunksZ,
            int gapChunks,
            String boundaryBlock,
            String roadBlock,
            String centerMarkerBlock,
            boolean centerMarkerEnabled,
            boolean repeatingGridEnabled, String platformBlock
    ) {
        this(type, height, sourcePortalPos, sourceLevelId, timeOfDay, skyRed, skyGreen, skyBlue,
                biomeName, treesEnabled, foliageEnabled, weatherEnabled, cloudsEnabled,
                layersPreset, boundaryChunksX, boundaryChunksZ, gapChunks, boundaryBlock, roadBlock,
                roadBlock, roadBlock, PersonalSpaceData.RoadMode.SOLID, centerMarkerBlock,
                centerMarkerEnabled, repeatingGridEnabled, "minecraft:smooth_stone");
    }

    public CreateDimensionPacket(
             PersonalSpaceData.WorldType type, int height, BlockPos sourcePortalPos, ResourceLocation sourceLevelId,
             long timeOfDay, int skyRed, int skyGreen, int skyBlue, String biomeName,
             boolean treesEnabled, boolean foliageEnabled, boolean weatherEnabled, boolean cloudsEnabled,
             String layersPreset, int boundaryChunksX, int boundaryChunksZ, int gapChunks,
             String boundaryBlock, String roadBlock, String roadEdgeBlock, String roadCenterBlock,
             PersonalSpaceData.RoadMode roadMode, String centerMarkerBlock, boolean centerMarkerEnabled,
             boolean repeatingGridEnabled, String platformBlock
    ) {
        this.type = type;
        this.height = height;
        this.sourcePortalPos = sourcePortalPos;
        this.sourceLevelId = sourceLevelId;

        this.timeOfDay = timeOfDay;
        this.skyRed = skyRed;
        this.skyGreen = skyGreen;
        this.skyBlue = skyBlue;

        this.biomeName = biomeName;

        this.treesEnabled = treesEnabled;
        this.foliageEnabled = foliageEnabled;
        this.weatherEnabled = weatherEnabled;
        this.cloudsEnabled = cloudsEnabled;

        this.layersPreset = layersPreset;
        this.boundaryChunksX = boundaryChunksX;
        this.boundaryChunksZ = boundaryChunksZ;
        this.gapChunks = gapChunks;

        this.boundaryBlock = boundaryBlock;
        this.roadBlock = roadBlock;
        this.roadEdgeBlock = roadEdgeBlock;
        this.roadCenterBlock = roadCenterBlock;
        this.roadMode = roadMode;
        this.centerMarkerBlock = centerMarkerBlock;

        this.centerMarkerEnabled = centerMarkerEnabled;
        this.repeatingGridEnabled = repeatingGridEnabled;
        this.platformBlock = platformBlock;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(type);
        buf.writeInt(height);
        buf.writeBlockPos(sourcePortalPos);

        buf.writeBoolean(sourceLevelId != null);

        if (sourceLevelId != null) {
            buf.writeResourceLocation(sourceLevelId);
        }

        buf.writeLong(timeOfDay);
        buf.writeInt(skyRed);
        buf.writeInt(skyGreen);
        buf.writeInt(skyBlue);

        buf.writeUtf(biomeName);

        buf.writeBoolean(treesEnabled);
        buf.writeBoolean(foliageEnabled);
        buf.writeBoolean(weatherEnabled);
        buf.writeBoolean(cloudsEnabled);

        buf.writeUtf(layersPreset);

        buf.writeInt(boundaryChunksX);
        buf.writeInt(boundaryChunksZ);
        buf.writeInt(gapChunks);

        buf.writeUtf(boundaryBlock);
        buf.writeUtf(roadBlock);
        buf.writeUtf(roadEdgeBlock);
        buf.writeUtf(roadCenterBlock);
        buf.writeEnum(roadMode == null ? PersonalSpaceData.RoadMode.SOLID : roadMode);
        buf.writeUtf(centerMarkerBlock);

        buf.writeBoolean(centerMarkerEnabled);
        buf.writeBoolean(repeatingGridEnabled);
        buf.writeUtf(platformBlock == null ? "minecraft:smooth_stone" : platformBlock);
    }

    public static CreateDimensionPacket decode(FriendlyByteBuf buf) {
        PersonalSpaceData.WorldType type = buf.readEnum(PersonalSpaceData.WorldType.class);
        int height = buf.readInt();
        BlockPos sourcePortalPos = buf.readBlockPos();

        ResourceLocation sourceLevelId = null;

        if (buf.readBoolean()) {
            sourceLevelId = buf.readResourceLocation();
        }

        return new CreateDimensionPacket(
                type,
                height,
                sourcePortalPos,
                sourceLevelId,

                buf.readLong(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),

                buf.readUtf(),

                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),

                buf.readUtf(),

                buf.readInt(),
                buf.readInt(),
                buf.readInt(),

                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readEnum(PersonalSpaceData.RoadMode.class),
                buf.readUtf(),

                buf.readBoolean(),
                buf.readBoolean(),
                 buf.readUtf()
         );
     }

     @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handleServerSide(ServerPlayer player) {
        handleOnServer(this, player);
    }

    private static void handleOnServer(CreateDimensionPacket msg, ServerPlayer player) {
        MinecraftServer server = player.getServer();

        if (server == null) {
            return;
        }

        if (!isValidChunkValue(msg.boundaryChunksX)
                || !isValidChunkValue(msg.boundaryChunksZ)
                || !isValidChunkValue(msg.gapChunks)) {
            player.sendSystemMessage(Component.literal("Boundary and gap values must be from 0 to 16."));
            return;
        }

        PersonalSpaceData.WorldType safeType = msg.type == null
                ? PersonalSpaceData.WorldType.VOID
                : msg.type;
        int safeHeight = net.minecraft.util.Mth.clamp(msg.height, 1, 240);

        long safeTimeOfDay = Math.max(0L, Math.min(24000L, msg.timeOfDay));

        int safeSkyRed = net.minecraft.util.Mth.clamp(msg.skyRed, 0, 255);
        int safeSkyGreen = net.minecraft.util.Mth.clamp(msg.skyGreen, 0, 255);
        int safeSkyBlue = net.minecraft.util.Mth.clamp(msg.skyBlue, 0, 255);

        String safeBiomeName = sanitizeBiomeId(
                server,
                msg.biomeName,
                "minecraft:plains"
        );

        String safeLayersPreset = sanitizeLayersPreset(
                msg.layersPreset,
                "minecraft:bedrock,1;minecraft:dirt,127;minecraft:grass_block,1"
        );

        int safeBoundaryChunksX = net.minecraft.util.Mth.clamp(
                msg.boundaryChunksX,
                0,
                16
        );

        int safeBoundaryChunksZ = net.minecraft.util.Mth.clamp(
                msg.boundaryChunksZ,
                0,
                16
        );

        int safeGapChunks = net.minecraft.util.Mth.clamp(
                msg.gapChunks,
                0,
                16
        );

        String safeBoundaryBlock = sanitizeBlockId(
                msg.boundaryBlock,
                "minecraft:white_concrete"
        );

        String safeRoadBlock = sanitizeBlockId(
                msg.roadBlock,
                "minecraft:cobbled_deepslate"
        );

        String safeRoadEdgeBlock = sanitizeBlockId(msg.roadEdgeBlock, safeRoadBlock);
        String safeRoadCenterBlock = sanitizeBlockId(msg.roadCenterBlock, safeRoadBlock);
        PersonalSpaceData.RoadMode safeRoadMode = msg.roadMode == null
                ? PersonalSpaceData.RoadMode.SOLID : msg.roadMode;

        String safeCenterMarkerBlock = sanitizeBlockId(
                msg.centerMarkerBlock,
                "minecraft:white_concrete"
        );

        ServerLevel sourceLevel = getSourceLevel(msg, player);

        if (sourceLevel == null) {
            player.sendSystemMessage(Component.literal("Source dimension was not found."));
            return;
        }

        BlockEntity sourceBlockEntity = sourceLevel.getBlockEntity(msg.sourcePortalPos);

        if (!(sourceBlockEntity instanceof PortalBlockEntity sourcePortal)) {
            player.sendSystemMessage(Component.literal("Personal Space portal was not found."));
            return;
        }

        if (sourcePortal.isActive() && sourcePortal.getTargetLevel() != null) {
            sourcePortal.teleport(player);
            return;
        }

        ResourceKey<Level> newLevelKey;

        Optional<String> teamDimensionName = FTBTeamsCompat.getTeamDimensionName(player);

        if (teamDimensionName.isPresent()) {
            newLevelKey = PSDimensions.key(teamDimensionName.get());

            if (PSDimensions.levelExists(server, newLevelKey)) {
                player.sendSystemMessage(Component.translatable(
                        "message.personalspace.team_dimension_exists"
                ));

                PersonalSpace.LOGGER.info(
                        "Blocked duplicate Personal Space team dimension creation for {}: {}",
                        player.getGameProfile().getName(),
                        newLevelKey.location()
                );

                return;
            }
        } else {
            int maxPersonalDimensions = PSConfig.SERVER.maxPersonalDimensionsPerPlayer.get();
            int existingPersonalDimensions = countExistingPersonalDimensions(
                    server,
                    player.getGameProfile().getName()
            );

            if (maxPersonalDimensions > 0 && existingPersonalDimensions >= maxPersonalDimensions) {
                player.sendSystemMessage(Component.translatable(
                        "message.personalspace.player_dimension_limit",
                        maxPersonalDimensions
                ));

                PersonalSpace.LOGGER.info(
                        "Blocked Personal Space dimension creation for {}: limit {} reached",
                        player.getGameProfile().getName(),
                        maxPersonalDimensions
                );

                return;
            }

            newLevelKey = nextPersonalDimensionKey(
                    server,
                    player.getGameProfile().getName()
            );
        }

        PersonalSpaceData data = new PersonalSpaceData();

        data.setType(safeType);
        data.setGroundLevel(safeHeight);

        data.setReturnLevel(sourceLevel.dimension().location().toString());
        data.setReturnPos(msg.sourcePortalPos);

        data.setTimeOfDay(safeTimeOfDay);
        data.setSkyColor(safeSkyRed, safeSkyGreen, safeSkyBlue);

        data.setBiomeName(safeBiomeName);

        data.setTreesEnabled(msg.treesEnabled);
        data.setFoliageEnabled(msg.foliageEnabled);
        data.setWeatherEnabled(msg.weatherEnabled);
        data.setCloudsEnabled(msg.cloudsEnabled);

        data.setLayersPreset(safeLayersPreset);
        data.setPlatformBlock(sanitizeBlockId(msg.platformBlock, "minecraft:smooth_stone"));
        data.setLayeredFlatGeneration(true);

        data.setBoundaryChunksX(safeBoundaryChunksX);
        data.setBoundaryChunksZ(safeBoundaryChunksZ);
        data.setGapChunks(safeGapChunks);

        data.setBoundaryBlock(safeBoundaryBlock);
        data.setRoadBlock(safeRoadBlock);
        data.setRoadEdgeBlock(safeRoadEdgeBlock);
        data.setRoadCenterBlock(safeRoadCenterBlock);
        data.setRoadMode(safeRoadMode);
        data.setCenterMarkerBlock(safeCenterMarkerBlock);

        data.setCenterMarkerEnabled(msg.centerMarkerEnabled);
        data.setRepeatingGridEnabled(msg.repeatingGridEnabled);

        if (teamDimensionName.isPresent()) {
            String compactTeamId = teamDimensionName.get().substring("team_".length());
            data.setProtectionOwnerTeam(compactTeamId);
        } else {
            data.setProtectionOwnerPlayer(
                    player.getUUID(),
                    player.getGameProfile().getName(),
                    FTBTeamsCompat.getTeamId(player).orElse(null)
            );
        }

        BlockPos innerPortalPos = new BlockPos(
                7,
                data.getGroundLevel() + 1,
                7
        );

        if (data.isRepeatingGridEnabled()) {
            int plotBlocksX = Math.max(1, data.getBoundaryChunksX()) * 16;
            int plotBlocksZ = Math.max(1, data.getBoundaryChunksZ()) * 16;

            data.setRepeatingGridOrigin(
                    Math.floorDiv(innerPortalPos.getX() - plotBlocksX / 2, 16) * 16,
                    Math.floorDiv(innerPortalPos.getZ() - plotBlocksZ / 2, 16) * 16
            );
        }

        ServerLevel newLevel = PSDimensions.createPersonalDimension(
                server,
                newLevelKey,
                data
        );

        newLevel.setDayTime(data.getTimeOfDay());

        if (!data.isWeatherEnabled()) {
            newLevel.setWeatherParameters(
                    6000,
                    0,
                    false,
                    false
            );
        }

        PSDimensions.prepareSpawnArea(
                newLevel,
                data.getType(),
                data.getGroundLevel(),
                innerPortalPos
        );

        BlockState portalState = PSBlocks.PERSONAL_PORTAL.get()
                .defaultBlockState()
                .setValue(PortalBlock.RETURN_PORTAL, true);

        newLevel.setBlock(innerPortalPos, portalState, 3);

        PortalBlockEntity innerPortal = getOrCreatePortalBlockEntity(
                newLevel,
                innerPortalPos,
                portalState
        );

        ResourceLocation returnLocation = ResourceLocation.tryParse(data.getReturnLevel());

        if (returnLocation == null) {
            player.sendSystemMessage(Component.literal(
                    "Invalid return dimension: " + data.getReturnLevel()
            ));
            return;
        }

        ResourceKey<Level> returnKey = ResourceKey.create(
                Registries.DIMENSION,
                returnLocation
        );

        String targetDisplayName = FTBTeamsCompat.getTeamDisplayName(player)
                .map(name -> "team:" + name)
                .orElse("player:" + player.getGameProfile().getName());

        FTBTeamsCompat.getTeamDisplayName(player).ifPresent(teamName ->
                PSDimensions.writeTeamInfoFile(server, newLevelKey, teamName)
        );

        PersonalSpace.LOGGER.info(
                "Personal Space target display name for {} is '{}'",
                player.getGameProfile().getName(),
                targetDisplayName
        );

        innerPortal.setReturnPortal(true);
        innerPortal.setTarget(returnKey, data.getReturnPos(), targetDisplayName);

        sourcePortal.setReturnPortal(false);
        sourcePortal.setTarget(newLevelKey, innerPortalPos, targetDisplayName);

        float destinationYaw = player.getYRot();
        float destinationPitch = player.getXRot();

        Runnable localContinuation = () -> completeCreationTeleport(
                server,
                player.getUUID(),
                newLevelKey,
                innerPortalPos,
                destinationYaw,
                destinationPitch
        );

        PersonalSpaceClusterResult clusterResult =
                PersonalSpaceClusterApi.handleCreated(
                        new PersonalSpaceCreationContext(
                                server,
                                player,
                                newLevelKey,
                                newLevel,
                                innerPortalPos,
                                destinationYaw,
                                destinationPitch,
                                localContinuation
                        )
                );

        if (clusterResult == PersonalSpaceClusterResult.HANDLED) {
            return;
        }

        localContinuation.run();
    }

    private static void completeCreationTeleport(
            MinecraftServer server,
            java.util.UUID playerUuid,
            ResourceKey<Level> dimension,
            BlockPos destination,
            float yaw,
            float pitch
    ) {
        ServerPlayer player = server.getPlayerList().getPlayer(playerUuid);
        if (player == null) {
            return;
        }

        ServerLevel targetLevel = server.getLevel(dimension);
        if (targetLevel == null) {
            targetLevel = PersonalSpaceClusterApi.loadDimension(server, dimension);
        }
        if (targetLevel == null) {
            player.sendSystemMessage(Component.translatable(
                    "message.personalspace.target_dimension_not_found",
                    dimension.location()
            ));
            return;
        }

        player.teleportTo(
                targetLevel,
                destination.getX() + 0.5D,
                destination.getY() + 1.0D,
                destination.getZ() + 0.5D,
                yaw,
                pitch
        );

        PersonalSpaceSettingsSync.syncTo(player, targetLevel);
    }

    private static boolean isValidChunkValue(int value) {
        return value >= 0 && value <= 16;
    }


    private static String sanitizeBiomeId(
            MinecraftServer server,
            String rawId,
            String fallbackId
    ) {
        ResourceLocation id = ResourceLocation.tryParse(cleanId(rawId));

        if (id == null) {
            return fallbackId;
        }

        if (!server.registryAccess()
                .registryOrThrow(Registries.BIOME)
                .containsKey(id)) {
            return fallbackId;
        }

        return id.toString();
    }

    private static String sanitizeBlockId(
            String rawId,
            String fallbackId
    ) {
        ResourceLocation id = ResourceLocation.tryParse(cleanId(rawId));

        if (id == null) {
            return fallbackId;
        }

        if (!isAllowedPersonalSpaceBlock(id)) {
            return fallbackId;
        }

        return id.toString();
    }

    public static boolean isAllowedPersonalSpaceBlock(ResourceLocation id) {
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            return false;
        }

        if (id.equals(ResourceLocation.withDefaultNamespace("air"))) {
            return true;
        }

        String namespace = id.getNamespace();
        String path = id.getPath();
        if (!namespace.equals("minecraft")) {
            return false;
        }

        if (isForbiddenMaterialBlockName(path)
                || isExcludedPickerBlock(path)
                || isForbiddenBlockName(path)) {
            return false;
        }

        var block = BuiltInRegistries.BLOCK.get(id);
        var state = block.defaultBlockState();

        if (state.isAir()) {
            return false;
        }

        if (!state.getFluidState().isEmpty() || state.hasBlockEntity()) {
            return false;
        }

        return isAllowedVanillaBuildingBlock(path);
    }


    private static boolean isExcludedPickerBlock(String path) {
        return path.contains("concrete")
                || path.contains("concrete_powder")
                || path.contains("glass")
                || path.contains("glazed_terracotta")
                || path.contains("brick")
                || path.contains("basalt")
                || path.contains("gravel")
                || path.contains("sand")
                || path.contains("sandstone")
                || path.contains("dripstone")
                || path.contains("granite")
                || path.contains("andesite")
                || path.contains("diorite")
                || path.contains("blackstone")
                || path.contains("coarse_dirt")
                || path.contains("podzol")
                || path.contains("mycelium")
                || path.contains("moss")
                || path.contains("mud")
                || path.contains("purpur")
                || path.contains("tuff");
    }

    private static boolean isForbiddenBlockName(String path) {
        return path.contains("log")
                || path.contains("wood")
                || path.contains("stem")
                || path.contains("hyphae")
                || path.contains("planks")
                || path.contains("leaves")
                || path.contains("sapling")
                || path.contains("root")
                || path.contains("mushroom")
                || path.contains("fungus")
                || path.contains("wart")
                || path.contains("azalea")
                || path.contains("bamboo")
                || path.contains("cactus")
                || path.contains("sugar_cane")
                || path.contains("kelp")
                || path.contains("coral")
                || path.contains("prismarine")
                || path.contains("flower")
                || path.contains("tulip")
                || path.contains("rose")
                || path.contains("orchid")
                || path.contains("allium")
                || path.contains("daisy")
                || path.contains("torchflower")
                || path.contains("pitcher")
                || path.contains("crop")
                || path.contains("wheat")
                || path.contains("carrot")
                || path.contains("potato")
                || path.contains("beetroot")
                || path.contains("melon")
                || path.contains("pumpkin")
                || path.contains("ore")
                || path.contains("raw_")
                || path.contains("diamond")
                || path.contains("emerald")
                || path.contains("gold")
                || path.contains("iron")
                || path.contains("copper")
                || path.contains("coal")
                || path.contains("lapis")
                || path.contains("redstone")
                || path.contains("quartz")
                || path.contains("netherite")
                || path.contains("ancient_debris")
                || path.contains("amethyst")
                || path.contains("beacon")
                || path.contains("barrier")
                || path.contains("bedrock")
                || path.contains("command")
                || path.contains("structure")
                || path.contains("jigsaw")
                || path.contains("spawner")
                || path.contains("chest")
                || path.contains("barrel")
                || path.contains("shulker")
                || path.contains("furnace")
                || path.contains("blast_furnace")
                || path.contains("smoker")
                || path.contains("hopper")
                || path.contains("dispenser")
                || path.contains("dropper")
                || path.contains("piston")
                || path.contains("observer")
                || path.contains("comparator")
                || path.contains("repeater")
                || path.contains("daylight_detector")
                || path.contains("enchanting")
                || path.contains("anvil")
                || path.contains("grindstone")
                || path.contains("smithing")
                || path.contains("brewing")
                || path.contains("cauldron")
                || path.contains("bell")
                || path.contains("lectern")
                || path.contains("portal")
                || path.contains("end_gateway")
                || path.contains("end_portal")
                || path.contains("dragon_egg")
                || path.contains("water")
                || path.contains("lava")
                || path.contains("ice")
                || path.contains("snow")
                || path.contains("powder_snow")
                || path.contains("fire")
                || path.contains("candle")
                || path.contains("torch")
                || path.contains("lantern")
                || path.contains("sea_lantern")
                || path.contains("glowstone")
                || path.contains("soul")
                || path.contains("skull")
                || path.contains("end_stone")
                || path.contains("endstone")
                || path.contains("wool")
                || path.contains("netherrack")
                || path.contains("nether_brick")
                || path.contains("netherbrick")
                || path.contains("nether_bricks")
                || path.contains("head");
    }

    private static boolean isForbiddenMaterialBlockName(String path) {
        return path.contains("quartz")
                || path.contains("iron")
                || path.contains("gold")
                || path.contains("copper")
                || path.contains("diamond")
                || path.contains("emerald")
                || path.contains("lapis")
                || path.contains("redstone")
                || path.contains("coal")
                || path.contains("netherite")
                || path.contains("ancient_debris")
                || path.contains("amethyst")
                || path.contains("raw_")
                || path.contains("ore")
                || path.contains("metal")
                || path.contains("steel")
                || path.contains("bronze")
                || path.contains("tin")
                || path.contains("lead")
                || path.contains("silver")
                || path.contains("nickel")
                || path.contains("uranium")
                || path.contains("osmium")
                || path.contains("aluminum")
                || path.contains("aluminium");
    }


    private static boolean isAllowedVanillaBuildingBlock(String path) {
        return path.equals("stone")
                || path.equals("smooth_stone")
                || path.equals("cobblestone")
                || path.equals("mossy_cobblestone")
                || path.equals("stone_bricks")
                || path.equals("mossy_stone_bricks")
                || path.equals("cracked_stone_bricks")
                || path.equals("chiseled_stone_bricks")

                || path.equals("granite")
                || path.equals("polished_granite")
                || path.equals("diorite")
                || path.equals("polished_diorite")
                || path.equals("andesite")
                || path.equals("polished_andesite")

                || path.equals("deepslate")
                || path.equals("cobbled_deepslate")
                || path.equals("polished_deepslate")
                || path.equals("deepslate_bricks")
                || path.equals("cracked_deepslate_bricks")
                || path.equals("deepslate_tiles")
                || path.equals("cracked_deepslate_tiles")
                || path.equals("chiseled_deepslate")

                || path.equals("tuff")
                || path.equals("calcite")
                || path.equals("dripstone_block")

                || path.equals("basalt")
                || path.equals("smooth_basalt")
                || path.equals("polished_basalt")
                || path.equals("blackstone")
                || path.equals("polished_blackstone")
                || path.equals("polished_blackstone_bricks")
                || path.equals("cracked_polished_blackstone_bricks")
                || path.equals("chiseled_polished_blackstone")
                || path.equals("purpur_block")
                || path.equals("purpur_pillar")
                || path.equals("sandstone")
                || path.equals("smooth_sandstone")
                || path.equals("cut_sandstone")
                || path.equals("chiseled_sandstone")
                || path.equals("red_sandstone")
                || path.equals("smooth_red_sandstone")
                || path.equals("cut_red_sandstone")
                || path.equals("chiseled_red_sandstone")

                || path.equals("bricks")
                || path.equals("mud_bricks")
                || path.equals("packed_mud")

                || path.equals("dirt")
                || path.equals("coarse_dirt")
                || path.equals("rooted_dirt")
                || path.equals("grass_block")
                || path.equals("podzol")
                || path.equals("mycelium")
                || path.equals("mud")
                || path.equals("clay")
                || path.equals("gravel")
                || path.equals("sand")
                || path.equals("red_sand")

                || path.equals("glass")
                || path.equals("tinted_glass")
                || path.endsWith("_stained_glass")

                || path.equals("terracotta")
                || path.endsWith("_terracotta")
                || path.endsWith("_glazed_terracotta")

                || path.equals("white_concrete")
                || path.equals("orange_concrete")
                || path.equals("magenta_concrete")
                || path.equals("light_blue_concrete")
                || path.equals("yellow_concrete")
                || path.equals("lime_concrete")
                || path.equals("pink_concrete")
                || path.equals("gray_concrete")
                || path.equals("light_gray_concrete")
                || path.equals("cyan_concrete")
                || path.equals("purple_concrete")
                || path.equals("blue_concrete")
                || path.equals("brown_concrete")
                || path.equals("green_concrete")
                || path.equals("red_concrete")
                || path.equals("black_concrete")

                || path.equals("white_concrete_powder")
                || path.equals("orange_concrete_powder")
                || path.equals("magenta_concrete_powder")
                || path.equals("light_blue_concrete_powder")
                || path.equals("yellow_concrete_powder")
                || path.equals("lime_concrete_powder")
                || path.equals("pink_concrete_powder")
                || path.equals("gray_concrete_powder")
                || path.equals("light_gray_concrete_powder")
                || path.equals("cyan_concrete_powder")
                || path.equals("purple_concrete_powder")
                || path.equals("blue_concrete_powder")
                || path.equals("brown_concrete_powder")
                || path.equals("green_concrete_powder")
                || path.equals("red_concrete_powder")
                || path.equals("black_concrete_powder");
    }

    private static String sanitizeLayersPreset(
            String rawPreset,
            String fallbackPreset
    ) {
        if (rawPreset == null || rawPreset.isBlank()) {
            return fallbackPreset;
        }

        StringBuilder sanitized = new StringBuilder();
        String[] layers = rawPreset.split(";");

        for (String layer : layers) {
            String[] parts = layer.split(",");

            if (parts.length != 2) {
                return fallbackPreset;
            }

            ResourceLocation requestedBlock = ResourceLocation.tryParse(cleanId(parts[0]));
            String blockId = requestedBlock != null
                    && requestedBlock.equals(ResourceLocation.fromNamespaceAndPath("minecraft", "bedrock"))
                    ? requestedBlock.toString()
                    : sanitizeBlockId(parts[0], null);

            if (blockId == null) {
                return fallbackPreset;
            }

            int count;

            try {
                count = Integer.parseInt(parts[1].trim());
            } catch (NumberFormatException ignored) {
                return fallbackPreset;
            }

            count = net.minecraft.util.Mth.clamp(count, 1, 256);

            if (!sanitized.isEmpty()) {
                sanitized.append(";");
            }

            sanitized.append(blockId).append(",").append(count);
        }

        if (sanitized.isEmpty()) {
            return fallbackPreset;
        }

        return sanitized.toString();
    }

    private static String cleanId(String rawId) {
        if (rawId == null) {
            return "";
        }

        return rawId.trim().toLowerCase(Locale.ROOT);
    }



    private static ResourceKey<Level> nextPersonalDimensionKey(
            MinecraftServer server,
            String playerName
    ) {
        String safeName = PSDimensions.sanitizeDimensionName(playerName);

        if (safeName.isBlank()) {
            return PSDimensions.randomPersonalKey();
        }

        ResourceKey<Level> baseKey = PSDimensions.key("ps_" + safeName);

        if (!PSDimensions.levelExists(server, baseKey)) {
            return baseKey;
        }

        for (int index = 2; index < 10_000; index++) {
            ResourceKey<Level> candidate = PSDimensions.key("ps_" + safeName + "_" + index);

            if (!PSDimensions.levelExists(server, candidate)) {
                return candidate;
            }
        }

        return PSDimensions.randomPersonalKey();
    }

    private static int countExistingPersonalDimensions(
            MinecraftServer server,
            String playerName
    ) {
        String safeName = PSDimensions.sanitizeDimensionName(playerName);

        if (safeName.isBlank()) {
            return 0;
        }

        int count = 0;

        ResourceKey<Level> baseKey = PSDimensions.key("ps_" + safeName);

        if (PSDimensions.levelExists(server, baseKey)) {
            count++;
        }

        for (int index = 2; index < 10_000; index++) {
            ResourceKey<Level> candidate = PSDimensions.key("ps_" + safeName + "_" + index);

            if (PSDimensions.levelExists(server, candidate)) {
                count++;
                continue;
            }

            break;
        }

        return count;
    }

    private static boolean isTeamDimensionKey(ResourceKey<Level> levelKey) {
        if (levelKey == null) {
            return false;
        }

        String path = levelKey.location().getPath();

        if (path.startsWith(PSDimensions.PERSONAL_SPACE_DIMENSION_FOLDER + "/")) {
            path = path.substring((PSDimensions.PERSONAL_SPACE_DIMENSION_FOLDER + "/").length());
        }

        return path.startsWith("team_");
    }

    private static ServerLevel getSourceLevel(
            CreateDimensionPacket msg,
            ServerPlayer player
    ) {
        MinecraftServer server = player.getServer();

        if (server == null) {
            return null;
        }

        ResourceLocation sourceId = msg.sourceLevelId;

        if (sourceId == null) {
            sourceId = player.level().dimension().location();
        }

        ResourceKey<Level> sourceKey = ResourceKey.create(
                Registries.DIMENSION,
                sourceId
        );

        ServerLevel sourceLevel = server.getLevel(sourceKey);

        if (sourceLevel != null) {
            return sourceLevel;
        }

        if (player.level() instanceof ServerLevel currentLevel) {
            return currentLevel;
        }

        return null;
    }

    private static PortalBlockEntity getOrCreatePortalBlockEntity(
            ServerLevel level,
            BlockPos pos,
            BlockState state
    ) {
        BlockEntity existing = level.getBlockEntity(pos);

        if (existing instanceof PortalBlockEntity portal) {
            return portal;
        }

        PortalBlockEntity portal = new PortalBlockEntity(pos, state);
        level.setBlockEntity(portal);

        return portal;
    }
}