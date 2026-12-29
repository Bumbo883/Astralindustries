package dev.astralindustries.eventide;
import dev.astralindustries.AstralIndustries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.*;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class EventideFacilityGameTest {
    @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->{
        r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"eventide_facility_plan"),EventideFacilityGameTest::plan);
        r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"eventide_facility_blueprints"),EventideFacilityGameTest::blueprints);
        r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"eventide_parts"),EventideFacilityGameTest::parts);
    });}
    static void plan(GameTestHelper h){
        for(long seed:new long[]{0,42,517}){
            var p=EventideFacilityPlan.resolve(seed,b->true);h.assertValueEqual(p.size(),5,"five sites");h.assertTrue(p.equals(EventideFacilityPlan.resolve(seed,b->true)),"seed deterministic");
            for(int i=0;i<5;i++){var a=p.get(i);h.assertTrue(Math.hypot(a.getX(),a.getZ())>70,"outcrop overlap");for(int j=i+1;j<5;j++)h.assertTrue(a.distSqr(p.get(j))>350*350,"site overlap");}
            var old=EventideFacilityPlan.resolve(seed,b->b.minX()>700||b.maxX()<-700||b.minZ()>700||b.maxZ()<-700);h.assertValueEqual(old.size(),5,"legacy fallback");h.assertFalse(old.equals(p),"old terrain reused");
            for(var c:old){var b=EventideFacilityPlan.bounds(c);h.assertTrue(b.minX()>700||b.maxX()<-700||b.minZ()>700||b.maxZ()<-700,"legacy overlap");}
        }
        h.succeed();
    }
    static void blueprints(GameTestHelper h){
        var distinct=new HashSet<Integer>();
        for(int i=0;i<5;i++){
            var old=EventideFacilityFeature.refined(i);var b=EventideFacilityFeature.flowered(i);distinct.add(b.blocks().size());h.assertValueEqual((int)b.blocks().values().stream().filter(s->s.is(EventideContent.SUNFLOWER.get())).count(),1,"one potted sunflower per new site");h.assertTrue(old.blocks().values().stream().noneMatch(s->s.is(EventideContent.SUNFLOWER.get())),"legacy blueprint changed");int y=i==2?-20:0;
            var q=new BlockPos(-4,y+1,0);var terminal=b.blocks().get(q);
            h.assertTrue(terminal.is(EventideContent.TERMINAL.get())&&terminal.getValue(EventideTerminalBlock.PART)==i,"unique terminal");
            h.assertValueEqual((int)b.blocks().values().stream().filter(s->s.is(EventideContent.TERMINAL.get())).count(),1,"one terminal per site");
            h.assertTrue(b.blocks().get(new BlockPos(-3,y+1,0)).isAir()&&b.blocks().get(new BlockPos(-3,y+2,0)).isAir(),"terminal approach blocked");
            h.assertTrue(!b.blocks().get(new BlockPos(-7,y+2,0)).isAir(),"missing upstream barrier");
            h.assertTrue(!b.blocks().get(new BlockPos(-3,y+5,0)).isAir(),"missing roof");
            for(var pos:b.blocks().keySet())h.assertTrue(Math.abs(pos.getX())<=24&&Math.abs(pos.getZ())<=24,"native blueprint outside plan footprint");
            if(i==2){for(int n=-19;n<=2;n++)h.assertTrue(b.blocks().get(new BlockPos(4,n,0)).is(Blocks.LADDER),"broken submerged ladder");h.assertTrue(b.blocks().get(new BlockPos(4,-19,2)).isAir(),"submerged side exit blocked");h.assertTrue(b.blocks().get(new BlockPos(5,0,0)).is(Blocks.POLISHED_DEEPSLATE),"unguarded ladder drop");h.assertFalse(b.blocks().get(new BlockPos(3,-19,0)).isAir(),"ladder backing absent");}
            else{
                int rx=switch(i){case 0->11;case 1->13;case 3->15;default->10;};
                h.assertTrue(b.blocks().get(new BlockPos(rx+1,0,0)).is(Blocks.POLISHED_BLACKSTONE_STAIRS),"final step must be stair");for(int x=0;x<=rx+1;x++)h.assertTrue(b.blocks().get(new BlockPos(x,1,0)).isAir()&&b.blocks().get(new BlockPos(x,2,0)).isAir(),"surface entrance blocked at "+x+" site "+i);
            }
        }
        h.assertValueEqual(distinct.size(),5,"distinct geometries");
        h.succeed();
    }
    static void parts(GameTestHelper h){
        var d=new EventideExpeditionData();var a=java.util.UUID.randomUUID();var b=java.util.UUID.randomUUID();
        h.assertValueEqual(d.count(a),0,"new player empty");
        d.restoreResearch(a);h.assertTrue(d.researchPowered(a)&&!d.researchPowered(b),"private research restore");
        for(int i=0;i<5;i++){
            var s=EventideContent.issued(a,i,1);h.assertFalse(d.valid(a,i,s),"unrecorded part valid");
            d.record(a,i,1);h.assertTrue(d.valid(a,i,s),"issued part invalid");h.assertFalse(d.valid(b,i,s),"foreign part valid");
            var s2=EventideContent.issued(a,i,2);d.record(a,i,2);h.assertFalse(d.valid(a,i,s),"old serial valid after reissue");h.assertTrue(d.valid(a,i,s2),"replacement invalid");
        }
        h.assertTrue(d.complete(a)&&!d.complete(b),"independent completion");h.assertValueEqual(d.count(a),5,"five distinct");
        h.succeed();
    }
}