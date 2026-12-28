package dev.astralindustries.industrial;
import dev.astralindustries.AstralIndustries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.*;
import java.util.function.Consumer;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class MaintenanceRecipesGameTest{
 @SubscribeEvent static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.parse("astral_industries:maintenance_recipe_progression"),(Consumer<GameTestHelper>)MaintenanceRecipesGameTest::run));}
 static ItemStack it(String id){return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id.contains(":")?id:"astral_industries:"+id)));}
 static void result(GameTestHelper h,CraftingInput input,String expected){var r=h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel());h.assertTrue(r.isPresent(),"Expected crafting recipe "+expected);h.assertTrue(r.get().value().assemble(input).is(it(expected).getItem()),"Unexpected result for "+expected);}
 static CraftingInput grid(String s){var keys=Map.of('C',"minecraft:copper_ingot",'G',"minecraft:glass_pane",'P',"aerospace_plate",'F',"industrial_frame",'I',"minecraft:iron_ingot",'R',"basic_circuit");return CraftingInput.of(3,3,s.chars().mapToObj(c->it(keys.get((char)c))).toList());}
 static void run(GameTestHelper h){
  result(h,grid("CGCPFPIRI"),"mission_control");result(h,grid("CGCPRPIFI"),"cargo_launch_control");
  result(h,CraftingInput.of(2,2,List.of(it("europa_salts"),it("structural_alloy_plate"),it("advanced_circuit"),it("europa_salts"))),"pressure_module");
  var missing=CraftingInput.of(2,2,List.of(it("europa_salts"),it("structural_alloy_plate"),it("advanced_circuit"),ItemStack.EMPTY));
  h.assertTrue(h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING,missing,h.getLevel()).isEmpty(),"Missing salt must not craft module");
  result(h,CraftingInput.of(2,1,List.of(it("thermal_chestplate"),it("pressure_module"))),"pressurized_thermal_chestplate");h.succeed();
 }
}
