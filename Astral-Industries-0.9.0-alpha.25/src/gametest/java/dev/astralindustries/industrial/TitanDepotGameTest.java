package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class TitanDepotGameTest {
    @SubscribeEvent static void register(RegisterEvent event){
        event.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"titan_depot"),
                (Consumer<GameTestHelper>)TitanDepotGameTest::test));
    }
    private static Set<Integer> reach(boolean open, boolean western){
        var seen=new HashSet<Integer>();var pending=new ArrayDeque<Integer>();pending.add(15+7);
        while(!pending.isEmpty()){
            int i=pending.remove(),x=i%15,z=i/15;
            if(!seen.add(i))continue;
            for(int[]d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
                int nx=x+d[0],nz=z+d[1];
                if(nx<0||nx>=15||nz<0||nz>=15)continue;
                char c=TitanDepotFeature.PLAN[nz].charAt(nx);
                if(c=='#'||c=='T'||(!open&&c=='D')||(!western&&(c=='R'||c=='M')))continue;
                int n=nz*15+nx;if(!seen.contains(n))pending.add(n);
            }
        }
        return seen;
    }
    static void test(GameTestHelper h){
        h.assertValueEqual(TitanDepotFeature.PLAN.length,15,"Plan depth");
        for(String row:TitanDepotFeature.PLAN)h.assertValueEqual(row.length(),15,"Plan width");
        var free=reach(false,true);
        h.assertTrue(free.contains(11*15+12)&&free.contains(11*15+2),"Control and maintenance gallery accessible with no power");
        h.assertTrue(!free.contains(7*15+12),"Supply chest isolated with gate closed");
        h.assertTrue(reach(false,false).contains(11*15+12),"Main corridor remains accessible without maintenance return");
        h.assertTrue(reach(true,true).contains(7*15+12),"Opening the cage makes stockpile reachable");
        BlockPos panelPos=new BlockPos(3,3,3),gate=panelPos.offset(-2,0,-2);
        h.setBlock(panelPos,TitanDepotFeature.PANEL.get());
        h.setBlock(gate,TitanDepotFeature.GATE.get());h.setBlock(gate.above(),TitanDepotFeature.GATE.get());
        // Indicator is part of panel state.
        var panel=h.getBlockEntity(panelPos,TitanDepotFeature.PanelEntity.class);
        h.assertValueEqual(panel.stored(),0,"Starts unpowered");
        h.assertTrue(!panel.tryOpen(),"Cannot open at 0 FE");
        try(Transaction tx=Transaction.openRoot()){
            h.assertValueEqual(panel.energy().insert(999,tx),999,"Accept external power");tx.commit();
        }
        h.assertTrue(!panel.tryOpen(),"Cannot open at 999 FE");h.assertValueEqual(panel.stored(),999,"No charge for failed interaction");
        try(Transaction tx=Transaction.openRoot()){
            h.assertValueEqual(panel.energy().insert(2,tx),1,"Buffer capped at 1000");tx.commit();
        }
        h.assertTrue(panel.tryOpen()&&panel.unlocked(),"One activation at 1000 FE");
        h.assertValueEqual(panel.stored(),0,"Cost paid exactly once");
        h.assertTrue(h.getBlockState(gate).getValue(TitanDepotFeature.OPEN)&&h.getBlockState(gate.above()).getValue(TitanDepotFeature.OPEN),"Both gate halves open");
        h.assertTrue(h.getBlockState(panelPos).getValue(TitanDepotFeature.OPEN),"Indicator changes");
        h.assertTrue(!panel.tryOpen(),"No second charge");
        try(Transaction tx=Transaction.openRoot()){
            h.assertValueEqual(panel.energy().insert(1000,tx),0,"Opened panel no longer draws power");tx.commit();
        }
        var saved=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());
        panel.saveAdditional(saved);
        var restored=new TitanDepotFeature.PanelEntity(panel.getBlockPos(),panel.getBlockState());
        restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved.buildResult()));
        h.assertTrue(restored.unlocked()&&restored.stored()==0,"Paid state persists");
        // New generated depots have a complete non-mineable stockpile; legacy gate
        // behaviour is independently verified above.
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(0,5,0));
        var securedPanel=origin.offset(13,1,11);
        var reward=origin.offset(12,1,7);
        for(var e:TitanDepotFeature.rewardShell(origin).entrySet()){
            level.setBlockAndUpdate(e.getKey(),e.getValue());
            h.assertTrue(e.getValue().getDestroySpeed(level,e.getKey())<0,"Protected shell is indestructible");
            h.assertTrue(e.getValue().getPistonPushReaction()==net.minecraft.world.level.material.PushReaction.BLOCK,"Piston protection");
        }
        level.setBlockAndUpdate(reward,VaultSecurity.SEALED_CABINET.get().defaultBlockState());
        level.setBlockAndUpdate(securedPanel,TitanDepotFeature.PANEL.get().defaultBlockState());
        var newPanel=(TitanDepotFeature.PanelEntity)level.getBlockEntity(securedPanel);
        h.assertTrue(level.getBlockEntity(reward)==null&&!newPanel.tryOpen(),"No accessible chest before power");
        try(Transaction tx=Transaction.openRoot()){newPanel.energy().insert(999,tx);tx.commit();}
        h.assertTrue(!newPanel.tryOpen()&&newPanel.stored()==999,"999 FE insufficient for secured depot");
        try(Transaction tx=Transaction.openRoot()){newPanel.energy().insert(1,tx);tx.commit();}
        var breach=origin.offset(12,4,7);var intact=level.getBlockState(breach);
        level.setBlockAndUpdate(breach,Blocks.AIR.defaultBlockState());
        h.assertTrue(!newPanel.tryOpen()&&newPanel.stored()==1000&&level.getBlockEntity(reward)==null,"Incomplete shell cannot release loot or debit FE");
        level.setBlockAndUpdate(breach,intact);
        h.assertTrue(newPanel.tryOpen()&&newPanel.unlocked()&&newPanel.stored()==0,"Secured depot opens once after full payment");
        h.assertTrue(level.getBlockState(newPanel.gatePos()).isAir()&&level.getBlockState(newPanel.gatePos().above()).isAir(),"Protected grate opens");
        var loot=(net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(reward);
        h.assertTrue(loot!=null,"Reward materialized only after unlock");
        // Open/materialize the deferred loot table before simulating removal.
        loot.getItem(0);
        loot.clearContent();loot.setChanged();
        h.assertTrue(!newPanel.tryOpen()&&loot.isEmpty(),"No refill");
        System.out.println("TITAN_SECURE PASS shell="+TitanDepotFeature.rewardShell(origin).size()+" legacy and new flow");
        int count=0, oldCount=0;
        for(int z=-64;z<=64;z++)for(int x=-64;x<=64;x++) { if(TitanDepotFeature.legacyCandidate(42,x,z))oldCount++;
            if(TitanDepotFeature.candidate(42,x,z)){
                count++; h.assertTrue(TitanPopulation.awayFromVisibleSurvey(42,x,z),"Depot separation");
                for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++)
                    h.assertTrue(!TitanMethaneLakeFeature.isCandidate(42,x+dx,z+dz)&&!TitanChemicalPocket.isCandidate(42,x+dx,z+dz),"Candidate buffer");
            }
        } h.assertTrue(count>0&&count<oldCount,"Depots are rarer, not eliminated"); System.out.println("TITAN_POPULATION seed=42 old="+oldCount+" new="+count);
        for(long seed:new long[]{0,517}){
            int before=0,after=0;
            for(int z=-64;z<=64;z++)for(int x=-64;x<=64;x++){
                if(TitanDepotFeature.legacyCandidate(seed,x,z))before++;
                if(TitanDepotFeature.candidate(seed,x,z)){after++;h.assertTrue(TitanPopulation.awayFromVisibleSurvey(seed,x,z),"Depot separation");}
            }
            h.assertTrue(after>0&&after<before,"Rarer depots in other seeds");
            System.out.println("TITAN_POPULATION seed="+seed+" old="+before+" new="+after);
        }
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        for(int b:new int[]{1,2,4,8,16})h.assertTrue(dev.astralindustries.orbit.OrbitalProgress.completeTitan(player,b),"New Titan goal");
        h.assertTrue(!dev.astralindustries.orbit.OrbitalProgress.completeTitan(player,8),"No duplicate goal");
        h.assertValueEqual(TitanJourney.next(dev.astralindustries.orbit.OrbitalProgress.titanBitmask(player)),0,"Core complete independently of optional depot");
        h.succeed();
    }
}


