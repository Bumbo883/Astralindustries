package dev.astralindustries.industrial;

import java.util.ArrayDeque;
import dev.astralindustries.rocket.LaunchFuelModuleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public final class FluidPipeBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING; public static final net.minecraft.world.level.block.state.properties.IntegerProperty FLOW=net.minecraft.world.level.block.state.properties.IntegerProperty.create("flow_type",0,6);
    public static final int MAX_PIPES = 64;
    private static final int TRANSFER_INTERVAL = 5;
    private static final int TRANSFER_AMOUNT = PropellantFluids.MILLIBUCKETS_PER_FUEL_ITEM;
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 5, 5, 16, 11, 11),
            Block.box(5, 0, 5, 11, 16, 11),
            Block.box(5, 5, 0, 11, 11, 16));

    public FluidPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(ConduitVisual.defaults(stateDefinition.any()).setValue(FACING, Direction.NORTH).setValue(FLOW,0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING,FLOW); ConduitVisual.register(builder);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction preferred = context.getNearestLookingDirection();
        if (context.getPlayer() != null && !context.getPlayer().isShiftKeyDown()) {
            if (context.getLevel() instanceof ServerLevel server) {
                preferred = placementOutput(server, context.getClickedPos(), preferred, context.getClickedFace());
            } else {
                preferred = predictPlacementOutput(context.getLevel(), context.getClickedPos(), preferred, context.getClickedFace());
            }
        }
        return ConduitVisual.connect(defaultBlockState().setValue(FACING, preferred),context.getLevel(),context.getClickedPos(),true);
    }

    /** Select only an unambiguous continuation; crouch-placement retains explicit manual direction. */
    Direction placementOutput(ServerLevel level, BlockPos pos, Direction preferred, Direction clickedFace) {
        var inputs = java.util.EnumSet.noneOf(Direction.class);
        var outputs = java.util.EnumSet.noneOf(Direction.class);
        for (Direction face : Direction.values()) {
            BlockPos adjacent = pos.relative(face);
            if (!level.hasChunkAt(adjacent)) continue;
            BlockState neighbor = level.getBlockState(adjacent);
            if (neighbor.is(this)) {
                if (neighbor.getValue(FACING) == face.getOpposite() || dangling(level, adjacent, neighbor)) inputs.add(face);
                else if (safePath(level, adjacent, pos)) outputs.add(face);
            } else if (face != clickedFace.getOpposite()
                    && level.getCapability(Capabilities.Fluid.BLOCK, adjacent, face.getOpposite()) != null) {
                outputs.add(face);
            }
        }
        if (outputs.size() == 1) return outputs.iterator().next();
        if (outputs.contains(preferred)) return preferred;
        if (!inputs.contains(preferred)) return preferred;
        if (inputs.size() == 1) return inputs.iterator().next().getOpposite();
        return clickedFace;
    }

    /** Predict only known fluid endpoints and visible pipe directions; unknown modded capabilities remain server authoritative. */
    Direction predictPlacementOutput(Level level, BlockPos pos, Direction preferred, Direction clickedFace) {
        var inputs = java.util.EnumSet.noneOf(Direction.class);
        var outputs = java.util.EnumSet.noneOf(Direction.class);
        for (Direction face : Direction.values()) {
            BlockPos adjacent = pos.relative(face);
            if (!level.hasChunkAt(adjacent)) return preferred;
            BlockState neighbor = level.getBlockState(adjacent);
            if (neighbor.is(this)) {
                Direction out = neighbor.getValue(FACING);
                if (out == face.getOpposite()) {
                    inputs.add(face);
                    continue;
                }
                BlockPos end = adjacent.relative(out);
                if (!level.hasChunkAt(end)) return preferred;
                BlockState endState = level.getBlockState(end);
                if (!endState.is(this) && !knownFluidEndpoint(level, end, endState, out.getOpposite())) {
                    if (endState.hasBlockEntity()) return preferred;
                    inputs.add(face);
                } else if (safePath(level, adjacent, pos)) outputs.add(face);
            } else if (face != clickedFace.getOpposite()) {
                if (knownFluidEndpoint(level, adjacent, neighbor, face.getOpposite())) outputs.add(face);
                else if (neighbor.hasBlockEntity()) return preferred;
            }
        }
        if (outputs.size() == 1) return outputs.iterator().next();
        if (outputs.contains(preferred) || !inputs.contains(preferred)) return preferred;
        if (inputs.size() == 1) return inputs.iterator().next().getOpposite();
        return clickedFace;
    }

    private static boolean knownFluidEndpoint(Level level, BlockPos pos, BlockState state, Direction side) {
        if (state.getBlock() instanceof LaunchFuelModuleBlock) {
            // The module exposes fluid input on every side except the deck-facing side.
            return side != state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
        return state.getBlock() instanceof FluidTankBlock
                || level.getBlockEntity(pos) instanceof MachineEntity machine && machine.kind().handlesFluids();
    }

    private boolean dangling(ServerLevel level, BlockPos pos, BlockState state) {
        Direction out = state.getValue(FACING);
        BlockPos end = pos.relative(out);
        return level.hasChunkAt(end) && !level.getBlockState(end).is(this)
                && level.getCapability(Capabilities.Fluid.BLOCK, end, out.getOpposite()) == null;
    }

    /** Refuse a backwards path or an existing cycle; never load a distant chunk to orient a new pipe. */
    private boolean safePath(Level level, BlockPos from, BlockPos forbidden) {
        var seen = new java.util.HashSet<BlockPos>();
        BlockPos at = from;
        for (int i = 0; i < MAX_PIPES; i++) {
            if (at.equals(forbidden) || !seen.add(at)) return false;
            if (!level.hasChunkAt(at)) return false;
            BlockState st = level.getBlockState(at);
            if (!st.is(this)) return true;
            at = at.relative(st.getValue(FACING));
        }
        return false;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
            net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!(level instanceof ServerLevel server) || !(placer instanceof net.minecraft.world.entity.player.Player player)
                || player.isShiftKeyDown()) return;
        // One dangling incoming neighbour can safely turn into this new corner. A live route or
        // ambiguous junction is left untouched. Programmatic placement and migrated states stay exact.
        Direction candidate = null;
        for (Direction face : Direction.values()) {
            if (face == state.getValue(FACING)) continue;
            BlockPos adjacent = pos.relative(face);
            if (!server.hasChunkAt(adjacent)) continue;
            BlockState neighbor = server.getBlockState(adjacent);
            if (!neighbor.is(this) || neighbor.getValue(FACING) == face.getOpposite()
                    || !dangling(server, adjacent, neighbor)) continue;
            if (!safePath(server, pos, adjacent)) continue;
            if (candidate != null) return;
            candidate = face;
        }
        if (candidate != null) {
            BlockPos adjacent = pos.relative(candidate);
            BlockState old = server.getBlockState(adjacent);
            BlockState changed = ConduitVisual.connect(old.setValue(FACING,candidate.getOpposite()),server,adjacent,true);
            server.setBlockAndUpdate(adjacent,changed);
            server.setBlockAndUpdate(pos,ConduitVisual.connect(server.getBlockState(pos),server,pos,true));
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public BlockState updateShape(BlockState s,net.minecraft.world.level.LevelReader l,net.minecraft.world.level.ScheduledTickAccess t,BlockPos p,Direction d,BlockPos n,BlockState ns,RandomSource r){return s.setValue(ConduitVisual.side(d),ConduitVisual.connected(s,l,p,d,ns,true));}
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ConduitVisual.shape(state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide()) {
            level.scheduleTick(pos, this, TRANSFER_INTERVAL);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, TRANSFER_INTERVAL);
        var reconciled=ConduitVisual.connect(state,level,pos,true); if(!ConduitVisual.recent(level,pos))reconciled=reconciled.setValue(FLOW,0);if(reconciled!=state){level.setBlock(pos,reconciled,Block.UPDATE_CLIENTS);state=reconciled;} Direction output = state.getValue(FACING);
        BlockPos targetPos = pos.relative(output);
        if (!level.isLoaded(targetPos) || level.getBlockState(targetPos).is(this)) return;
        ResourceHandler<FluidResource> target = level.getCapability(Capabilities.Fluid.BLOCK, targetPos, output.getOpposite());
        if (target == null) return;

        // A pipe has one outgoing edge. Upstream paths reaching this terminal cannot form a cycle.
        ArrayDeque<Pipe> upstream = new ArrayDeque<>();
        upstream.add(new Pipe(pos, output,null));
        int remaining = TRANSFER_AMOUNT;
        int discovered = 1;
        while (remaining > 0 && !upstream.isEmpty()) {
            Pipe pipe = upstream.remove();
            for (Direction face : Direction.values()) {
                if (face == pipe.output()) continue;
                BlockPos neighborPos = pipe.pos().relative(face);
                if (!level.isLoaded(neighborPos) || neighborPos.equals(targetPos)) continue;
                Direction opposite = face.getOpposite();
                BlockState neighbor = level.getBlockState(neighborPos);
                if (neighbor.is(this)) {
                    if (discovered < MAX_PIPES && neighbor.getValue(FACING) == opposite) {
                        upstream.add(new Pipe(neighborPos, opposite,pipe));
                        discovered++;
                    }
                    continue;
                }
                ResourceHandler<FluidResource> source = level.getCapability(Capabilities.Fluid.BLOCK, neighborPos, opposite);
                if (source == null || source == target) continue;
                int count=Math.min(source.size(),64); FluidResource[] before=new FluidResource[count]; long[] amounts=new long[count];
                for(int i=0;i<count;i++){before[i]=source.getResource(i);amounts[i]=source.getAmountAsLong(i);}
                int moved=ResourceHandlerUtil.move(source,target,fluid->true,remaining,null);
                if(moved>0){
                    int kind=0;
                    for(int i=0;i<count;i++){if(amounts[i]>0&&!before[i].isEmpty()&&(!before[i].equals(source.getResource(i))||source.getAmountAsLong(i)<amounts[i])){int type=ConduitVisual.fluidType(before[i]);kind=kind==0||kind==type?type:6;}}
                    if(kind==0||source.size()>count)kind=6;
                    for(Pipe route=pipe;route!=null;route=route.parent())ConduitVisual.pulse(level,route.pos(),kind);remaining-=moved;
                }
                if (remaining == 0) break;
            }
        }
    }

    private record Pipe(BlockPos pos, Direction output,Pipe parent) {}
}

