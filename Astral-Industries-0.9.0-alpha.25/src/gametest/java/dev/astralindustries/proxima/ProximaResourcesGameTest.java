package dev.astralindustries.proxima;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.PlanetaryMiningRules;
import dev.astralindustries.rocket.FlightSite;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ProximaResourcesGameTest {
 @SubscribeEvent static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_exotic_resources"),(Consumer<GameTestHelper>)ProximaResourcesGameTest::test));}
 static void test(GameTestHelper h){
   var l=h.getLevel();var pos=h.absolutePos(new BlockPos(1,2,1));var n=new ItemStack(Items.NETHERITE_PICKAXE);var d=new ItemStack(Items.DIAMOND_PICKAXE);
   for(var b:List.of(ProximaResources.XENOALLOY_ORE.get(),ProximaResources.RESONANT_CLUSTER.get())){
     var s=b.defaultBlockState();h.assertTrue(n.isCorrectToolForDrops(s)&&!d.isCorrectToolForDrops(s),"Netherite minimum");
     h.assertTrue(PlanetaryMiningRules.requiredTier(s,FlightSite.PROXIMA_B.dimension())==PlanetaryMiningRules.Tier.NETHERITE,"Planetary rule");
     l.setBlockAndUpdate(pos,s);var drops=Block.getDrops(s,l,pos,null,null,n);
     var expected=b==ProximaResources.XENOALLOY_ORE.get()?ProximaResources.RAW_XENOALLOY.get():ProximaResources.RESONANT_SHARD.get();
     h.assertTrue(drops.size()==1&&drops.getFirst().is(expected)&&drops.getFirst().getCount()==1,"One material, not decorative block");
   }
   var raw=new SingleRecipeInput(new ItemStack(ProximaResources.RAW_XENOALLOY.get()));
   var smelt=l.recipeAccess().getRecipeFor(RecipeType.SMELTING,raw,l).orElseThrow().value().assemble(raw);
   var blast=l.recipeAccess().getRecipeFor(RecipeType.BLASTING,raw,l).orElseThrow().value().assemble(raw);
   h.assertTrue(smelt.is(ProximaResources.XENOALLOY_INGOT.get())&&blast.is(ProximaResources.XENOALLOY_INGOT.get())&&smelt.getCount()==1&&blast.getCount()==1,"Raw ore refines 1:1");
   h.assertTrue(!ProximaDecor.collectible().contains(ProximaResources.RESONANT_CLUSTER)&&ProximaDecor.collectible().size()==19,"Decorative crystal remains separate");
   h.succeed();
 }
}