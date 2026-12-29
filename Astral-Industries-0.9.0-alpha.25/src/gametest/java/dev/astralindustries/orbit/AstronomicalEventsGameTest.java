package dev.astralindustries.orbit;
import dev.astralindustries.AstralIndustries;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class AstronomicalEventsGameTest {
 @SubscribeEvent public static void register(RegisterEvent event){event.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"astronomical_events"),(Consumer<GameTestHelper>)AstronomicalEventsGameTest::test));}
 static void test(GameTestHelper h){
  for(int seed=0;seed<2;seed++){
   int solar=0,lunar=0,meteor=0;
   for(int day=0;day<32;day++){
    var w=AstronomicalEvents.forDay(day,seed);
    if(w==null)continue;
    h.assertFalse(w.active(w.start()-1),"event starts early");h.assertTrue(w.active(w.start()),"event start");
    h.assertFalse(w.active(w.end()),"event survives end");h.assertValueEqual(w.fraction(w.start()),0,"entry");h.assertValueEqual(w.fraction((w.start()+w.end())/2),500,"midpoint");
    switch(w.kind()){
     case SOLAR->{solar++;h.assertValueEqual(day%8,4,"new moon");h.assertValueEqual((int)(w.start()%24000),4000,"solar daylight");}
     case LUNAR->{lunar++;h.assertValueEqual(day%8,0,"full moon");h.assertValueEqual((int)(w.start()%24000),17000,"lunar nighttime");}
     case METEORS->{meteor++;h.assertValueEqual(day%4,2,"meteor spacing");}
     default->throw new IllegalStateException("none scheduled");
    }
    int packed=AstronomicalEvents.pack(w.kind(),500);
    h.assertValueEqual(AstronomicalEvents.kind(packed),w.kind(),"server wire event");
    h.assertTrue(AstronomicalEvents.progress(packed)==.5F,"server wire progress");
   }
   h.assertValueEqual(solar,2,"sixteen day solar cycle");h.assertValueEqual(lunar,2,"sixteen day lunar cycle");h.assertValueEqual(meteor,8,"four day meteor cycle");
  }
  var level=h.getLevel();long before=level.getOverworldClockTime();var calendar=AstronomicalEvents.get(level);var next=calendar.forecast(before);h.assertTrue(next.end()>before,"forecast not stale");
  h.assertValueEqual(level.getOverworldClockTime(),before,"forecast must not modify clock");
  h.assertTrue(AstronomicalEvents.envelope(0)==0&&AstronomicalEvents.envelope(.5F)==1&&AstronomicalEvents.envelope(1)==0,"smooth visual envelope");
  h.succeed();
 }
}