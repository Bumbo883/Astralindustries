package dev.astralindustries.industrial;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Portable industrial fluid container. Deposits and fuel pools remain machine-extracted only. */
public final class IndustrialBucketItem extends BucketItem {
    public IndustrialBucketItem(Fluid fluid, Properties properties) { super(fluid, properties); }

    @Override
    public boolean emptyContents(@Nullable LivingEntity user, Level level, BlockPos pos,
            @Nullable BlockHitResult hit, @Nullable ItemStack item) {
        return false; // These fluids are transferred to capability-aware containers, not placed as terrain.
    }
}