package dev.astralindustries.rocket;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class EventideLandingGameTest {
 @SubscribeEvent public static void register(RegisterEvent event){event.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"eventide_local_landing"),(Consumer<GameTestHelper>)EventideLandingGameTest::test));}
 static void test(GameTestHelper h){
   var l=h.getLevel(); BlockPos center=h.absolutePos(new BlockPos(0,100,0));
   for(var p:BlockPos.betweenClosed(center.offset(-3,-1,-3),center.offset(3,-1,3)))l.setBlockAndUpdate(p,Blocks.STONE.defaultBlockState());
   h.assertTrue(LandingApproach.validSurface(l,center),"original berth must be valid");
   l.setBlockAndUpdate(center,Blocks.STONE.defaultBlockState());
   h.assertFalse(LandingApproach.validSurface(l,center),"obstructed berth must reject");
   var alt=EventideQaLanding.localSurface(l,center,null);
   h.assertTrue(alt!=null && !alt.pos().equals(center) && alt.module(),"locally valid 3x3 fallback missed");
   h.assertTrue(l.getBlockState(center).is(Blocks.STONE),"search must not remove construction");
   var ship=Machines.BOARDABLE_ROCKET.get().create(l,EntitySpawnReason.TRIGGERED);
   h.assertTrue(ship!=null,"fixture vehicle");
   ship.setItem(new ItemStack(AstralContent.INTERSTELLAR_ROCKET.get()));
   ship.setPos(alt.touchdown());
   h.assertTrue(l.addFreshEntity(ship),"fixture vehicle inserted");
   h.runAfterDelay(2,()->{
     h.assertFalse(alt.canTouchDown(l,null),"other vehicle must occupy berth");
     h.assertTrue(alt.canTouchDown(l,ship),"own vehicle must not block its own landing");
     var other=EventideQaLanding.localSurface(l,center,null);
     h.assertTrue(other!=null&&!other.pos().equals(alt.pos()),"occupied berth must choose distinct fallback");
     ship.discard();
     h.succeed();
   });
 }
}
