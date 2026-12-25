package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Reconcile legacy block states and stale visual pulses when a world/chunk is loaded.
 * No chunk is force-loaded; only sections containing conduits are scanned.
 */
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ConduitReconciliation {
    private static final Map<ServerLevel,LinkedHashSet<ChunkPos>> PENDING=new WeakHashMap<>();
    private static boolean conduit(BlockState state){
        return state.getBlock() instanceof CableBlock || state.getBlock() instanceof FluidPipeBlock;
    }
    @SubscribeEvent public static void loaded(ChunkEvent.Load event){
        if(!(event.getLevel() instanceof ServerLevel world))return;
        var chunk=event.getChunk().getPos();
        var queue=PENDING.computeIfAbsent(world,k->new LinkedHashSet<>());
        queue.add(chunk);
        for(Direction d:Direction.Plane.HORIZONTAL){
            ChunkPos neighbor=new ChunkPos(chunk.x()+d.getStepX(),chunk.z()+d.getStepZ());
            if(world.getChunkSource().getChunkNow(neighbor.x(),neighbor.z())!=null)queue.add(neighbor);
        }
    }
    @SubscribeEvent public static void tick(LevelTickEvent.Post event){
        if(!(event.getLevel() instanceof ServerLevel world))return;
        var queue=PENDING.get(world);if(queue==null||queue.isEmpty())return;
        // Bounded work: most chunks miss the section-palette predicate immediately.
        for(int i=0;i<3&&!queue.isEmpty();i++){
            Iterator<ChunkPos> it=queue.iterator();ChunkPos pos=it.next();it.remove();
            LevelChunk chunk=world.getChunkSource().getChunkNow(pos.x(),pos.z());
            if(chunk==null)continue;reconcile(world,chunk);
        }
    }
    static void reconcile(ServerLevel world,LevelChunk chunk){
        var sections=chunk.getSections();var pos=chunk.getPos();
        for(int si=0;si<sections.length;si++){
            var section=sections[si];if(section==null||!section.maybeHas(ConduitReconciliation::conduit))continue;
            int y0=chunk.getMinY()+16*si;
            for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
                BlockState state=section.getBlockState(x,y,z);if(!conduit(state))continue;
                var at=new BlockPos(pos.getMinBlockX()+x,y0+y,pos.getMinBlockZ()+z);
                boolean fluid=state.getBlock() instanceof FluidPipeBlock;
                var changed=ConduitVisual.connect(state,world,at,fluid);
                if(!ConduitVisual.recent(world,at)){
                    changed=fluid?changed.setValue(FluidPipeBlock.FLOW,0):changed.setValue(CableBlock.FLOW,false);
                }
                if(changed!=state)world.setBlock(at,changed,Block.UPDATE_CLIENTS);
                if(fluid)world.scheduleTick(at,state.getBlock(),5);
            }
        }
    }
    private ConduitReconciliation(){}
}
