package dev.astralindustries.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Structure scenery stays registered and obtainable through its existing world/drop rules.
 * One catalog policy is shared by the creative tab and JEI. */
public final class StructureCatalogVisibility {
    private StructureCatalogVisibility() {}
    private static class Hidden {
        private static final Set<Item> ITEMS = items();
        private static Set<Item> items() {
            List<DeferredBlock<? extends Block>> blocks = new ArrayList<>();
            blocks.addAll(dev.astralindustries.industrial.VaultSecurity.creativeBlocks());
            blocks.add(dev.astralindustries.proxima.ProximaDecor.CORE);
            blocks.addAll(dev.astralindustries.moon.LunarDecor.collectible());
            blocks.addAll(dev.astralindustries.mars.MarsDecor.collectible());
            blocks.addAll(dev.astralindustries.europa.EuropaDecor.collectible());
            blocks.addAll(dev.astralindustries.industrial.TitanDecor.collectible());
            blocks.addAll(dev.astralindustries.industrial.TritonDecor.collectible());
            blocks.addAll(dev.astralindustries.proxima.ProximaDecor.collectible());
            return blocks.stream().map(b->b.get().asItem()).filter(i->i!=net.minecraft.world.item.Items.AIR).collect(Collectors.toUnmodifiableSet());
        }
    }
    public static boolean isHidden(Block block) { return Hidden.ITEMS.contains(block.asItem()); }
    public static List<ItemStack> hiddenStacks() { return Hidden.ITEMS.stream().map(ItemStack::new).toList(); }
}