package dev.astralindustries.moon;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.industrial.VaultSecurity;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class LunarBunkerNaturalQa {
    private static boolean pending;
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(LunarBunkerNaturalQa.class);

    @SubscribeEvent static void start(ServerStartedEvent event) {
        pending=Boolean.getBoolean("astral.qa.lunarSecurityNatural");
    }

    @SubscribeEvent static void tick(ServerTickEvent.Post event) {
        if (!pending) return;
        pending=false;
        try {
            ServerLevel moon=event.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,FlightSite.MOON.dimension()));
            require(moon!=null,"Missing Moon dimension");
            scan(moon);
        } catch (Throwable error) {
            LOG.error("LUNAR_SECURITY_NATURAL FAIL",error);
        } finally {
            event.getServer().halt(false);
        }
    }

    private static void require(boolean condition,String message) {
        if(!condition) throw new IllegalStateException(message);
    }

    static void scan(ServerLevel level) {
        var holder=level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .get(BunkerGuardSpawner.BUNKER_KEY).orElseThrow();
        // Unlike ordinary random-spread structures, the Moon bunker uses a custom far-ring
        // anchor placement which may be invisible to vanilla /locate. Try nearest first,
        // then generate only the exact seed-derived anchor chunks from the real structure set.
        var pair=level.getChunkSource().getGenerator().findNearestMapStructure(level,HolderSet.direct(holder),BlockPos.ZERO,8,false);
        StructureStart start=null;
        String locatedBy="locator";
        if(pair!=null){
            BlockPos pos=pair.getFirst();
            start=level.getChunk(pos.getX()>>4,pos.getZ()>>4).getStartForStructure(holder.value());
        }
        if(start==null||!start.isValid()){
            locatedBy="moon_anchors";
            var set=level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET)
                    .getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET,
                            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"research_bunkers"))).value();
            require(set.placement() instanceof MoonAnchorPlacement,"Missing lunar anchor placement");
            MoonAnchorPlacement placement=(MoonAnchorPlacement)set.placement();
            for(var anchor:MoonAnchorPlacement.anchorsForSeed(level.getSeed(),placement.ringRadiusChunks(),placement.anchorCount())){
                start=level.getChunk(anchor.x(),anchor.z()).getStartForStructure(holder.value());
                if(start!=null&&start.isValid()) break;
            }
        }
        require(start!=null&&start.isValid(),"No naturally generated bunker start");
        require(start.getPieces().size()==1&&start.getPieces().getFirst() instanceof PoolElementStructurePiece,"Unexpected structure pieces");
        var piece=(PoolElementStructurePiece)start.getPieces().getFirst();
        var box=piece.getBoundingBox();
        var rotation=piece.getRotation();
        int rotationIndex=switch(rotation){
            case NONE -> 0;
            case CLOCKWISE_90 -> 1;
            case CLOCKWISE_180 -> 2;
            case COUNTERCLOCKWISE_90 -> 3;
        };
        require(box.getYSpan()==22&&Math.max(box.getXSpan(),box.getZSpan())==97
                &&Math.min(box.getXSpan(),box.getZSpan())==73,"Wrong bunker piece dimensions: "+box);
        for(int cx=box.minX()>>4;cx<=box.maxX()>>4;cx++) {
            for(int cz=box.minZ()>>4;cz<=box.maxZ()>>4;cz++) level.getChunk(cx,cz);
        }
        BlockPos terminal=LunarInstallationPower.toWorld(box,rotation,97,73,new int[]{48,13,45});
        BlockPos core=LunarInstallationPower.toWorld(box,rotation,97,73,new int[]{18,1,58});
        BlockPos cabinet=LunarInstallationPower.toWorld(box,rotation,97,73,new int[]{72,1,58});
        BlockPos gate=LunarInstallationPower.toWorld(box,rotation,97,73,new int[]{72,1,59});
        require(level.getBlockState(terminal).is(Machines.BUNKER_TERMINAL.get()),"Terminal absent: "+terminal);
        require(level.getBlockState(core).is(Machines.BATTERY.get()),"Core absent: "+core);
        require(level.getBlockState(cabinet).is(VaultSecurity.SEALED_CABINET.get())&&level.getBlockEntity(cabinet)==null,
                "Reward must begin sealed with no live chest block entity");
        require(!BunkerTerminalBlock.isRecoveredInstance(level,terminal),"Natural unopened bunker must not be recovered");
        require(BunkerTerminalBlock.rewardShellIntact(level,terminal,rotationIndex),"Natural chamber shell failed rotated validation");
        int shell=0;
        for(int x=70;x<=74;x++)for(int y=0;y<=4;y++)for(int z=56;z<=59;z++){
            if(x!=70&&x!=74&&y!=0&&y!=4&&z!=56&&z!=59)continue;
            BlockPos p=LunarInstallationPower.toWorld(box,rotation,97,73,new int[]{x,y,z});
            var state=level.getBlockState(p);
            require(state.getDestroySpeed(level,p)<0,"Mineable protected shell at "+p);
            require(state.getPistonPushReaction()==PushReaction.BLOCK,"Piston-movable shell at "+p);
            shell++;
        }
        require(shell==82,"Unexpected shell count "+shell);
        var cabinetState=level.getBlockState(cabinet);
        require(cabinetState.getDestroySpeed(level,cabinet)<0&&cabinetState.getPistonPushReaction()==PushReaction.BLOCK,
                "Cabinet must be physically protected");
        require(Block.getDrops(cabinetState,level,cabinet,null,null,new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(),
                "Sealed cabinet yielded drops");
        LOG.info("LUNAR_SECURITY_NATURAL PASS seed={} locator={} rotation={} bbox={} terminal={} core={} cabinet={} gate={} shell={} no chest before payment",
                level.getSeed(),locatedBy,rotation,box,terminal,core,cabinet,gate,shell);
    }
}