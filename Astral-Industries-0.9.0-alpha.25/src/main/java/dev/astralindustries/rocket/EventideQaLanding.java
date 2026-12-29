package dev.astralindustries.rocket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
/** Find the native Eventide outcrop; never place or modify a platform on arrival. */
final class EventideQaLanding {
    private static final BlockPos ROCK = new BlockPos(0,dev.astralindustries.eventide.EventideOutcrop.LANDING_Y,0);
    private static final BlockPos LEGACY = new BlockPos(0,97,0);
    static BlockPos prepare(ServerLevel level) {
        if(FlightSite.at(level)!=FlightSite.EVENTIDE)return null;
        for(int x:new int[]{-1,1})for(int z:new int[]{-1,1})level.getChunkAt(ROCK.offset(x,0,z));
        if(LandingApproach.validSurface(level,ROCK))return ROCK;
        // Dev2 QA worlds already had this berth; preserve legacy terrain and return capability.
        if(level.getBlockState(LEGACY.below()).is(Blocks.POLISHED_DEEPSLATE)&&LandingApproach.validSurface(level,LEGACY))return LEGACY;
        return null;
    }
}
