package dev.astralindustries.orbit;

import com.mojang.serialization.Codec;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.rocket.FlightSite;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum SurveyTarget implements StringRepresentable {
    MOON(FlightSite.MOON, 1, 0),
    MARS(FlightSite.MARS, 1, 3),
    EUROPA(FlightSite.EUROPA, 2, 6),
    TITAN(FlightSite.TITAN, 2, 9),
    TRITON(FlightSite.TRITON, 3, 12), PROXIMA_B(FlightSite.PROXIMA_B, 3, 18), EVENTIDE(FlightSite.EVENTIDE,3,24);

    public static final Codec<SurveyTarget> CODEC = StringRepresentable.fromEnum(SurveyTarget::values);
    public static final int REGION = 96;
    private final FlightSite site;
    private final int tier;
    private final int surcharge;

    SurveyTarget(FlightSite site, int tier, int surcharge) {
        this.site = site;
        this.tier = tier;
        this.surcharge = surcharge;
    }

    public FlightSite site() { return site; }
    public Component label() { return site.label(); }
    public int tier() { return tier; }
    public int fuelSurcharge() { return surcharge; }
    public boolean hasSurfaceRelay() { return this != PROXIMA_B && this != EVENTIDE; }
    @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

    public static SurveyTarget at(FlightSite site) {
        for (var target : values()) if (target.site == site) return target;
        return null;
    }

    public BlockPos siteCenter(long seed, int regionX, int regionZ) {
        var random = RandomSource.create(seed ^ ((ordinal() + 1L) * 0x9E3779B97F4A7C15L)
                ^ (regionX * 341873128712L + regionZ * 132897987541L));
        int x = regionX * REGION + (1 + random.nextInt(4)) * 16 + 8;
        int z = regionZ * REGION + (1 + random.nextInt(4)) * 16 + 8;
        return new BlockPos(x, 0, z);
    }

    public BlockPos roverSite(long seed, int deployedRovers) {
        return roverSite(seed, deployedRovers, 0);
    }

    public BlockPos roverSite(long seed, int deployedRovers, int offset) {
        int index = Math.floorMod(deployedRovers - 1 + offset, 64);
        int regionX = 2 + (index & 1);
        int regionZ = 2 + ((index >> 1) & 1);
        int band = index >> 2;
        if (band > 0) {
            int distance = 2 + (band - 1) / 4 * 2;
            switch ((band - 1) % 4) {
                case 0 -> regionX += distance;
                case 1 -> regionZ += distance;
                case 2 -> regionX -= distance;
                default -> regionZ -= distance;
            }
        }
        return siteCenter(seed, regionX, regionZ);
    }

    public Item resource(int tier) {
        return switch (this) {
            case MOON -> tier == 1 ? Items.RAW_IRON : tier == 2 ? AstralContent.LUNAR_CRYSTAL.get() : AstralContent.LUNAR_ICE.get();
            case MARS -> tier == 1 ? AstralContent.MARTIAN_HEMATITE.get() : tier == 2 ? Items.RAW_COPPER : AstralContent.MARTIAN_CRYSTAL.get();
            case EUROPA -> tier == 1 ? Items.PACKED_ICE : tier == 2 ? Items.BLUE_ICE : AstralContent.EUROPA_SALTS.get();
            case TITAN -> tier == 1 ? Items.RAW_IRON : tier == 2 ? Items.RAW_COPPER : AstralContent.TITAN_COMPOUND.get();
            case TRITON -> tier == 1 ? Items.PACKED_ICE : tier == 2 ? Items.QUARTZ : AstralContent.TRITON_CRYSTAL.get();
            case EVENTIDE -> tier==1?dev.astralindustries.eventide.EventideContent.ABYSSAL_MINERAL.get():dev.astralindustries.eventide.EventideContent.GRAVITATIONAL_CRYSTAL.get();
            case PROXIMA_B -> tier == 1 ? Items.AMETHYST_BLOCK : tier == 2 ? dev.astralindustries.proxima.ProximaResources.RAW_XENOALLOY.get() : AstralContent.PROXIMA_CRYSTAL.get();
        };
    }

    public Item roverReward() {
        return switch (this) {
            case MOON -> AstralContent.LUNAR_CRYSTAL.get();
            case MARS -> AstralContent.MARTIAN_HEMATITE.get();
            case EUROPA -> Items.PACKED_ICE;
            case TITAN -> Items.RAW_IRON;
            case TRITON -> Items.PACKED_ICE;
            case PROXIMA_B -> dev.astralindustries.proxima.ProximaResources.RESONANT_SHARD.get();
            case EVENTIDE -> dev.astralindustries.eventide.EventideContent.ABYSSAL_MINERAL.get();
        };
    }
}
