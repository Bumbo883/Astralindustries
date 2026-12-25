package dev.astralindustries.proxima;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class GraviticAnomalyGameTest {
 @SubscribeEvent static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_gravity_pulse"),(Consumer<GameTestHelper>)GraviticAnomalyGameTest::test));}
 static void test(GameTestHelper h){
   var b=ProximaDecor.GRAVITIC_STONE.get();
   h.assertTrue(!b.defaultBlockState().getValue(GraviticStoneBlock.NATURAL)&&b.nativeState().getValue(GraviticStoneBlock.NATURAL),"Only natural stones activate fields");
   h.assertTrue(GraviticAnomaly.phase(0)==1&&GraviticAnomaly.phase(8)==0&&GraviticAnomaly.phase(120)==2&&GraviticAnomaly.phase(124)==2&&GraviticAnomaly.phase(126)==0,"Charging cadence");
   for(int i=160;i<172;i++)h.assertTrue(GraviticAnomaly.phase(i)==3&&GraviticAnomaly.pulsing(i),"Peak synchronized with attraction");
   h.assertTrue(GraviticAnomaly.phase(172)==0&&!GraviticAnomaly.pulsing(172)&&GraviticAnomaly.phase(199)==0,"Cooldown");
   h.assertTrue(b.nativeState().setValue(GraviticStoneBlock.PHASE,3).getLightEmission()==15,"Peak max emitted light");
   var c=new Vec3(0,70,0);
   var i=GraviticAnomaly.impulse(new Vec3(7,70,0),c,false);
   h.assertTrue(i.x<0&&i.y==0&&i.z==0&&i.length()<.1,"Horizontal bounded pull");
   h.assertTrue(GraviticAnomaly.impulse(new Vec3(7,70,0),c,true).length()<i.length(),"Suit mitigation");
   h.assertTrue(GraviticAnomaly.impulse(new Vec3(13,70,0),c,false).equals(Vec3.ZERO)&&GraviticAnomaly.impulse(new Vec3(5,76,0),c,false).equals(Vec3.ZERO)&&GraviticAnomaly.impulse(new Vec3(.5,70,0),c,false).equals(Vec3.ZERO),"Exclusion outside, far below/above and core");
   var l=h.getLevel();var item=new ItemEntity(l,7,70,0,new ItemStack(Items.IRON_INGOT));item.setDeltaMovement(0,.15,0);
   h.assertTrue(GraviticAnomaly.apply(item,c)&&item.getDeltaMovement().x<0&&Math.abs(item.getDeltaMovement().y-.15)<1e-6,"Item pulls, vertical velocity preserved");
   var mob=net.minecraft.world.entity.EntityType.COW.create(l,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
   h.assertTrue(mob!=null,"Creature fixture");mob.setPos(7,70,0);mob.setDeltaMovement(Vec3.ZERO);
   h.assertTrue(GraviticAnomaly.apply(mob,c),"Living creature affected");double bare=mob.getDeltaMovement().length();
   mob.setItemSlot(EquipmentSlot.CHEST,new ItemStack(AstralContent.REINFORCED_PRESSURE_CHESTPLATE.get()));mob.setDeltaMovement(Vec3.ZERO);
   h.assertTrue(GraviticAnomaly.apply(mob,c)&&mob.getDeltaMovement().length()<bare,"Reinforced entity affected less");
   var player=h.makeMockServerPlayerInLevel();player.setPos(7,70,0);player.setDeltaMovement(Vec3.ZERO);
   h.assertTrue(player.isCreative()&&!GraviticAnomaly.apply(player,c),"Creative mock exempt; survival verified in real client");
   mob.discard();
   player.discard();item.discard();h.succeed();
 }
}