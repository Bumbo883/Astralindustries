package dev.astralindustries.proxima;
import dev.astralindustries.AstralIndustries;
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
public final class ProximaDecorGameTest {
 @SubscribeEvent static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_decor"),(Consumer<GameTestHelper>)ProximaDecorGameTest::test));}
 static void test(GameTestHelper h){
   var level=h.getLevel();var pos=h.absolutePos(new BlockPos(1,2,1));
   h.assertValueEqual(ProximaDecor.collectible().size(),19,"Nineteen collectible native/structure blocks");
   var outpost=level.getStructureManager().get(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_research_outpost_r1")).orElseThrow();
   h.assertValueEqual(outpost.getSize().getX(),27,"Outpost template width");
   h.assertValueEqual(outpost.getSize().getY(),19,"Outpost template height with dish");
   var registry=level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
   h.assertTrue(registry.get(net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_research_outpost"))).isPresent(),"Outpost structure registered");
   for(var holder:ProximaDecor.collectible()){
     var b=holder.get();var state=b.defaultBlockState(); if(b==ProximaDecor.LUMINESCENT.get()){level.setBlockAndUpdate(pos.below(),net.minecraft.world.level.block.Blocks.BLACKSTONE.defaultBlockState());state=state.setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(net.minecraft.core.Direction.DOWN),true);}
     var tool=new ItemStack(b==ProximaDecor.REGOLITH.get()?Items.NETHERITE_SHOVEL:Items.NETHERITE_PICKAXE);
     level.setBlockAndUpdate(pos,state);
     h.assertTrue(tool.isCorrectToolForDrops(state),"Harvestable "+holder.getId());
     var drops=Block.getDrops(state,level,pos,null,null,tool);
     h.assertTrue(drops.size()==1&&drops.getFirst().is(b.asItem())&&drops.getFirst().getCount()==1,"Exactly one self drop "+holder.getId());
     h.assertTrue(state.getDestroySpeed(level,pos)>=0,"Not protected "+holder.getId());
   }
   var display=ProximaDecor.OUTPOST_DISPLAY.get().defaultBlockState();level.setBlockAndUpdate(pos,display);
   h.assertTrue(display.getDestroySpeed(level,pos)<0 && ProximaDecor.OUTPOST_DISPLAY.get().asItem()==Items.AIR,"Science display is protected and has no item");
   h.assertTrue(Block.getDrops(display,level,pos,null,null,new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(),"Protected display has no drop");
   var bench=ProximaDecor.OUTPOST_BENCH.get().defaultBlockState();level.setBlockAndUpdate(pos,bench);
   h.assertTrue(bench.getDestroySpeed(level,pos)<0 && ProximaDecor.OUTPOST_BENCH.get().asItem()==Items.AIR,"Science bench is protected and has no item");
   h.assertTrue(Block.getDrops(bench,level,pos,null,null,new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(),"Protected bench has no drop");
   var reader=ProximaDecor.MONOLITH_READER.get().defaultBlockState();level.setBlockAndUpdate(pos,reader);
   h.assertTrue(reader.getDestroySpeed(level,pos)<0&&ProximaDecor.MONOLITH_READER.get().asItem()==Items.AIR,"Protected reader is inaccessible as item");
   h.assertTrue(Block.getDrops(reader,level,pos,null,null,new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(),"Reader has no drops");
   level.setBlockAndUpdate(pos.above(3),ProximaDecor.CORE.get().defaultBlockState());h.assertTrue(MonolithReaderBlock.hasCore(level,pos),"Reader detects nearby core");level.setBlockAndUpdate(pos.above(3),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
   var monolith=level.getStructureManager().get(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_ancient_monolith_r1")).orElseThrow();h.assertValueEqual(monolith.getSize().getX(),29,"Natural monolith width");
   for(var b:java.util.List.of(ProximaDecor.XENO_BENCH.get(),ProximaDecor.XENO_PORTAL.get(),ProximaDecor.XENO_VAT.get(),ProximaDecor.XENO_ANALYZER.get(),ProximaDecor.XENO_WINDOW.get(),ProximaDecor.XENO_DISPLAY.get(),ProximaDecor.XENO_CEILING.get())){var state=b.defaultBlockState();level.setBlockAndUpdate(pos,state);h.assertTrue(state.getDestroySpeed(level,pos)<0&&b.asItem()==Items.AIR,"Protected lab equipment");h.assertTrue(Block.getDrops(state,level,pos,null,null,new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(),"No technical equipment drops");}
   h.assertTrue(XenoAnalysisBlock.sample(new ItemStack(ProximaResources.RAW_XENOALLOY.get())).equals("alloy")&&XenoAnalysisBlock.sample(new ItemStack(ProximaResources.RESONANT_SHARD.get())).equals("resonant")&&XenoAnalysisBlock.sample(ItemStack.EMPTY).equals("idle"),"Sample classification");
   var lab=level.getStructureManager().get(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_xenotech_lab_r1")).orElseThrow();h.assertValueEqual(lab.getSize().getX(),31,"Lab width");
   var core=ProximaDecor.CORE.get().defaultBlockState();level.setBlockAndUpdate(pos,core);
   h.assertTrue(core.getDestroySpeed(level,pos)<0,"Technical core is unbreakable");
   h.assertTrue(Block.getDrops(core,level,pos,null,null,new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(),"Protected core has no drop");
   h.assertTrue(ProximaLandscape.landing(0,0)&&!ProximaLandscape.landing(200,200),"Landing clearance");
   h.assertTrue(ProximaLandscape.base(net.minecraft.world.level.block.Blocks.BLACKSTONE.defaultBlockState())&&!ProximaLandscape.base(dev.astralindustries.registry.Machines.PROXIMA_CRYSTAL_ORE.get().defaultBlockState()),"Do not modify ore");
   var vine=ProximaDecor.LUMINESCENT.get();var root=pos.above();var ceiling=root.above();
   level.setBlockAndUpdate(ceiling,net.minecraft.world.level.block.Blocks.BLACKSTONE.defaultBlockState());
   level.setBlockAndUpdate(root,vine.defaultBlockState().setValue(LuminescentVineBlock.HANG,1));
   level.setBlockAndUpdate(pos,vine.defaultBlockState().setValue(LuminescentVineBlock.HANG,2));
   level.setBlockAndUpdate(pos.below(),vine.defaultBlockState().setValue(LuminescentVineBlock.HANG,3));
   for(var q:java.util.List.of(root,pos,pos.below())){
     var state=level.getBlockState(q);
     h.assertTrue(state.is(vine)&&state.canSurvive(level,q)&&state.getLightEmission()==13,"Hanging vine segment is attached and luminous");
     var drops=Block.getDrops(state,level,q,null,null,new ItemStack(Items.NETHERITE_PICKAXE));
     h.assertTrue(drops.size()==1&&drops.getFirst().is(vine.asItem()),"Hanging segment returns same collectable");
   }
   level.setBlockAndUpdate(ceiling,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
   h.assertTrue(level.getBlockState(root).isAir()&&level.getBlockState(pos).isAir()&&level.getBlockState(pos.below()).isAir(),"Unsupported hanging chain detaches");
   h.succeed();
 }
}
