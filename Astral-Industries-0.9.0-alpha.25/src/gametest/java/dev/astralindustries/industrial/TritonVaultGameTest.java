package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.fauna.PlanetFaunaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class TritonVaultGameTest {
 @SubscribeEvent static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"triton_vault"),(Consumer<GameTestHelper>)TritonVaultGameTest::test));}
 static void test(GameTestHelper h){
   var level=h.getLevel();
   var o=h.absolutePos(new BlockPos(12,8,12));
   var plan=TritonVaultStructure.layout(o,30);
   int checked=0;
   // A complete box includes the roof, foundation and both long and both end walls.
   for(int x=-8;x<=8;x++)for(int z=-14;z<=-6;z++)for(int y=0;y<=6;y++){
      if(x!=-8&&x!=8&&z!=-14&&z!=-6&&y!=0&&y!=6)continue;
      var q=o.offset(x,y,z);var s=plan.get(q);
      h.assertTrue(s!=null&&s.getDestroySpeed(level,q)<0,"Every shell block must be unbreakable: "+q);
      h.assertTrue(s.getPistonPushReaction()==PushReaction.BLOCK,"Shell piston protection");
      h.assertTrue(s.getBlock().getExplosionResistance()>=3600000,"Shell blast protection");
      level.setBlockAndUpdate(q,s);checked++;
   }
   for(var b:VaultSecurity.creativeBlocks()){
      h.assertTrue(!new ItemStack(b.get()).isEmpty(),"Creative-only protected block item registered");
      h.assertTrue(Block.isShapeFullBlock(b.get().defaultBlockState().getCollisionShape(level,o)),"Protected block full collision");
   }
   // Verify unobstructed entry/stairs and 3-wide main corridor, including the two maintenance rooms.
   for(int z=-4;z<=8;z++)for(int x=-1;x<=1;x++)for(int y=1;y<=2;y++)
      h.assertTrue(plan.get(o.offset(x,y,z)).isAir(),"Free main corridor");
   for(int z=17;z<=34;z++){
      int pathY=Math.max(0,Math.min(15,z-19)),pathX=(int)Math.round(4*Math.sin((z-17)*0.14));
      h.assertTrue(plan.get(o.offset(pathX,pathY,z)).is(Blocks.SMOOTH_STONE),"Continuous ravine path");
      h.assertTrue(plan.get(o.offset(pathX,pathY+1,z)).isAir(),"Ravine walking clearance");
   }
   for(var q:TritonVaultStructure.chests(o)){level.setBlockAndUpdate(q,VaultSecurity.SEALED_CABINET.get().defaultBlockState());h.assertTrue(level.getBlockEntity(q)==null,"No loot exists before legitimate unlock");}
   var gate=TritonVaultStructure.access(o);
   for(var q:new BlockPos[]{gate,VaultSecurity.control(gate),VaultSecurity.cooling(gate)})level.setBlockAndUpdate(q,plan.get(q));
   for(int x=-3;x<=-1;x++)for(int y=0;y<3;y++)level.setBlockAndUpdate(gate.offset(x,y,-1),VaultSecurity.GRATE.get().defaultBlockState());
   h.assertTrue(!VaultSecurity.open(level,gate),"Not open before repairs");
   var wrong=new ItemStack(Items.COPPER_INGOT);
   h.assertTrue(!VaultSecurity.restore(level,VaultSecurity.control(gate),wrong,false)&&wrong.getCount()==1,"Wrong input rejected");
   var circuit=new ItemStack(AstralContent.BASIC_CIRCUIT.get(),2);
   var nitrogen=new ItemStack(TritonResources.FROZEN_NITROGEN.get(),3);
   h.assertTrue(VaultSecurity.restore(level,VaultSecurity.control(gate),circuit,false)&&circuit.getCount()==1,"Consume one circuit");
   h.assertTrue(!VaultSecurity.restore(level,VaultSecurity.control(gate),circuit,false)&&circuit.getCount()==1,"No duplicate charge");
   h.assertTrue(!VaultSecurity.open(level,gate),"Only control not enough");
   h.assertTrue(VaultSecurity.restore(level,VaultSecurity.cooling(gate),nitrogen,false)&&nitrogen.getCount()==1,"Consume two nitrogen");
   h.assertTrue(!VaultSecurity.open(level,gate),"Guard still required");
   var home=VaultSecurity.guard(gate);
   for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){level.setBlockAndUpdate(home.offset(x,-1,z),Blocks.SMOOTH_STONE.defaultBlockState());for(int y=0;y<=3;y++)level.setBlockAndUpdate(home.offset(x,y,z),Blocks.AIR.defaultBlockState());}
   var breach=o.offset(-8,2,-10);var sealed=level.getBlockState(breach);level.setBlockAndUpdate(breach,Blocks.AIR.defaultBlockState());
   h.assertTrue(VaultSecurity.ensureGuard(level,gate),"Guard activation");
   if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL){
      var tag=VaultSecurity.guardTag(gate);
      var list=level.getEntitiesOfClass(PlanetFaunaEntity.class,new AABB(home).inflate(12),m->m.entityTags().contains(tag));
      h.assertTrue(list.size()==1,"Exactly one guardian");h.assertTrue(list.getFirst().species()==dev.astralindustries.fauna.PlanetSpecies.VAULT_CUSTODIAN&&list.getFirst().getBbHeight()>=3f&&list.getFirst().getMaxHealth()==120f,"New 3-block Custodian guard");h.assertTrue(!list.getFirst().species().canSpawn(level,home),"No natural spawning");
      h.assertTrue(VaultSecurity.ensureGuard(level,gate),"Second activation");
      h.assertTrue(level.getEntitiesOfClass(PlanetFaunaEntity.class,new AABB(home).inflate(12),m->m.entityTags().contains(tag)).size()==1,"No duplicate guardian");
      list.getFirst().hurtServer(level,level.damageSources().genericKill(),1000);
   }
   h.assertTrue(!VaultSecurity.open(level,gate),"Incomplete/missing shell cannot materialize rewards");
   for(var q:TritonVaultStructure.chests(o))h.assertTrue(level.getBlockEntity(q)==null,"Bypassed shell still has no loot");
   level.setBlockAndUpdate(breach,sealed);
   h.assertTrue(VaultSecurity.open(level,gate),"Unlock after all conditions and intact shell");
   for(var q:TritonVaultStructure.chests(o)){
      h.assertTrue(level.getBlockEntity(q) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity,"Rewards materialized");
      var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(q);
      h.assertTrue(!TritonOutpostsGameTest.contents(chest).isEmpty(),"Reward table loaded");chest.clearContent();chest.setChanged();
   }
   h.assertTrue(VaultSecurity.open(level,gate),"Reread unlocked terminal");
   for(var q:TritonVaultStructure.chests(o))h.assertTrue(((net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(q)).isEmpty(),"No repeated loot");
   for(int x=-3;x<=-1;x++)for(int y=0;y<3;y++)h.assertTrue(level.getBlockState(gate.offset(x,y,-1)).isAir(),"Gate now open");
   var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(TritonVaultStructure.chests(o)[0]);
   int[] outcomes=new int[4];
   for(int n=1;n<=512;n++){
      chest.clearContent();
      chest.setLootTable(net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"chests/triton_cryogenic_vault_components")),n*341873128712L);
      var loot=TritonOutpostsGameTest.contents(chest);
      int fragments=loot.getOrDefault("astral_industries:superconductor_fragment",0),coil=loot.getOrDefault("astral_industries:superconducting_coil",0),circuitCount=loot.getOrDefault("astral_industries:advanced_circuit",0);
      h.assertTrue(fragments>=4&&fragments<=6,"Fragment bounds "+loot);
      int type=coil==1&&circuitCount==0?0:coil==1&&(circuitCount==1||circuitCount==2)?1:coil==2&&circuitCount==0?2:coil==3&&circuitCount==2?3:-1;
      h.assertTrue(type>=0&&loot.size()==(circuitCount>0?3:2),"Exclusive bonus bounds "+loot);outcomes[type]++;
   }
   for(int count:outcomes)h.assertTrue(count>0,"All reward tiers observed");
   var materials=(net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(TritonVaultStructure.chests(o)[1]);
   for(int n=1;n<=64;n++){
      materials.clearContent();materials.setLootTable(net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"chests/triton_cryogenic_vault_materials")),n*132897987541L);
      var loot=TritonOutpostsGameTest.contents(materials);int nitrogenCount=loot.getOrDefault("astral_industries:frozen_nitrogen",0),crystal=loot.getOrDefault("astral_industries:cryogenic_crystal",0);
      h.assertTrue(nitrogenCount>=8&&nitrogenCount<=12&&crystal>=3&&crystal<=5&&loot.getOrDefault("astral_industries:oxygen_canister",0)==2&&loot.size()==3,"Material loot bounds "+loot);
   }
   System.out.println("CUSTODIAN_LOOT 512 bonus draws "+java.util.Arrays.toString(outcomes)+" and 64 materials draws PASS");
   System.out.println("TRITON_VAULT PASS shell="+checked+" route, one-time repairs, guard, permanent access");
   h.succeed();
 }
}
