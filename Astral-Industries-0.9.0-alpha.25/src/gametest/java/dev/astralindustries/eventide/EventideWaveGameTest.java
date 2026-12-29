package dev.astralindustries.eventide;
import dev.astralindustries.AstralIndustries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class EventideWaveGameTest {
    @SubscribeEvent public static void register(RegisterEvent e){
        e.register(Registries.TEST_FUNCTION,r->{
            r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"eventide_wave_clock"),EventideWaveGameTest::clock);
            r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"eventide_wave_shelter"),EventideWaveGameTest::shelter);
            r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"eventide_wave_vehicle_guard"),EventideWaveGameTest::vehicleGuard);
        });
    }
    static void clock(GameTestHelper h){
        h.assertTrue(EventideWave.PERIOD==3600&&EventideWave.WARNING_TICKS==1500&&Math.abs(EventideWave.WAVELENGTH-1080)<.001,"cycle or warning changed");
        h.assertTrue(EventideWave.VISIBILITY<EventideWave.SPEED*EventideWave.WARNING_TICKS,"warning must precede visible crest");
        for(int z=-200;z<=200;z+=4)for(long id=-4;id<=4;id++){
            double x=EventideWave.front(1000,z,id),x2=EventideWave.front(4600,z,id-1);
            // A static bend ensures exact local crossing interval regardless of crest height.
            h.assertTrue(Math.abs(x-x2)<.0001,"cycle spacing");
            h.assertTrue(Math.abs(EventideWave.front(1020,z,id)-x-6)<.0001,"speed");
            h.assertTrue(EventideWave.height(z,id)>=40&&EventideWave.height(z,id)<=60,"crest magnitude");
            h.assertTrue(Math.abs(EventideWave.ahead(1000,x,z,id))<.0001,"crossing consistency");
            h.assertTrue(Math.abs(EventideWave.ahead(1360,x+108,z,id))<.0001,"same front must reach a second spatial point 18s later");
        }
        // The same mathematical front reaches points with widely separated lateral coordinates.
        for(double z:new double[]{-100000,-1500,0,1700,100000})for(long id:new long[]{-5L,8L}){
            double x=EventideWave.front(1000,z,id);
            h.assertTrue(EventideWave.pulseSlot(EventideWave.ahead(1000,x,z,id))==0,"no pulse at impact");
            for(int i=1;i<=4;i++){
                double a=EventideWave.ahead(1000+80*i+1,x,z,id);
                h.assertTrue(EventideWave.pulseSlot(a)==i,"pulse slot or lateral width");
                h.assertTrue(EventideWave.withinBody(a,z,id,EventideWave.SEA+3),"surface pulse inside body");
                h.assertTrue(EventideWave.withinBody(a,z,id,EventideWave.SEA-16),"deep water pulse inside body");
                h.assertFalse(EventideWave.withinBody(a,z,id,EventideWave.SEA+100),"high altitude pulse");
            }
            h.assertTrue(EventideWave.pulseSlot(EventideWave.ahead(1361,x,z,id))==0,"pulse after tail");
        }
        long progress=Long.MIN_VALUE,id=-7L;
        for(int i=0;i<320;i++){
            progress=EventideWave.advanceExposure(progress,id,i!=0);
            h.assertTrue(Math.floorMod(progress,1024)/128==(i+1)/80,"exact 4-second exposure pulse");
        }
        h.assertTrue(EventideWave.advanceExposure(progress,id,true)==progress,"four-pulse cap");
        long partial=EventideWave.advanceExposure(id*1024+128+79,id,false);
        h.assertTrue(Math.floorMod(partial,1024)==129,"shelter/rejoin gap resets partial time but preserves count");
        h.assertTrue(Math.floorMod(EventideWave.advanceExposure(progress,id-1,false),1024)==1,"next wave starts new count");
        h.succeed();
    }
    static void shelter(GameTestHelper h){
        var p=h.makeMockServerPlayerInLevel(); GameType.SURVIVAL.updatePlayerAbilities(p.getAbilities());
        BlockPos c=h.absolutePos(new BlockPos(3,2,3));p.setPos(Vec3.atBottomCenterOf(c));
        var l=h.getLevel();
        for(int x=-2;x<=2;x++)for(int y=0;y<=4;y++)for(int z=-2;z<=2;z++)l.setBlockAndUpdate(c.offset(x,y,z),Blocks.AIR.defaultBlockState());
        h.assertFalse(EventideWave.sheltered(l,p),"open player protected");
        l.setBlockAndUpdate(c.above(3),Blocks.STONE.defaultBlockState());
        h.assertFalse(EventideWave.sheltered(l,p),"single roof protected");
        for(int z=-1;z<=1;z++)for(int y=0;y<=2;y++)l.setBlockAndUpdate(c.offset(-1,y,z),Blocks.STONE.defaultBlockState());
        h.assertTrue(EventideWave.sheltered(l,p),"roof and upstream wall did not protect");
        l.setBlockAndUpdate(c.offset(-1,1,0),Blocks.AIR.defaultBlockState());
        h.assertFalse(EventideWave.sheltered(l,p),"wall breach did not expose");
        float health=p.getHealth();EventideWave.tickPlayer(l,p,1000);
        h.assertTrue(p.getHealth()==health,"wave affected non-Eventide dimension");
        h.succeed();
    }
    static void vehicleGuard(GameTestHelper h){
        var p=h.makeMockServerPlayerInLevel();
        var l=h.getLevel();BlockPos c=h.absolutePos(new BlockPos(3,2,3));p.setPos(Vec3.atBottomCenterOf(c));
        var boat=net.minecraft.world.entity.EntityType.OAK_BOAT.create(l,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        h.assertTrue(boat!=null,"boat fixture unavailable");
        boat.setPos(p.position());l.addFreshEntity(boat);
        h.assertTrue(p.startRiding(boat,true,true),"boat fixture could not be ridden");
        h.assertFalse(EventideWave.flightProtected(p),"generic vehicle was immune");
        p.stopRiding();boat.discard();
        h.assertFalse(EventideWave.flightProtected(p),"unmounted player protected by flight");
        p.connection.disconnect(net.minecraft.network.chat.Component.literal("GameTest complete"));
        h.succeed();
    }
}