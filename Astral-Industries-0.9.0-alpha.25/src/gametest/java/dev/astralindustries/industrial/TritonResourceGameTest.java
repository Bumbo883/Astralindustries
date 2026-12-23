package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class TritonResourceGameTest {
    @SubscribeEvent static void register(RegisterEvent event){
        event.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"triton_resources"),
                (Consumer<GameTestHelper>)TritonResourceGameTest::test));
    }
    static void assertRecipe(GameTestHelper h,CraftingInput input,net.minecraft.world.item.Item target,int count){
        var level=h.getLevel();
        var recipe=level.recipeAccess().getRecipeFor(RecipeType.CRAFTING,input,level);
        h.assertTrue(recipe.isPresent(),"Recipe exists for "+target);
        var stack=recipe.orElseThrow().value().assemble(input);
        h.assertTrue(stack.is(target)&&stack.getCount()==count,"Expected result "+target+" x"+count);
    }
    static void test(GameTestHelper h){
        var diamond=new ItemStack(Items.DIAMOND_PICKAXE);var netherite=new ItemStack(Items.NETHERITE_PICKAXE);
        for(var block:List.of(TritonResources.NITROGEN_DEPOSIT.get(),TritonResources.SUPERCONDUCTOR_ORE.get())){
            h.assertTrue(!diamond.isCorrectToolForDrops(block.defaultBlockState())&&netherite.isCorrectToolForDrops(block.defaultBlockState()),"Netherite tier");
        }
        assertRecipe(h,CraftingInput.of(2,2,List.of(new ItemStack(AstralContent.ROCKET_FUEL.get()),new ItemStack(TritonResources.FROZEN_NITROGEN.get()),new ItemStack(Items.COPPER_INGOT),ItemStack.EMPTY)),AstralContent.CRYOGENIC_FUEL.get(),2);
        assertRecipe(h,CraftingInput.of(2,2,List.of(new ItemStack(AstralContent.ROCKET_FUEL.get()),new ItemStack(Machines.EUROPA_ICE.get().asItem()),new ItemStack(Items.COPPER_INGOT),ItemStack.EMPTY)),AstralContent.CRYOGENIC_FUEL.get(),2);
        assertRecipe(h,CraftingInput.of(2,2,List.of(new ItemStack(TritonResources.SUPERCONDUCTOR.get()),new ItemStack(TritonResources.SUPERCONDUCTOR.get()),new ItemStack(Items.COPPER_INGOT),ItemStack.EMPTY)),TritonResources.COIL.get(),1);
        var plate=new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get());var crystal=new ItemStack(AstralContent.TRITON_CRYSTAL.get());var titan=new ItemStack(AstralContent.REFINED_TITAN_COMPOUND.get());var frame=new ItemStack(AstralContent.INDUSTRIAL_FRAME.get());
        assertRecipe(h,CraftingInput.of(3,3,List.of(plate,crystal,plate,titan,frame,new ItemStack(TritonResources.COIL.get()),plate,crystal,plate)),AstralContent.DYSON_SEGMENT.get(),1);
        assertRecipe(h,CraftingInput.of(3,3,List.of(plate,crystal,plate,titan,frame,titan,plate,crystal,plate)),AstralContent.DYSON_SEGMENT.get(),1);
        h.assertTrue(!TritonResources.active(0)&&!TritonResources.active(59)&&TritonResources.active(60)&&TritonResources.active(79)&&!TritonResources.active(80),"Three-second warning before brief eruption");
        h.assertValueEqual(TritonResources.warningSeconds(0),3,"Warning starts at three seconds");
        h.assertValueEqual(TritonResources.warningSeconds(59),1,"Last warning second");
        h.assertValueEqual(TritonResources.warningSeconds(60),0,"No countdown in active release");
        var counts=new EnumMap<TritonResources.Kind,Integer>(TritonResources.Kind.class);
        for(int z=-50;z<=50;z++)for(int x=-50;x<=50;x++){
            var kind=TritonResources.candidate(42,x,z);if(kind==null)continue;counts.merge(kind,1,Integer::sum);
            if(kind==TritonResources.Kind.GEYSER)for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++)
                h.assertTrue(!TritonResources.rawCandidate(42,x+dx,z+dz,TritonResources.Kind.NITROGEN)&&!TritonResources.rawCandidate(42,x+dx,z+dz,TritonResources.Kind.SUPERCONDUCTOR),"No geyser beside resource area");
        }
        for(var kind:TritonResources.Kind.values())h.assertTrue(counts.getOrDefault(kind,0)>0,"Candidates exist "+kind);
        BlockPos base=h.absolutePos(new BlockPos(3,3,3));var world=h.getLevel();
        for(var kind:TritonResources.Kind.values()){
            for(int z=-2;z<=2;z++)for(int x=-2;x<=2;x++){
                world.setBlockAndUpdate(base.offset(x,0,z),Blocks.BLUE_ICE.defaultBlockState());
                world.setBlockAndUpdate(base.offset(x,1,z),Blocks.AIR.defaultBlockState());
                world.setBlockAndUpdate(base.offset(x,2,z),Blocks.AIR.defaultBlockState());
            }
            world.setBlockAndUpdate(base.offset(2,0,2),Machines.TRITON_CRYSTAL_ORE.get().defaultBlockState());
            h.assertTrue(!TritonResources.generate(world,base,kind),"Ores must be protected");
            h.assertTrue(world.getBlockState(base.offset(2,0,2)).is(Machines.TRITON_CRYSTAL_ORE.get()),"Ore remains");
            world.setBlockAndUpdate(base.offset(2,0,2),Blocks.BLUE_ICE.defaultBlockState());
            h.assertTrue(TritonResources.generate(world,base,kind),"Fixture deposits "+kind);
            var expected=switch(kind){case NITROGEN->TritonResources.NITROGEN_DEPOSIT.get();case SUPERCONDUCTOR->TritonResources.SUPERCONDUCTOR_ORE.get();case GEYSER->TritonResources.VENT.get();};
            h.assertTrue(world.getBlockState(base.above()).is(expected),"Correct central marker");
        }
        h.succeed();
    }
}
