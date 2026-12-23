package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class TitanDepotNaturalQa {
    private static boolean pending;
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(TitanDepotNaturalQa.class);
    @SubscribeEvent static void start(ServerStartedEvent e){pending=Boolean.getBoolean("astral.qa.depotNatural");}
    @SubscribeEvent static void tick(ServerTickEvent.Post e){
        if(!pending)return;pending=false;
        try{
            var titan=e.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,FlightSite.TITAN.dimension()));
            if(titan==null)throw new IllegalStateException("Titan missing");
            scan(titan);
        }catch(Throwable ex){LOG.error("DEPOT_NATURAL FAIL",ex);}
        finally{e.getServer().halt(false);}
    }
    static void require(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    static void scan(ServerLevel level){
        int attempts=0;
        for(int ring=7;ring<=55;ring++)for(int z=-ring;z<=ring;z++)for(int x=-ring;x<=ring;x++){
            if(Math.max(Math.abs(x),Math.abs(z))!=ring||!TitanDepotFeature.candidate(level.getSeed(),x,z))continue;
            level.getChunk(x,z);
            for(int y=level.getMinY();y<level.getMaxY();y++){
                BlockPos pos=new BlockPos(x*16+13,y,z*16+11);
                if(!level.getBlockState(pos).is(TitanDepotFeature.PANEL.get()))continue;
                if(!(level.getBlockEntity(pos) instanceof TitanDepotFeature.PanelEntity panel))throw new IllegalStateException("Panel entity missing");
                BlockPos origin=pos.offset(-13,-1,-11),chestPos=origin.offset(12,1,7);
                LOG.info("DEPOT_NATURAL FOUND seed={} attempt={} origin={} panel={} unlocked={}",level.getSeed(),attempts+1,origin,pos,panel.unlocked());
                if(panel.unlocked()){
                    require(panel.stored()==0&&(level.getBlockState(panel.gatePos()).isAir()||level.getBlockState(panel.gatePos()).getValue(TitanDepotFeature.OPEN)),"Reload state incorrect");
                    ChestBlockEntity chest=(ChestBlockEntity)level.getBlockEntity(chestPos);
                    require(chest.isEmpty(),"Loot refilled after reopening");
                    LOG.info("DEPOT_NATURAL PASS reload; saved unpaid gate open, chest empty");
                    return;
                }
                require(level.getBlockState(chestPos).is(VaultSecurity.SEALED_CABINET.get())&&TitanDepotFeature.shellIntact(level,origin)&&level.getBlockEntity(chestPos)==null,"Intact sealed cabinet");
                require(panel.stored()==0&&!panel.tryOpen(),"Initial fee");
                try(Transaction tx=Transaction.openRoot()){require(panel.energy().insert(999,tx)==999,"999 insert");tx.commit();}
                require(!panel.tryOpen()&&panel.stored()==999,"999 must not open");
                try(Transaction tx=Transaction.openRoot()){require(panel.energy().insert(100,tx)==1,"capacity");tx.commit();}
                require(panel.tryOpen()&&panel.unlocked()&&panel.stored()==0,"Gate charge");
                require(level.getBlockState(panel.gatePos()).isAir()&&level.getBlockState(panel.gatePos().above()).isAir(),"Gate state");
                ChestBlockEntity chest=(ChestBlockEntity)level.getBlockEntity(chestPos);
                Map<String,Integer> items=new HashMap<>();
                for(int i=0;i<chest.getContainerSize();i++){var stack=chest.getItem(i); if(!stack.isEmpty())items.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),stack.getCount(),Integer::sum);}
                require(items.getOrDefault("astral_industries:titan_polymer",0)==1,"Polymer loot");
                require(items.getOrDefault("astral_industries:oxygen_canister",0)==1,"Oxygen loot");
                require(items.getOrDefault("minecraft:glass",0)==2,"Glass loot");
                int pipes=items.getOrDefault("astral_industries:fluid_pipe",0);
                require(pipes==0||pipes==2,"Optional pipe loot"); require(items.size()==(pipes>0?4:3),"Unexpected loot");
                chest.clearContent();chest.setChanged();
                LOG.info("DEPOT_NATURAL PASS seed={} origin={} loot={} gate open at 1000 FE; chest cleared",level.getSeed(),origin,items);
                return;
            }
            if(++attempts>=45)throw new IllegalStateException("No natural depot after 45 candidates");
        }
        throw new IllegalStateException("No naturally generated depot after "+attempts+" candidates");
    }
}


