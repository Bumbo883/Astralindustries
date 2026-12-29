package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisPersonalityGameTest{
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_personality"),(Consumer<GameTestHelper>)ArisPersonalityGameTest::test));}
 static void test(GameTestHelper h){
  var l=h.getLevel();var s=ArisMk5ManagementGameTest.setup(h);var owner=s.owner();var foreign=s.foreign();var data=ArisPersonalityData.get(l);
  var pref=data.preferences(owner.getUUID());h.assertValueEqual(pref.humor(),50,"default");h.assertTrue(pref.eligible(0,ArisPersonalityData.Event.COMPANION),"initial speak");h.assertFalse(pref.eligible(0,ArisPersonalityData.Event.LOW),"HUD low alert protected");h.assertFalse(data.cycle(foreign,0),"unknown player");
  h.assertTrue(data.cycle(owner,0),"owner humor");h.assertValueEqual(data.preferences(owner.getUUID()).humor(),75,"increment");h.assertTrue(data.cycle(owner,1),"frequency high");h.assertTrue(data.cycle(owner,2),"chat");
  pref=data.preferences(owner.getUUID());h.assertValueEqual(pref.frequency(),3,"high");h.assertValueEqual(pref.channel(),1,"chat");h.assertTrue(pref.eligible(0,ArisPersonalityData.Event.LOW),"chat low optional");
  ArisPersonalityData.emit(owner,ArisPersonalityData.Event.COMPANION);var after=data.preferences(owner.getUUID());h.assertTrue(after.last()>=0,"cooldown recorded");h.assertFalse(after.eligible(after.last()+599,ArisPersonalityData.Event.STANDBY),"global no flood");h.assertTrue(after.eligible(after.last()+600,ArisPersonalityData.Event.STANDBY),"high 30s");
  h.assertTrue(data.cycle(owner,1),"off");h.assertFalse(data.preferences(owner.getUUID()).eligible(after.last()+100000,ArisPersonalityData.Event.STANDBY),"off suppresses optional");h.assertValueEqual(s.robot().battery(),100000,"cosmetic no energy");h.succeed();
 }
}