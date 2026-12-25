package dev.astralindustries.orbit;

import dev.astralindustries.registry.AstralContent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

public final class ObservatoryProgression {
    private ObservatoryProgression() {}

    public static int routeTier(String body) {
        return switch (body) {
            case "moon" -> 1; case "mars" -> 2; case "europa" -> 3; case "titan" -> 4;
            case "triton" -> 5; case "proxima_b" -> 6; default -> 0;
        };
    }

    public static Item navigationData(int tier) {
        return switch (tier) {
            case 1 -> AstralContent.NAV_DATA_MOON.get(); case 2 -> AstralContent.NAV_DATA_MARS.get();
            case 3 -> AstralContent.NAV_DATA_EUROPA.get(); case 4 -> AstralContent.NAV_DATA_TITAN.get();
            case 5 -> AstralContent.NAV_DATA_TRITON.get(); case 6 -> AstralContent.NAV_DATA_PROXIMA.get();
            default -> throw new IllegalArgumentException("Invalid route tier");
        };
    }

    public static Item upgradeMaterial(int tier) {
        return switch (tier) {
            case 2 -> AstralContent.LUNAR_ALLOY_PLATE.get();
            case 3 -> AstralContent.REFINED_MARTIAN_CRYSTAL.get();
            case 4 -> AstralContent.EUROPA_SALTS.get();
            case 5 -> AstralContent.REFINED_TITAN_COMPOUND.get();
            case 6 -> AstralContent.TRITON_CRYSTAL.get();
            default -> throw new IllegalArgumentException("Invalid upgrade tier");
        };
    }

    public static boolean visitedPrerequisite(Player player, int tier) {
        return tier == 1 || tier >= 2 && tier <= 6 && PlanetaryStations.hasVisited(player, SurveyTarget.values()[tier - 2]);
    }
}
