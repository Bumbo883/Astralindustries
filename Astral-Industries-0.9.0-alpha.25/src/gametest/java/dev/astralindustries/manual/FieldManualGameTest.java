package dev.astralindustries.manual;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class FieldManualGameTest {
    @SubscribeEvent public static void register(RegisterEvent e) {
        e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"field_manual_validation"),(Consumer<GameTestHelper>)FieldManualGameTest::test));
    }
    private static void test(GameTestHelper h) {
        var p=h.makeMockServerPlayerInLevel();
        var full=h.makeMockServerPlayerInLevel();
        FieldManualDelivery.join(p);
        h.assertValueEqual(p.getInventory().countItem(AstralContent.FIELD_MANUAL.get()),1,"first join must deliver one");
        FieldManualDelivery.join(p); FieldManualDelivery.request(p);
        h.assertValueEqual(p.getInventory().countItem(AstralContent.FIELD_MANUAL.get()),1,"repeat join/respawn duplicated manual");
        p.getInventory().clearContent();
        FieldManualDelivery.join(p);
        h.assertFalse(FieldManualDelivery.hasManual(p),"later login granted unwarranted duplicate");
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(AstralContent.FIELD_MANUAL.get()));
        FieldManualDelivery.request(p);
        h.assertValueEqual(p.getInventory().getNonEquipmentItems().stream().filter(i->i.is(AstralContent.FIELD_MANUAL.get())).count(),0L,"offhand manual duplicated");
        p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        FieldManualDelivery.request(p);
        h.assertValueEqual(p.getInventory().countItem(AstralContent.FIELD_MANUAL.get()),1,"respawn with no manual failed");
        // makeMockServerPlayerInLevel invokes a real login; reset only manual delivery state
        // to model a first login of a full-inventory legacy player.
        var persisted=full.getPersistentData().getCompoundOrEmpty(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        persisted.remove("astral_field_manual_received");persisted.remove("astral_field_manual_pending");
        full.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG,persisted);
        for(int i=0;i<36;i++)full.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        FieldManualDelivery.join(full);
        h.assertFalse(FieldManualDelivery.hasManual(full),"full inventory forcibly inserted manual");
        h.assertValueEqual(full.getInventory().countItem(Items.STONE),36*64,"full inventory lost items");
        full.getInventory().setItem(11,ItemStack.EMPTY);
        FieldManualDelivery.deliver(full);FieldManualDelivery.deliver(full);
        h.assertValueEqual(full.getInventory().countItem(AstralContent.FIELD_MANUAL.get()),1,"pending retry failed or duplicated");
        h.assertValueEqual(full.getInventory().countItem(Items.STONE),35*64,"retry altered other slots");
        h.assertValueEqual(FieldManualPages.ALL.stream().map(FieldManualPages.Page::chapter).distinct().count(),6L,"chapter missing");
        h.assertValueEqual(FieldManualPages.normalize("  ÓRBITA pressão  "),"orbita pressao","accent-insensitive search failed");
        for(var page:FieldManualPages.ALL)for(String id:page.items())h.assertFalse(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))).isEmpty(),"missing manual item: "+id);
        var recipeInput=net.minecraft.world.item.crafting.CraftingInput.of(3,1,java.util.List.of(new ItemStack(Items.BOOK),new ItemStack(Items.COPPER_INGOT),new ItemStack(Items.PAPER)));
        var recipe=h.getLevel().recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,recipeInput,h.getLevel());
        h.assertTrue(recipe.isPresent()&&recipe.get().value().assemble(recipeInput).is(AstralContent.FIELD_MANUAL.get()),"replacement recipe failed");
        var oldGrid=net.minecraft.world.item.crafting.CraftingInput.of(2,1,java.util.List.of(new ItemStack(Items.BOOK),new ItemStack(Items.COPPER_INGOT)));
        var oldRecipe=h.getLevel().recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,oldGrid,h.getLevel());
        h.assertFalse(oldRecipe.isPresent()&&oldRecipe.get().value().assemble(oldGrid).is(AstralContent.FIELD_MANUAL.get()),"old conflicting recipe still crafts manual");
        h.assertTrue(FieldManualRecipes.ALL.size()>=90,"recipe references missing");
        h.assertTrue(FieldManualRecipes.forItem("astral_industries:energy_cable_mk1").stream().allMatch(r->r.output().equals("astral_industries:energy_cable_mk1"))&&!FieldManualRecipes.forItem("astral_industries:energy_cable_mk1").isEmpty(),"direct cable recipe missing");
        h.assertTrue(FieldManualRecipes.forItem("astral_industries:navigation_data_moon").isEmpty(),"navigation data should be exported, not craftable");
        var charts=FieldManualPages.ALL.stream().filter(pg->pg.id().equals("charts")).findFirst().orElseThrow();
        h.assertValueEqual(charts.chapter(),1,"navigation tutorial must precede flight");
        h.assertTrue(charts.items().contains("astral_industries:optical_telescope")&&FieldManualRecipes.forPage(charts).stream().anyMatch(r->r.output().equals("astral_industries:optical_telescope")),"Optical telescope reference and recipe must be accessible in charts");
        h.assertFalse(dev.astralindustries.registry.StructureCatalogVisibility.isHidden(dev.astralindustries.registry.Machines.LUNAR_ILMENITE_ORE.get()),"Lunar ilmenite ore should remain visible in the shared JEI catalog");
        h.assertTrue(charts.items().contains("astral_industries:navigation_data_moon")&&!FieldManualRecipes.forItem("astral_industries:radio_observatory").isEmpty()&&!FieldManualRecipes.forItem("astral_industries:lunar_chart").isEmpty(),"navigation tutorial reference missing");
        for(var r:FieldManualRecipes.ALL){
            h.assertFalse(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(r.output()))).isEmpty(),"missing recipe output "+r.output());
            for(String id:r.inputs())if(!id.isEmpty())h.assertFalse(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))).isEmpty(),"missing recipe input "+id);
        }
        var v=new net.minecraft.world.phys.Vec3(1,.3,0);
        var u=new net.minecraft.world.phys.Vec3(0,.3,1);
        var rotated=dev.astralindustries.orbit.CelestialCatalog.rotateOverworldStarfield(v,6000L);
        var rotatedU=dev.astralindustries.orbit.CelestialCatalog.rotateOverworldStarfield(u,6000L);
        h.assertTrue(rotated.distanceTo(new net.minecraft.world.phys.Vec3(0,.3,1))<1e-8,"starfield quarter-turn differs from distant body");
        h.assertTrue(Math.abs(rotated.dot(rotatedU)-v.dot(u))<1e-8,"rotation altered relative celestial separation");
        h.assertTrue(dev.astralindustries.orbit.CelestialCatalog.rotateOverworldStarfield(v,24000L).distanceTo(v)<1e-8,"starfield day turn not cyclic");
        var hidden=dev.astralindustries.registry.StructureCatalogVisibility.hiddenStacks();
        h.assertValueEqual(hidden.stream().map(ItemStack::getItem).distinct().count(),(long)hidden.size(),"hidden catalog contains duplicate item");
        h.assertTrue(hidden.stream().anyMatch(st->st.is(dev.astralindustries.proxima.ProximaDecor.OUTPOST_HULL.get().asItem())),"Proxima scenery missing from shared hidden catalog");
        h.assertFalse(hidden.stream().anyMatch(st->st.is(dev.astralindustries.proxima.ProximaResources.XENOALLOY_ORE.get().asItem())||st.is(dev.astralindustries.proxima.ProximaResources.RESONANT_CLUSTER.get().asItem())||st.is(AstralContent.NAV_DATA_MOON.get())||st.is(AstralContent.PRESSURE_CHESTPLATE.get())||st.is(AstralContent.FIELD_MANUAL.get())||st.is(dev.astralindustries.registry.Machines.RADIO_OBSERVATORY.get().asItem())||st.is(dev.astralindustries.registry.Machines.ORBITAL_OBSERVATORY.get().asItem())),"progression item hidden");
        h.succeed();
    }
}
