package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisEnergyGameTest {
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_energy"),(Consumer<GameTestHelper>)ArisEnergyGameTest::test));}
 private static void test(GameTestHelper h){
  var l=h.getLevel();var pos=h.absolutePos(BlockPos.ZERO);h.setBlock(BlockPos.ZERO,ArisContent.STATION.get());var a=(ArisAssemblyEntity)l.getBlockEntity(pos);
  var p=h.makeMockServerPlayerInLevel();var other=h.makeMockServerPlayerInLevel();p.setPos(Vec3.atCenterOf(pos.east()));other.setPos(Vec3.atCenterOf(pos.west()));
  var robot=ArisContent.TYPE.get().create(l,EntitySpawnReason.COMMAND);robot.bindPrototype(p.getUUID());robot.setPos(Vec3.atCenterOf(pos.above()));var r=ArisRegistry.get(l);h.assertTrue(r.claim(p.getUUID(),robot.getUUID()),"claim");h.assertTrue(l.addFreshEntity(robot),"spawn");
  h.assertValueEqual(robot.battery(),100000,"initial charge");
  h.assertFalse(robot.consumeActiveEnergy(other),"foreign operation");
  for(int i=0;i<10;i++)h.assertTrue(robot.consumeActiveEnergy(p),"active draw");
  h.assertValueEqual(robot.battery(),99950,"5 FE per active tick");
  h.assertTrue(a.available(p),"owner station claim");a.energy().set(1000);
  h.assertValueEqual(a.chargeUnit(),0,"active unit cannot charge");robot.standby(true);
  h.assertFalse(robot.consumeActiveEnergy(p),"standby drew energy");h.assertValueEqual(robot.battery(),99950,"standby drain");
  h.assertValueEqual(a.chargeUnit(),50,"partial charge clamp");h.assertValueEqual(a.energy().getAmountAsInt(),950,"energy conservation");
  h.assertValueEqual(a.chargeUnit(),0,"charge above full");robot.standby(false);
  for(int i=0;i<19999;i++)h.assertTrue(robot.consumeActiveEnergy(p),"early depletion "+i);
  h.assertFalse(robot.consumeActiveEnergy(p),"zero energy activity");h.assertTrue(robot.standby(),"depletion not paused");h.assertValueEqual(robot.battery(),0,"negative energy");
  robot.standby(false);h.assertTrue(robot.standby(),"empty unit restarted");
  h.assertTrue(a.available(other),"station available");h.assertValueEqual(a.chargeUnit(),0,"other owner's station recharged unit");
  h.assertTrue(a.available(p),"reclaim station");robot.setPos(Vec3.atCenterOf(pos.offset(8,1,0)));h.assertValueEqual(a.chargeUnit(),0,"remote recharge");
  robot.setPos(Vec3.atCenterOf(pos.above()));h.assertValueEqual(a.chargeUnit(),950,"limited station FE");h.assertValueEqual(robot.battery(),950,"refill amount");h.assertValueEqual(a.energy().getAmountAsInt(),0,"remaining FE");
  a.energy().set(2000);h.assertValueEqual(a.chargeUnit(),1000,"charge rate");h.assertValueEqual(robot.battery(),1950,"charge amount");h.assertValueEqual(a.energy().getAmountAsInt(),1000,"station debit");
  robot.discard();h.assertValueEqual(r.unit(p.getUUID()),robot.getUUID(),"missing unit lost registration");h.assertFalse(r.claim(p.getUUID(),java.util.UUID.randomUUID()),"duplicate owner after removal");h.assertValueEqual(a.chargeUnit(),0,"missing unit consumed energy");h.succeed();
 }
}
