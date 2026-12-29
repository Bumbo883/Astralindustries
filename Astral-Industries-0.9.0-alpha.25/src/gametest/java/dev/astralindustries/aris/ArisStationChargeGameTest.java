package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisStationChargeGameTest {
 @SubscribeEvent public static void register(RegisterEvent event){event.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"aris_station_charge"),(Consumer<GameTestHelper>)ArisStationChargeGameTest::test));}
 static BlockEntity station(boolean rest){return rest?new ArisRestEntity(BlockPos.ZERO,ArisContent.REST.get().defaultBlockState()):new ArisAssemblyEntity(BlockPos.ZERO,ArisContent.STATION.get().defaultBlockState());}
 static net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler energy(BlockEntity b){return b instanceof ArisRestEntity rest?rest.energy():((ArisAssemblyEntity)b).energy();}
 static void test(GameTestHelper h){
   for(boolean rest:new boolean[]{false,true}){
     int cap=rest?ArisRestEntity.CAPACITY:ArisAssemblyEntity.CAPACITY;var kind=rest?ArisContent.REST_ITEM.get():ArisContent.STATION_ITEM.get();var chargeComponent=ArisContent.STATION_ENERGY.get();
     for(int charge:new int[]{0,12345,cap}){
       var from=station(rest);energy(from).set(charge);var components=from.collectComponents();var stack=new ItemStack(kind);
       if(charge>0)stack.set(chargeComponent,components.get(chargeComponent));else h.assertTrue(components.get(chargeComponent)==null,"empty station must not carry charge");
       var restored=station(rest);restored.applyComponentsFromItemStack(stack);h.assertValueEqual(energy(restored).getAmountAsInt(),charge,"station component charge roundtrip");
       var handler=energy(restored);h.assertValueEqual(handler.getAmountAsInt(),charge,"charge remains unchanged without operation");
       h.assertTrue(restored instanceof ArisRestEntity r?r.inputs().isEmpty()&&!r.running():((ArisAssemblyEntity)restored).inputs().isEmpty()&&!((ArisAssemblyEntity)restored).upgrading(),"operation/inventory not portable");
       if(charge>0){stack.setCount(2);var split=stack.split(1);var second=station(rest);second.applyComponentsFromItemStack(split);h.assertValueEqual(energy(second).getAmountAsInt(),charge,"one item exact charge");h.assertValueEqual(stack.getCount(),1,"one stacked charged item remains");h.assertValueEqual(stack.getOrDefault(chargeComponent,0),charge,"remaining item's charge unchanged");}
     }
     var forged=new ItemStack(kind);forged.set(chargeComponent,Integer.MAX_VALUE);var clamped=station(rest);clamped.applyComponentsFromItemStack(forged);h.assertValueEqual(energy(clamped).getAmountAsInt(),cap,"capacity clamp");forged.set(chargeComponent,-100);var neg=station(rest);neg.applyComponentsFromItemStack(forged);h.assertValueEqual(energy(neg).getAmountAsInt(),0,"negative clamp");
     var old=station(rest);old.applyComponentsFromItemStack(new ItemStack(kind));h.assertValueEqual(energy(old).getAmountAsInt(),0,"legacy stack no component remains empty");
     var left=new ItemStack(kind);left.set(chargeComponent,1);var right=new ItemStack(kind);right.set(chargeComponent,2);h.assertFalse(ItemStack.isSameItemSameComponents(left,right),"different charge stacks must not merge");
   }
   h.succeed();
 }
}
