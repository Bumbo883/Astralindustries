package dev.astralindustries.proxima;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.fauna.PlanetFaunaEntity;
import dev.astralindustries.fauna.PlanetSpecies;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ProximaVaultGameTest {
 @SubscribeEvent static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_vault"),(Consumer<GameTestHelper>)ProximaVaultGameTest::test));}
 static void test(GameTestHelper h){
  var l=h.getLevel();var a=h.absolutePos(new BlockPos(20,8,20));var f=Direction.EAST;
  var t=l.getStructureManager().get(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_gravitational_vault_r1")).orElseThrow();h.assertValueEqual(t.getSize().getX(),39,"Vault size");
  l.setBlockAndUpdate(a,ProximaVault.ACCESS.get().defaultBlockState().setValue(ProximaVault.FACING,f));
  int shell=0;for(int x=-9;x<=9;x++)for(int z=2;z<=10;z++)for(int y=-1;y<=11;y++){if(x!=-9&&x!=9&&z!=2&&z!=10&&y!=-1&&y!=11)continue;
   var q=ProximaVault.local(a,f,x,y,z);var b=(z==2&&Math.abs(x)<=1&&y>=0&&y<=3)?ProximaVault.GATE.get():z==2?ProximaVault.GLASS.get():ProximaVault.SHELL.get();
   var s=b.defaultBlockState();l.setBlockAndUpdate(q,s);h.assertTrue(s.getDestroySpeed(l,q)<0&&s.getPistonPushReaction()==PushReaction.BLOCK&&b.getExplosionResistance()>=3600000&&Block.isShapeFullBlock(s.getCollisionShape(l,q)),"Protected full shell "+q);shell++;
  }
  var c=ProximaVault.local(a,f,-7,0,-5);var r=ProximaVault.local(a,f,7,0,-5);l.setBlockAndUpdate(c,ProximaVault.STABILIZER.get().defaultBlockState().setValue(ProximaVault.FACING,f));l.setBlockAndUpdate(r,ProximaVault.TUNER.get().defaultBlockState().setValue(ProximaVault.FACING,f));
  for(var q:ProximaVault.cabinets(a,f)){l.setBlockAndUpdate(q,ProximaVault.CABINET.get().defaultBlockState());h.assertTrue(l.getBlockEntity(q)==null,"No loot before completion");}
  h.assertTrue(ProximaVault.shellIntact(l,a),"Shell intact in rotated layout");h.assertTrue(!ProximaVault.open(l,a),"Cannot skip challenge");
  var wrong=new ItemStack(Items.COPPER_INGOT);h.assertTrue(!ProximaVault.restore(l,c,wrong,false)&&wrong.getCount()==1,"Wrong item rejected");
  var alloy=new ItemStack(ProximaResources.XENOALLOY_INGOT.get(),2);var shard=new ItemStack(ProximaResources.RESONANT_SHARD.get(),2);
  h.assertTrue(ProximaVault.restore(l,c,alloy,false)&&alloy.getCount()==1,"One ingot stabilizes");h.assertTrue(!ProximaVault.restore(l,c,alloy,false)&&alloy.getCount()==1,"No repeated input");
  h.assertTrue(!ProximaVault.restored(l,a),"Both systems required");h.assertTrue(ProximaVault.restore(l,r,shard,false)&&shard.getCount()==1,"One shard tunes");
  h.assertTrue(ProximaVault.restored(l,a)&&!ProximaVault.open(l,a),"Guardian still required");
  var home=ProximaVault.guardHome(a,f);for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){l.setBlockAndUpdate(home.offset(x,-1,z),Blocks.SMOOTH_STONE.defaultBlockState());for(int y=0;y<4;y++)l.setBlockAndUpdate(home.offset(x,y,z),Blocks.AIR.defaultBlockState());}
  var breach=ProximaVault.local(a,f,-9,2,5);var old=l.getBlockState(breach);l.setBlockAndUpdate(breach,Blocks.AIR.defaultBlockState());
  h.assertTrue(ProximaVault.ensureGuard(l,a),"Guard activation");
  if(l.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL){var tag=ProximaVault.guardTag(a);var mobs=l.getEntitiesOfClass(PlanetFaunaEntity.class,new AABB(home).inflate(16),m->m.entityTags().contains(tag));h.assertTrue(mobs.size()==1&&mobs.getFirst().species()==PlanetSpecies.VOID_GUARDIAN&&mobs.getFirst().getMaxHealth()==120f&&mobs.getFirst().getHealth()==120f,"One full-health guardian");h.assertTrue(ProximaVault.ensureGuard(l,a)&&l.getEntitiesOfClass(PlanetFaunaEntity.class,new AABB(home).inflate(16),m->m.entityTags().contains(tag)).size()==1,"No duplicate guardian");mobs.getFirst().hurtServer(l,l.damageSources().genericKill(),1000);}
  h.assertTrue(!ProximaVault.open(l,a),"Breached shell cannot materialize loot");for(var q:ProximaVault.cabinets(a,f))h.assertTrue(l.getBlockEntity(q)==null,"No reward in breached shell");
  l.setBlockAndUpdate(breach,old);h.assertTrue(ProximaVault.open(l,a),"Full challenge opens");
  for(var q:ProximaVault.cabinets(a,f)){h.assertTrue(l.getBlockEntity(q) instanceof ChestBlockEntity,"Cabinet opens");var chest=(ChestBlockEntity)l.getBlockEntity(q);boolean loot=false;for(int i=0;i<chest.getContainerSize();i++)if(!chest.getItem(i).isEmpty())loot=true;h.assertTrue(loot,"Loot generated");chest.clearContent();chest.setChanged();}
  h.assertTrue(ProximaVault.open(l,a),"Opening idempotent");for(var q:ProximaVault.cabinets(a,f))h.assertTrue(((ChestBlockEntity)l.getBlockEntity(q)).isEmpty(),"No duplicate loot");
  for(int x=-1;x<=1;x++)for(int y=0;y<=3;y++)h.assertTrue(l.getBlockState(ProximaVault.local(a,f,x,y,2)).isAir(),"Gate opened");
  System.out.println("PROXIMA_VAULT PASS shell="+shell+" rotated inputs, guard and once-only rewards");h.succeed();
 }
}
