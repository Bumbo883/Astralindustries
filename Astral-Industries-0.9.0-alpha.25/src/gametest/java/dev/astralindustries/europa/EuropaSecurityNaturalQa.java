package dev.astralindustries.europa;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.VaultSecurity;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class EuropaSecurityNaturalQa {
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(EuropaSecurityNaturalQa.class);
    private static boolean pending;
    @SubscribeEvent static void start(ServerStartedEvent event){pending=Boolean.getBoolean("astral.qa.europaSecurityNatural");}
    @SubscribeEvent static void tick(ServerTickEvent.Post event){
        if(!pending)return;
        pending=false;
        try{
            var l=event.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,FlightSite.EUROPA.dimension()));
            if(l==null)throw new IllegalStateException("Europa absent");
            lab(l);station(l);
            LOG.info("EUROPA_SECURITY_NATURAL PASS seed={}",l.getSeed());
        }catch(Throwable t){LOG.error("EUROPA_SECURITY_NATURAL FAIL",t);}
        finally{event.getServer().halt(false);}
    }
    private static void require(boolean b,String message){if(!b)throw new IllegalStateException(message);}
    private static void inspect(ServerLevel l,BlockPos reward){
        require(l.getBlockState(reward).is(VaultSecurity.SEALED_CABINET.get())&&l.getBlockEntity(reward)==null,"No reward inventory before activation");
        int count=0;
        for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=2;dy++)for(int dz=-1;dz<=1;dz++){
            if(dx==0&&dy==1&&dz==0)continue;
            var q=reward.offset(dx,dy,dz);var s=l.getBlockState(q);
            require(s.getDestroySpeed(l,q)<0&&s.getPistonPushReaction()==PushReaction.BLOCK&&s.getBlock().getExplosionResistance()>=3600000,"Broken protection "+q+" "+s);
            count++;
        }
        LOG.info("EUROPA_SECURITY_NATURAL shell={} centre={}",count,reward);
    }
    private static void lab(ServerLevel l){
        long seed=l.getSeed();
        for(int ring=0;ring<=24;ring++)for(int z=-ring;z<=ring;z++)for(int x=-ring;x<=ring;x++){
            if(Math.max(Math.abs(x),Math.abs(z))!=ring)continue;
            var site=EuropaLabFeature.siteForFissure(seed,x,z);if(site==null)continue;
            var o=site.labOrigin();
            for(int cx=(o.getX()-1)>>4;cx<=(o.getX()+21)>>4;cx++)for(int cz=(o.getZ()-1)>>4;cz<=(o.getZ()+15)>>4;cz++)l.getChunk(cx,cz);
            for(int y=l.getMinY();y<l.getMaxY();y++){
                var console=new BlockPos(o.getX()+12,y,o.getZ()+10);
                if(!l.getBlockState(console).is(Machines.LAB_CONSOLE.get()))continue;
                var reward=EuropaLabFeature.researchReward(console);
                inspect(l,reward);
                require(l.getBlockEntity(new BlockPos(o.getX()+4,y,o.getZ()+1)) instanceof ChestBlockEntity,"Emergency chest remains free");
                LOG.info("EUROPA_SECURITY_NATURAL LAB PASS console={} cabinet={} emergency={}",console,reward,new BlockPos(o.getX()+4,y,o.getZ()+1));
                return;
            }
        }
        throw new IllegalStateException("No naturally generated lab");
    }
    private static void station(ServerLevel l){
        long seed=l.getSeed();
        for(int ring=0;ring<=45;ring++)for(int z=-ring;z<=ring;z++)for(int x=-ring;x<=ring;x++){
            if(Math.max(Math.abs(x),Math.abs(z))!=ring||!EuropaStructureSites.isStationChunk(seed,x,z))continue;
            l.getChunk(x,z);
            for(int y=l.getMinY();y<l.getMaxY();y++){
                var analyzer=new BlockPos(x*16+5,y,z*16+2);
                if(!l.getBlockState(analyzer).is(Machines.CRYO_ANALYZER.get()))continue;
                var reward=analyzer.offset(3,0,0);inspect(l,reward);
                LOG.info("EUROPA_SECURITY_NATURAL STATION PASS analyzer={} cabinet={}",analyzer,reward);
                return;
            }
        }
        throw new IllegalStateException("No naturally generated cryo station");
    }
}
