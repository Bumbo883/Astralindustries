package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import java.util.EnumMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class Alpha30NaturalQa {
    private static boolean pending;
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(Alpha30NaturalQa.class);
    @SubscribeEvent static void start(ServerStartedEvent e){pending=Boolean.getBoolean("astral.qa.alpha30Natural");}
    @SubscribeEvent static void tick(ServerTickEvent.Post e){
        if(!pending)return;pending=false;
        try{
            var titan=e.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,FlightSite.TITAN.dimension()));
            var triton=e.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,FlightSite.TRITON.dimension()));
            if(titan==null||triton==null)throw new IllegalStateException("Missing dimension");
            TitanDepotNaturalQa.scan(titan);
            scan(triton);
            LOG.info("ALPHA30_NATURAL PASS three Triton landmarks and Titan depot seed={}",triton.getSeed());
        }catch(Throwable ex){LOG.error("ALPHA30_NATURAL FAIL",ex);}
        finally{e.getServer().halt(false);}
    }
    static void scan(ServerLevel level){
        var found=new EnumMap<TritonResources.Kind,BlockPos>(TritonResources.Kind.class);
        var attempts=new EnumMap<TritonResources.Kind,Integer>(TritonResources.Kind.class);
        for(int ring=7;ring<=60;ring++)for(int z=-ring;z<=ring;z++)for(int x=-ring;x<=ring;x++){
            if(Math.max(Math.abs(x),Math.abs(z))!=ring)continue;
            var k=TritonResources.candidate(level.getSeed(),x,z);
            if(k==null||found.containsKey(k)||attempts.getOrDefault(k,0)>=45)continue;
            attempts.merge(k,1,Integer::sum);level.getChunk(x,z);
            var expected=switch(k){case NITROGEN->TritonResources.NITROGEN_DEPOSIT.get();case SUPERCONDUCTOR->TritonResources.SUPERCONDUCTOR_ORE.get();case GEYSER->TritonResources.VENT.get();};
            for(int y=level.getMinY();y<level.getMaxY();y++){
                var pos=new BlockPos(x*16+8,y,z*16+8);
                if(!level.getBlockState(pos).is(expected))continue;
                found.put(k,pos);
                if(k!=TritonResources.Kind.GEYSER){
                    var expectedItem=k==TritonResources.Kind.NITROGEN?TritonResources.FROZEN_NITROGEN.get():TritonResources.SUPERCONDUCTOR.get();
                    var drops=Block.getDrops(level.getBlockState(pos),level,pos,null,null,new ItemStack(Items.NETHERITE_PICKAXE));
                    if(drops.size()!=1||!drops.getFirst().is(expectedItem)||drops.getFirst().getCount()!=1)
                        throw new IllegalStateException("Unexpected resource drops "+k+" "+drops);
                }
                LOG.info("TRITON_NATURAL FOUND seed={} kind={} pos={} attempts={}",level.getSeed(),k,pos,attempts.get(k));
                break;
            }
            if(found.size()==TritonResources.Kind.values().length)return;
        }
        throw new IllegalStateException("Missing natural landmarks seed="+level.getSeed()+" found="+found+" attempts="+attempts);
    }
}
