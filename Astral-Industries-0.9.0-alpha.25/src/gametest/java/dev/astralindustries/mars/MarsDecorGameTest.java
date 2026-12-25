package dev.astralindustries.mars;
import dev.astralindustries.AstralIndustries;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class MarsDecorGameTest {
 @SubscribeEvent static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"mars_decor"),(Consumer<GameTestHelper>)MarsDecorGameTest::test));}
 static void test(GameTestHelper h){
  var l=h.getLevel();var pos=h.absolutePos(new BlockPos(1,2,1));h.assertValueEqual(MarsDecor.collectible().size(),27,"Five terrain and twenty-two structural collectibles");
  for(var b:MarsDecor.collectible()){var s=b.get().defaultBlockState();l.setBlockAndUpdate(pos,s);var tool=new ItemStack(b==MarsDecor.REGOLITH||b==MarsDecor.DUST?Items.NETHERITE_SHOVEL:Items.NETHERITE_PICKAXE);h.assertTrue(tool.isCorrectToolForDrops(s),"Correct tool");var drops=Block.getDrops(s,l,pos,null,null,tool);h.assertTrue(drops.size()==1&&drops.getFirst().is(b.get().asItem())&&drops.getFirst().getCount()==1,"Collectible yields only itself");}
  var screen=MarsDecor.DISPLAY.get().defaultBlockState();l.setBlockAndUpdate(pos,screen);h.assertTrue(screen.getDestroySpeed(l,pos)<0&&screen.getBlock().asItem()==Items.AIR&&Block.getDrops(screen,l,pos,null,null,new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(),"Fixed research screen protected and noncollectible");
  h.assertTrue(MarsDecor.duneGround(Blocks.RED_SAND.defaultBlockState())&&MarsDecor.duneGround(MarsDecor.DUST.get().defaultBlockState()),"Burrower ground preserved");
  h.assertTrue(MarsDecor.grazerGround(MarsDecor.REGOLITH.get().defaultBlockState())&&MarsDecor.grazerGround(MarsDecor.STRATUM.get().defaultBlockState()),"Grazer ground preserved");
  h.assertTrue(MarsDecor.stalkerGround(MarsDecor.BASALT.get().defaultBlockState())&&MarsDecor.stalkerGround(MarsDecor.STRATUM.get().defaultBlockState()),"Stalker ground preserved");
  int[] count=new int[4];int rocks=0;for(int x=-96;x<96;x++)for(int z=-96;z<96;z++){int c=MarsLandscape.material(42,x,60,z,0,false);count[c]++;h.assertTrue(c==MarsLandscape.material(42,x,60,z,0,false),"Deterministic");if(MarsLandscape.rock(42,x,z,0))rocks++;h.assertFalse(MarsLandscape.rock(42,x,z,3),"No rocks on steep slope");}
  h.assertTrue(count[0]>0&&count[1]>0&&count[3]>0&&rocks>0&&rocks<1500,"Material variation and sparse rocky fields");
  h.assertTrue(MarsLandscape.material(42,12,60,49,3,false)==2||MarsLandscape.material(42,12,60,49,3,false)==3,"Layered cliff surface");
  System.out.println("MARS_DECOR PASS regolith="+count[0]+" dust="+count[1]+" basalt="+count[3]+" rocks="+rocks);h.succeed();
 }
}




