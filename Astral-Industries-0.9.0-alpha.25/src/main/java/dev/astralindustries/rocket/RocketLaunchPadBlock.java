package dev.astralindustries.rocket;

import dev.astralindustries.registry.Machines;
import dev.astralindustries.orbit.OrbitalStation;
import java.util.Optional;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class RocketLaunchPadBlock extends Block {
    private static final Map<Direction, BooleanProperty> JOINS = Map.of(
            Direction.NORTH, BlockStateProperties.NORTH, Direction.EAST, BlockStateProperties.EAST,
            Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST, BlockStateProperties.WEST);
    public static final int FUEL_COST = 4;
    public static final int NAVIGATION_FUEL_COST = 8;
    private static final int CLEARANCE_HEIGHT = 12;
    static final double DECK_HEIGHT = 0.5;

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return box(0, 0, 0, 16, 8, 16);
    }

    public RocketLaunchPadBlock(Properties properties) {
        super(properties);
        var state = stateDefinition.any();
        for (var join : JOINS.values()) state = state.setValue(join, false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = defaultBlockState();
        for (var side : JOINS.entrySet()) {
            state = state.setValue(side.getValue(), context.getLevel().getBlockState(
                    context.getClickedPos().relative(side.getKey())).is(this));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        var join = JOINS.get(direction);
        return join == null ? super.updateShape(state, level, ticks, pos, direction, neighborPos, neighbor, random)
                : state.setValue(join, neighbor.is(this));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        var rotated = state;
        for (var side : JOINS.entrySet()) {
            rotated = rotated.setValue(JOINS.get(rotation.rotate(side.getKey())), state.getValue(side.getValue()));
        }
        return rotated;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        var mirrored = state;
        for (var side : JOINS.entrySet()) {
            mirrored = mirrored.setValue(JOINS.get(mirror.mirror(side.getKey())), state.getValue(side.getValue()));
        }
        return mirrored;
    }

    @Override
    public InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        RocketProfile profile = RocketItem.profile(held);
        if (profile == null) return InteractionResult.PASS;
        if (profile.carriesCargo()) {
            if (FlightSite.at(level) != FlightSite.EARTH) return earthOnly(level, player);
            return deployRocket(held, level, pos, player);
        }
        if (FlightSite.at(level) == null) return earthOnly(level, player);
        if (player.isShiftKeyDown()) return bindDestination(held, level, pos, player);
        return deployRocket(held, level, pos, player);
    }

    InteractionResult bindDestination(ItemStack rocket, Level level, BlockPos pos, Player player) {
        RocketProfile profile = RocketItem.profile(rocket);
        if (profile == null || !profile.canBoard()) return InteractionResult.PASS;
        FlightSite origin = FlightSite.at(level);
        if (origin == null) return earthOnly(level, player);
        FlightSite chart = FlightSite.fromChart(player.getOffhandItem());
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (chart != null && !FlightSite.canFly(profile, origin, chart)) {
            return rejectTier(player, origin, chart);
        }
        if (chart != null && chart == origin) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_destination_same"));
            return InteractionResult.FAIL;
        }
        RocketItem.setDestination(rocket, chart != null
                ? encode(chart.dimension(), BlockPos.ZERO) : encode(level.dimension().identifier(), pos));
        player.getInventory().setChanged();
        if (chart != null) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_chart_destination",
                    Component.translatable("destination.astral_industries." + chart.dimension().getPath())));
        } else {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_destination_set",
                    pos.getX(), pos.getY(), pos.getZ()));
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    public static FlightSite destinationSite(ItemStack rocket) {
        return decode(RocketItem.destination(rocket))
                .map(dest -> FlightSite.byDimension(dest.dimension())).orElse(null);
    }

    static String chartRoute(FlightSite destination) {
        return encode(destination.dimension(), BlockPos.ZERO);
    }

    static boolean hasLinkedRoute(ItemStack rocket, Level level, BlockPos pad) {
        return decode(RocketItem.destination(rocket))
                .filter(dest -> FlightSite.byDimension(dest.dimension()) != null)
                .filter(dest -> !dest.dimension().equals(level.dimension().identifier()) || !dest.pos().equals(pad))
                .isPresent();
    }

    static TravelFuel routeFuel(ItemStack rocket, Level level) {
        FlightSite origin = FlightSite.at(level);
        return decode(RocketItem.destination(rocket))
                .map(dest -> FlightSite.byDimension(dest.dimension()))
                .filter(dest -> origin != null)
                .map(dest -> TravelFuel.between(origin, dest))
                .orElse(new TravelFuel(NAVIGATION_FUEL_COST, false));
    }

    private static InteractionResult rejectTier(Player player, FlightSite origin, FlightSite destination) {
        player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_tier_required",
                FlightSite.minimumTier(origin, destination)));
        return InteractionResult.FAIL;
    }

    static int plannedDepartureFuel(ServerLevel origin, FlightSite target, RocketProfile profile,
                                    String route, Player player) {
        FlightSite from = FlightSite.at(origin);
        int oneWay = FlightSite.departureFuel(from, target, false);
        int withModule = FlightSite.departureFuel(from, target, true);
        if (oneWay == withModule || target.isStation() || origin.dimension().identifier().equals(target.dimension())) {
            return oneWay;
        }
        ServerLevel destination = origin.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, target.dimension()));
        if (destination == null) return withModule;
        BlockPos requested = decode(route).orElseThrow().pos();
        BlockPos pad = surfacePad(destination, target, requested, player);
        return LandingApproach.deck(destination, pad, profile) == null ? withModule : oneWay;
    }

    private static BlockPos surfacePad(ServerLevel level, FlightSite site, BlockPos requested, Player player) {
        if (!requested.equals(BlockPos.ZERO)) return requested;
        BlockPos registered = registeredPad(player, site);
        return registered != null || site == FlightSite.EARTH ? registered : LandingApproach.legacyPad(level);
    }

    static FlightDestination resolveDestination(ItemStack rocket, String route, ServerLevel serverLevel,
                                                BlockPos origin, Player player) {
        Optional<Destination> parsed = decode(route);
        if (parsed.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_destination_invalid"));
            return null;
        }
        Destination destination = parsed.get();
        boolean crossDimension = !destination.dimension().equals(serverLevel.dimension().identifier());
        FlightSite from = FlightSite.at(serverLevel);
        FlightSite to = FlightSite.byDimension(destination.dimension());
        if (from == null || to == null) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_destination_dimension"));
            return null;
        }
        if (!FlightSite.canFly(RocketItem.profile(rocket), from, to)) {
            rejectTier(player, from, to);
            return null;
        }
        if (to == FlightSite.EVENTIDE && !dev.astralindustries.proxima.ProximaNarrativeData.get(serverLevel).eventideReady(player.getUUID())) {
            player.sendOverlayMessage(Component.translatable("screen.astral_industries.flight_map.eventide_authorization"));
            return null;
        }
        if (to == FlightSite.STATION && dev.astralindustries.orbit.EarthStationRegistry.readyLayout(serverLevel, player.getUUID()) == null) {
            player.sendOverlayMessage(Component.translatable("screen.astral_industries.flight_map.station_required"));
            return null;
        }
        if (to.surface() != null && !dev.astralindustries.orbit.PlanetaryStations.get(serverLevel).commissioned(to, player.getUUID())) {
            player.sendOverlayMessage(Component.translatable("screen.astral_industries.flight_map.station_required"));
            return null;
        }
        TravelFuel fuel = TravelFuel.between(from, to);
        if (!crossDimension && destination.pos().equals(origin)) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_destination_same"));
            return null;
        }
        if (!fuel.hasEnough(rocket)) {
            fuel.warn(player, true);
            return null;
        }

        TravelFuel departureFuel = new TravelFuel(FlightSite.departureFuel(from, to, false), fuel.cryogenic());
        if (!departureFuel.hasEnough(rocket)) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_proxima_reserve", departureFuel.cost()));
            return null;
        }

        ServerLevel destinationLevel = serverLevel;
        BlockPos destinationPos = destination.pos();
        RocketProfile profile = RocketItem.profile(rocket);
        if (crossDimension) {
            ResourceKey<Level> dimensionKey = ResourceKey.create(Registries.DIMENSION, destination.dimension());
            destinationLevel = serverLevel.getServer().getLevel(dimensionKey);
            if (destinationLevel == null) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_destination_missing"));
                return null;
            }
        }
        if (crossDimension && !(player instanceof ServerPlayer)) return null;
        LandingApproach eventideApproach = null;
        if (to == FlightSite.EVENTIDE) {
            BlockPos preferred = destinationPos.equals(BlockPos.ZERO) ? registeredPad(player, to) : destinationPos;
            eventideApproach = EventideQaLanding.prepare(destinationLevel, preferred, profile, null);
            if (eventideApproach == null) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_landing_unavailable"));
                return null;
            }
            destinationPos = eventideApproach.pos();
        } else if (!to.isStation()) {
            destinationPos = surfacePad(destinationLevel, to, destinationPos, player);
        } else if (destination.pos().equals(BlockPos.ZERO)) {
            destinationPos = registeredPad(player, to);
            if (destinationPos == null) {
                var layout = to == FlightSite.STATION
                        ? dev.astralindustries.orbit.EarthStationRegistry.readyLayout(destinationLevel, player.getUUID())
                        : dev.astralindustries.orbit.PlanetaryStations.get(destinationLevel)
                                .layoutFor(destinationLevel, player.getUUID(), dev.astralindustries.orbit.SurveyTarget.at(to.surface()));
                destinationPos = OrbitalStation.prepareDock(destinationLevel, to != FlightSite.STATION, deckSize(profile), layout);
            }
            if (to == FlightSite.STATION && destinationPos != null && player instanceof ServerPlayer pilot) {
                dev.astralindustries.orbit.EarthStationRegistry.get(destinationLevel).adopt(pilot.getUUID());
            }
        }
        LandingApproach approach = eventideApproach != null ? eventideApproach : LandingApproach.deck(destinationLevel, destinationPos, profile);
        if (approach == null && crossDimension && !to.isStation()) {
            approach = LandingApproach.surface(destinationLevel, destinationPos != null ? destinationPos : BlockPos.ZERO);
        }
        if (approach == null) {
            if (destinationPos != null && destinationLevel.getBlockState(destinationPos).is(Machines.ROCKET_LAUNCH_PAD.get())
                    && !hasLaunchDeck(destinationLevel, destinationPos, profile)) {
                warnDeckSize(player, profile, true);
                return null;
            }
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_landing_unavailable"));
            return null;
        }
        if (approach.module()) {
            TravelFuel reserve = new TravelFuel(FlightSite.departureFuel(from, to, true), fuel.cryogenic());
            if (!reserve.hasEnough(rocket)) {
                player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_module_reserve", reserve.cost()));
                return null;
            }
        }
        return new FlightDestination(destinationLevel, approach, fuel);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        FlightSite site = FlightSite.at(level);
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty() || site == null || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            var playerData = player.getPersistentData();
            var saved = playerData.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
            saved.putLong("astral_landing_" + site.dimension().getPath(), pos.asLong());
            playerData.put(Player.PERSISTED_NBT_TAG, saved);
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_pad_registered",
                    site.label(), pos.getX(), pos.getY(), pos.getZ()));
        }
        return InteractionResult.SUCCESS;
    }

    static BlockPos registeredPad(Player player, FlightSite site) {
        return player.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG)
                .getLong("astral_landing_" + site.dimension().getPath())
                .map(BlockPos::of).orElse(null);
    }

    static void prepareReturn(ItemStack rocket, ServerLevel from, BlockPos origin, boolean module, TravelFuel fuel) {
        fuel.spend(rocket);
        RocketItem.setDestination(rocket, encode(from.dimension().identifier(), module ? BlockPos.ZERO : origin));
    }


    private static InteractionResult earthOnly(Level level, Player player) {
        if (!level.isClientSide()) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_earth_only"));
        }
        return InteractionResult.FAIL;
    }

    private static InteractionResult deployRocket(ItemStack stack, Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel server) || player.isPassenger() || player.isSpectator()) {
            return InteractionResult.FAIL;
        }
        RocketProfile profile = RocketItem.profile(stack);
        if (!hasLaunchDeck(level, pos, profile)) {
            warnDeckSize(player, profile, false);
            return InteractionResult.FAIL;
        }
        int radius = deckSize(profile) / 2;
        if (!hasCrewedClearance(level, pos, profile)
                || !level.getEntitiesOfClass(BoardableRocketEntity.class, new AABB(pos).inflate(radius, 0, radius)
                        .expandTowards(0, BoardableRocketEntity.CARGO_FLIGHT_HEIGHT + 3, 0),
                        rocket -> pos.equals(rocket.cargoPad()) || rocket.blockPosition().getY() <= pos.getY() + 3).isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_launch_obstructed"));
            return InteractionResult.FAIL;
        }
        BoardableRocketEntity rocket = Machines.BOARDABLE_ROCKET.get().create(server, EntitySpawnReason.TRIGGERED);
        if (rocket == null) return InteractionResult.FAIL;
        rocket.setItem(stack.copyWithCount(1));
        rocket.setTarget(player.getUUID());
        rocket.setPos(pos.getX() + 0.5, pos.getY() + DECK_HEIGHT + 0.01, pos.getZ() + 0.5);
        rocket.setYRot(player.getYRot());
        if (!server.addFreshEntity(rocket)) return InteractionResult.FAIL;
        if (!player.getAbilities().instabuild) stack.shrink(1);
        player.getInventory().setChanged();
        player.sendOverlayMessage(Component.translatable(RocketItem.profile(rocket.getItem()).carriesCargo()
                ? "message.astral_industries.cargo_deployed"
                : "message.astral_industries.rocket_deployed"));
        return InteractionResult.SUCCESS_SERVER;
    }

    public static int deckSize(RocketProfile profile) {
        if (profile == null) return 1;
        return switch (profile) {
            case TIER_1, TIER_2 -> 3;
            case TIER_3, TIER_4 -> 5;
            case TIER_5 -> 7;
            case TIER_6, CARGO, INTERSTELLAR_CARGO, DEEP_SPACE_CARGO -> 1;
        };
    }

    static boolean hasLaunchDeck(Level level, BlockPos pos, RocketProfile profile) {
        int radius = deckSize(profile) / 2;
        for (BlockPos deck : BlockPos.betweenClosed(pos.offset(-radius, 0, -radius), pos.offset(radius, 0, radius))) {
            if (!level.hasChunkAt(deck) || !level.getWorldBorder().isWithinBounds(deck)
                    || !level.getBlockState(deck).is(Machines.ROCKET_LAUNCH_PAD.get())) return false;
        }
        return true;
    }

    static void warnDeckSize(Player player, RocketProfile profile, boolean arrival) {
        int side = deckSize(profile);
        player.sendOverlayMessage(Component.translatable("message.astral_industries.rocket_deck_"
                + (arrival ? "arrival_size" : "size"), side, side));
    }

    static boolean hasCrewedClearance(Level level, BlockPos pos, RocketProfile profile) {
        return hasCrewedClearance(level, pos, Math.max(deckSize(profile) * 2 + 1, CLEARANCE_HEIGHT), profile);
    }

    static boolean hasCrewedClearance(Level level, BlockPos pos, int height) {
        return hasCrewedClearance(level, pos, height, null);
    }

    static boolean hasCrewedClearance(Level level, BlockPos pos, int height, RocketProfile profile) {
        int radius = Math.max(1, deckSize(profile) / 2);
        for (BlockPos column : BlockPos.betweenClosed(pos.offset(-radius, 0, -radius), pos.offset(radius, 0, radius))) {
            if (!hasLaunchClearance(level, column, height)) return false;
        }
        return true;
    }

    public static boolean hasLaunchClearance(Level level, BlockPos pos) {
        return hasLaunchClearance(level, pos, CLEARANCE_HEIGHT);
    }

    private static boolean hasLaunchClearance(Level level, BlockPos pos, int height) {
        for (int y = 1; y <= height; y++) {
            BlockPos check = pos.above(y);
            if (level.isOutsideBuildHeight(check) || !level.getBlockState(check).isAir()) return false;
        }
        return true;
    }

    public static void emitLaunchEffect(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                14, 0.18, 0.08, 0.18, 0.025);
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                18, 0.35, 0.1, 0.35, 0.04);
    }

    static void emitArrivalEffect(ServerLevel level, BlockPos pos) {
        dev.astralindustries.registry.AstralSounds.play(level, pos, dev.astralindustries.registry.AstralSounds.TOUCHDOWN.get(), 0.6f);
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                16, 0.65, 0.12, 0.65, 0.055);
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                12, 0.35, 0.12, 0.35, 0.025);
    }

    private static String encode(Identifier dimension, BlockPos pos) {
        return dimension + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
    }

    private static Optional<Destination> decode(String encoded) {
        String[] parts = encoded.split("\\|", -1);
        if (parts.length != 4) return Optional.empty();
        Identifier dimension = Identifier.tryParse(parts[0]);
        if (dimension == null) return Optional.empty();
        try {
            return Optional.of(new Destination(dimension,
                    new BlockPos(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]))));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    record FlightDestination(ServerLevel level, LandingApproach approach, TravelFuel fuel) {}

    record TravelFuel(int cost, boolean cryogenic) {
        static TravelFuel between(FlightSite origin, FlightSite destination) {
            return new TravelFuel(FlightSite.fuelCost(origin, destination),
                    FlightSite.usesCryogenicFuel(origin, destination));
        }

        boolean hasEnough(ItemStack rocket) {
            return available(rocket) >= cost;
        }

        void spend(ItemStack rocket) {
            int remaining = available(rocket) - cost;
            if (cryogenic) RocketItem.setCryogenicFuel(rocket, remaining);
            else RocketItem.setFuelLevel(rocket, remaining);
        }

        void warn(Player player, boolean routed) {
            if (cryogenic) {
                player.sendSystemMessage(Component.translatable("message.astral_industries.rocket_cryogenic_low", cost));
            } else {
                player.sendOverlayMessage(Component.translatable(routed
                        ? "message.astral_industries.rocket_navigation_fuel_low"
                        : "message.astral_industries.rocket_launch_fuel_low", cost));
            }
        }

        private int available(ItemStack rocket) {
            return cryogenic ? RocketItem.cryogenicFuel(rocket) : RocketItem.fuelLevel(rocket);
        }
    }

    private record Destination(Identifier dimension, BlockPos pos) {}
}


