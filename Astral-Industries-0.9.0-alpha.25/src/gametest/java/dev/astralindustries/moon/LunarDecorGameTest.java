package dev.astralindustries.moon;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.Machines;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class LunarDecorGameTest {
 @SubscribeEvent static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"lunar_decor"),(Consumer<GameTestHelper>)LunarDecorGameTest::test));}
 static void test(GameTestHelper h){
  var level=h.getLevel();var pos=h.absolutePos(new BlockPos(1,2,1));h.assertValueEqual(LunarDecor.collectible().size(),24,"Terrain and structural collectibles hidden from JEI");
  for(var b:LunarDecor.collectible()){
   var state=b.get().defaultBlockState();level.setBlockAndUpdate(pos,state);var tool=new ItemStack(b==LunarDecor.REGOLITH||b==LunarDecor.DUST?Items.NETHERITE_SHOVEL:Items.NETHERITE_PICKAXE);
   h.assertTrue(tool.isCorrectToolForDrops(state),"Appropriate mining tool for "+b.getId());
   var drops=Block.getDrops(state,level,pos,null,null,tool);h.assertTrue(drops.size()==1&&drops.getFirst().is(b.get().asItem())&&drops.getFirst().getCount()==1,"Native decorative block yields only itself");
  }
  var screen=LunarDecor.CONSOLE.get().defaultBlockState();level.setBlockAndUpdate(pos,screen);h.assertTrue(screen.getDestroySpeed(level,pos)<0,"Lunar screen indestructible");h.assertTrue(Block.getDrops(screen,level,pos,null,null,new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty()&&screen.getBlock().asItem()==Items.AIR,"Lunar screen no collectible item/drop");
  h.assertTrue(LunarDecor.naturalGround(Machines.MOONSTONE.get().defaultBlockState())&&LunarDecor.naturalGround(LunarDecor.REGOLITH.get().defaultBlockState())&&!LunarDecor.naturalGround(LunarDecor.BOULDER.get().defaultBlockState()),"Crawler habitat includes new solid soils, not boulders");
  int[] counts=new int[3];int rocks=0;for(int x=-64;x<64;x++)for(int z=-64;z<64;z++){int v=LunarLandscape.surface(42,x,z,0);counts[v]++;h.assertTrue(v==LunarLandscape.surface(42,x,z,0),"Seed deterministic");if(LunarLandscape.boulder(42,x,z,0))rocks++;h.assertTrue(!LunarLandscape.boulder(42,x,z,3),"No boulders on steep slopes");}
  h.assertTrue(counts[0]>0&&counts[1]>0&&counts[2]>0&&rocks>0&&rocks<500,"Varied terrain and sparse boulders");
  var first=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);var second=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
  for(var step:dev.astralindustries.orbit.OrbitalProgress.LunarObjective.values()){int mask=dev.astralindustries.orbit.OrbitalProgress.objectiveBitmask(first);h.assertValueEqual(LunarJourney.next(mask),step,"Next missing objective in order");h.assertTrue(!LunarJourney.completed(mask),"Journey must not complete early");h.assertTrue(dev.astralindustries.orbit.OrbitalProgress.complete(first,step),"First completion");h.assertFalse(dev.astralindustries.orbit.OrbitalProgress.complete(first,step),"Repeated objective cannot count twice");}
  h.assertTrue(LunarJourney.completed(dev.astralindustries.orbit.OrbitalProgress.objectiveBitmask(first)),"All six complete");h.assertTrue(LunarJourney.next(63)==null,"No objective after completion");h.assertFalse(LunarJourney.completed(dev.astralindustries.orbit.OrbitalProgress.objectiveBitmask(second)),"Per player completion");
  System.out.println("LUNAR_DECOR PASS regolith="+counts[0]+" dust="+counts[1]+" basalt="+counts[2]+" boulders="+rocks);h.succeed();
 }
}