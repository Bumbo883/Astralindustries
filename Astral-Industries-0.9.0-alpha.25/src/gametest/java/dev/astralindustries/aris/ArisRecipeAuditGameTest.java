package dev.astralindustries.aris;
import com.google.gson.*;
import dev.astralindustries.AstralIndustries;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisRecipeAuditGameTest {
 @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.TEST_FUNCTION,r->r.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"astral_crafting_collision_audit"),(Consumer<GameTestHelper>)ArisRecipeAuditGameTest::audit));}
 static ItemStack item(String s){return s.isEmpty()?ItemStack.EMPTY:new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(s)));}
 private static void audit(GameTestHelper h){
  var l=h.getLevel();var mgr=l.getServer().getRecipeManager();var resources=l.getServer().getResourceManager().listResources("recipe",id->id.getNamespace().equals(AstralIndustries.MOD_ID)&&id.getPath().endsWith(".json"));
  int shaped=0,shapeless=0,processes=0,checks=0;
  for(var entry:resources.entrySet()){
   JsonObject j;try(var reader=entry.getValue().openAsReader()){j=JsonParser.parseReader(reader).getAsJsonObject();}catch(Exception e){throw new RuntimeException(e);}
   String type=j.get("type").getAsString(), path=entry.getKey().getPath();
   Identifier expected=Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,path.substring(7,path.length()-5));
   if((type.equals("minecraft:crafting_shaped")||type.equals("astral_industries:battery_upgrade"))){
    shaped++;var pat=j.getAsJsonArray("pattern");var key=j.getAsJsonObject("key");int w=pat.get(0).getAsString().length(),height=pat.size();
    for(boolean mirrored:new boolean[]{false,true}){var cells=new ArrayList<ItemStack>();for(var row:pat){String s=row.getAsString();for(int col=0;col<w;col++){char c=s.charAt(mirrored?w-1-col:col);cells.add(c==' '?ItemStack.EMPTY:item(key.get(String.valueOf(c)).getAsString()));}}
     check(h,mgr,expected,CraftingInput.of(w,height,cells));checks++;}
   }else if(type.equals("minecraft:crafting_shapeless")){
    shapeless++;var cells=new ArrayList<ItemStack>();for(var x:j.getAsJsonArray("ingredients"))cells.add(item(x.getAsString()));while(cells.size()<9)cells.add(ItemStack.EMPTY);check(h,mgr,expected,CraftingInput.of(3,3,cells));checks++;
   }else processes++;
  }
  h.assertValueEqual(shaped,105,"all shaped recipes audited");h.assertValueEqual(shapeless,10,"all shapeless recipes audited including field manual");h.assertValueEqual(processes,22,"all process recipe resources present");
  com.mojang.logging.LogUtils.getLogger().info("ASTRAL RECIPE AUDIT PASS shaped={} mirrored={} shapeless={} native recipes scanned={} processResources={}",shaped,shaped,shapeless,mgr.getRecipes().size(),processes);h.succeed();
 }
 private static void check(GameTestHelper h,RecipeManager mgr,Identifier expected,CraftingInput in){
  var matches=new ArrayList<Identifier>();for(var holder:mgr.getRecipes())if(holder.value() instanceof CraftingRecipe c&&c.matches(in,h.getLevel()))matches.add(holder.id().identifier());
  h.assertTrue(matches.size()==1&&matches.get(0).equals(expected),"Craft collision for "+expected+": "+matches);
  var selected=mgr.getRecipeFor(RecipeType.CRAFTING,in,h.getLevel()).orElseThrow();h.assertValueEqual(selected.id().identifier(),expected,"Runtime selected wrong recipe");
 }
}
