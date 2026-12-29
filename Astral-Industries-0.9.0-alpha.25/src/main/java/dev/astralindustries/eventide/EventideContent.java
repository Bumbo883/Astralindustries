package dev.astralindustries.eventide;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredItem;
public final class EventideContent {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(AstralIndustries.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredBlock<EventideTerminalBlock> TERMINAL=BLOCKS.registerBlock("eventide_recovery_terminal",EventideTerminalBlock::new,p->p.strength(-1,3600000).noLootTable().lightLevel(s->7));
    public static final net.neoforged.neoforge.registries.DeferredBlock<Block> SUNFLOWER=BLOCKS.registerSimpleBlock("eventide_potted_sunflower",p->p.strength(.2f).noOcclusion().noCollision().noLootTable().sound(net.minecraft.world.level.block.SoundType.GRASS));
    public static final DeferredItem<Item> ABYSSAL_MINERAL=AstralContent.ITEMS.registerSimpleItem("eventide_abyssal_mineral",p->p);
    public static final DeferredItem<Item> GRAVITATIONAL_CRYSTAL=AstralContent.ITEMS.registerSimpleItem("eventide_gravitational_crystal",p->p);
    public static final DeferredItem<Item> NEURAL_FRAGMENT=AstralContent.ITEMS.registerSimpleItem("eventide_neural_fragment",p->p.stacksTo(1));
    public static final DeferredItem<Item> NAVIGATION_FRAGMENT=AstralContent.ITEMS.registerSimpleItem("eventide_navigation_fragment",p->p.stacksTo(1)); public static final DeferredItem<Item> INDUSTRIAL_FRAGMENT=AstralContent.ITEMS.registerSimpleItem("eventide_industrial_fragment",p->p.stacksTo(1)); public static final DeferredItem<Item> ENERGY_FRAGMENT=AstralContent.ITEMS.registerSimpleItem("eventide_energy_fragment",p->p.stacksTo(1)); public static final List<String> IDS=List.of("aris_ai_core","aris_robotic_chassis","aris_autonomous_power_core","aris_mobility_module","aris_neural_memory_unit");
    private static final List<DeferredItem<EventidePartItem>> PARTS=IDS.stream().map(id->AstralContent.ITEMS.registerItem(id,EventidePartItem::new,p->p.stacksTo(1))).toList();
    public static void register(IEventBus bus){BLOCKS.register(bus);}
    public static Item part(int i){return PARTS.get(i).get();}
    public static ItemStack issued(UUID owner,int i,int serial){
        var s=new ItemStack(part(i));var tag=new CompoundTag();tag.putString("eventide_owner",owner.toString());tag.putInt("eventide_serial",serial);s.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));return s;
    }
    public static ItemStack neuralFragment(UUID owner,int serial){var s=new ItemStack(NEURAL_FRAGMENT.get());var tag=new CompoundTag();tag.putString("eventide_neural_owner",owner.toString());tag.putInt("eventide_neural_serial",serial);s.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));return s;}
    public static boolean matchesNeural(ItemStack s,UUID owner,int serial){if(serial<1||!s.is(NEURAL_FRAGMENT.get()))return false;var tag=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();return owner.toString().equals(tag.getStringOr("eventide_neural_owner",""))&&serial==tag.getIntOr("eventide_neural_serial",0);}
    public static ItemStack navigationFragment(UUID owner,int serial){var s=new ItemStack(NAVIGATION_FRAGMENT.get());var tag=new CompoundTag();tag.putString("eventide_navigation_owner",owner.toString());tag.putInt("eventide_navigation_serial",serial);s.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));return s;}
    public static boolean matchesNavigation(ItemStack s,UUID owner,int serial){if(serial<1||!s.is(NAVIGATION_FRAGMENT.get()))return false;var tag=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();return owner.toString().equals(tag.getStringOr("eventide_navigation_owner",""))&&serial==tag.getIntOr("eventide_navigation_serial",0);}
    public static ItemStack industrialFragment(UUID owner,int serial){var s=new ItemStack(INDUSTRIAL_FRAGMENT.get());var tag=new CompoundTag();tag.putString("eventide_industrial_owner",owner.toString());tag.putInt("eventide_industrial_serial",serial);s.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));return s;}
    public static boolean matchesIndustrial(ItemStack s,UUID owner,int serial){if(serial<1||!s.is(INDUSTRIAL_FRAGMENT.get()))return false;var tag=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();return owner.toString().equals(tag.getStringOr("eventide_industrial_owner",""))&&serial==tag.getIntOr("eventide_industrial_serial",0);}
    public static ItemStack energyFragment(UUID owner,int serial){var s=new ItemStack(ENERGY_FRAGMENT.get());var tag=new CompoundTag();tag.putString("eventide_energy_owner",owner.toString());tag.putInt("eventide_energy_serial",serial);s.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));return s;}
    public static boolean matchesEnergy(ItemStack s,UUID owner,int serial){if(serial<1||!s.is(ENERGY_FRAGMENT.get()))return false;var tag=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();return owner.toString().equals(tag.getStringOr("eventide_energy_owner",""))&&serial==tag.getIntOr("eventide_energy_serial",0);}
    public static boolean matches(ItemStack s,UUID owner,int index,int serial){
        if(serial<1||!s.is(part(index)))return false;
        var tag=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        return owner.toString().equals(tag.getStringOr("eventide_owner",""))&&tag.getIntOr("eventide_serial",0)==serial;
    }
}