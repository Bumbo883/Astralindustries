package dev.astralindustries.rocket;

import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum RocketAssemblyRecipe {
    T1(1, "modular_rocket"), T2(1, "rocket_tier_2"), CARGO(1, "cargo_rocket"),
    T3(2, "rocket_tier_3"), T4(2, "rocket_tier_4"), T5(3, "rocket_tier_5"), T6(3, "interstellar_rocket"),
    INTERSTELLAR_CARGO(3, "interstellar_cargo_rocket"), DEEP_SPACE_CARGO(2, "deep_space_cargo_rocket");

    public static final int INPUT_ROWS = 4;
    public static final int INPUT_COUNT = 2 * INPUT_ROWS;
    private final int benchLevel;
    private final String id;

    RocketAssemblyRecipe(int benchLevel, String id) {
        this.benchLevel = benchLevel;
        this.id = id;
    }

    public int benchLevel() { return benchLevel; }
    public String id() { return id; }
    public Component label() { return Component.translatable("screen.astral_industries.assembly." + id); }

    public ItemStack output() {
        return new ItemStack(switch (this) {
            case T1 -> AstralContent.MODULAR_ROCKET.get();
            case T2 -> AstralContent.ROCKET_TIER_2.get();
            case CARGO -> AstralContent.CARGO_ROCKET.get();
            case T3 -> AstralContent.ROCKET_TIER_3.get();
            case T4 -> AstralContent.ROCKET_TIER_4.get();
            case T5 -> AstralContent.ROCKET_TIER_5.get();
            case T6 -> AstralContent.INTERSTELLAR_ROCKET.get();
            case INTERSTELLAR_CARGO -> AstralContent.INTERSTELLAR_CARGO_ROCKET.get();
            case DEEP_SPACE_CARGO -> AstralContent.DEEP_SPACE_CARGO_ROCKET.get();
        });
    }

    public ItemStack requirement(int slot) {
        if (this == T1) return tierOneRequirement(slot);
        return switch (slot) {
            case 0 -> new ItemStack(AstralContent.ROCKET_HULL.get());
            case 1 -> new ItemStack(AstralContent.ROCKET_ENGINE.get());
            case 2 -> new ItemStack(this == T4 || this == T5 || this == T6 || this == INTERSTELLAR_CARGO ? AstralContent.CRYOGENIC_TANK.get() : AstralContent.ROCKET_TANK.get());
            case 3 -> new ItemStack(switch (this) {
                case T1 -> AstralContent.NAVIGATION_CORE.get();
                case T2 -> AstralContent.CALIBRATED_NAVIGATION_CORE.get();
                case CARGO -> AstralContent.ADVANCED_CIRCUIT.get();
                case T3, T4, T5, DEEP_SPACE_CARGO -> AstralContent.ORBITAL_NAVIGATION_CORE.get();
                case T6, INTERSTELLAR_CARGO -> AstralContent.ADVANCED_PROPULSION_CORE.get();
            });
            case 4 -> switch (this) {
                case T1 -> ItemStack.EMPTY;
                case CARGO -> new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get(), 2);
                case T2 -> new ItemStack(AstralContent.ILMENITE_ALLOY_PLATE.get(), 4);
                case T3, T4, T6 -> new ItemStack(AstralContent.ILMENITE_ALLOY_PLATE.get(), 2);
                case T5 -> new ItemStack(AstralContent.ILMENITE_ALLOY_PLATE.get());
                case INTERSTELLAR_CARGO -> new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get(), 2);
                case DEEP_SPACE_CARGO -> new ItemStack(AstralContent.MARTIAN_TITANIUM.get(), 4);
            };
            case 5 -> switch (this) {
                case T1 -> ItemStack.EMPTY;
                case T2, T3 -> new ItemStack(AstralContent.ADVANCED_CIRCUIT.get());
                case CARGO, INTERSTELLAR_CARGO, DEEP_SPACE_CARGO -> new ItemStack(Items.CHEST);
                case T4 -> new ItemStack(AstralContent.NAVIGATION_CORE.get());
                case T5, T6 -> new ItemStack(Machines.PRESSURE_CONTROLLER.get());
            };
            case 6 -> switch (this) {
                case T1, T3, T4 -> ItemStack.EMPTY;
                case T2 -> new ItemStack(AstralContent.LUNAR_ALLOY_PLATE.get(), 4);
                case CARGO -> new ItemStack(AstralContent.INDUSTRIAL_FRAME.get(), 2);
                case T5, T6 -> new ItemStack(AstralContent.REFINED_TITAN_COMPOUND.get());
                case INTERSTELLAR_CARGO -> new ItemStack(AstralContent.PROXIMA_STABILIZATION_COMPONENT.get(), 2);
                case DEEP_SPACE_CARGO -> new ItemStack(AstralContent.REFINED_MARTIAN_CRYSTAL.get(), 4);
            };
            case 7 -> this == T3 || this == T4 || this == T5 || this == T6 || this == INTERSTELLAR_CARGO || this == DEEP_SPACE_CARGO ? new ItemStack(AstralContent.ENERGY_CELL.get(), 2) : ItemStack.EMPTY;
            default -> throw new IndexOutOfBoundsException(slot);
        };
    }

    private static ItemStack tierOneRequirement(int slot) {
        // The column pairs follow the nose, fuselage, propulsion and tail rows in the bench.
        return switch (slot) {
            case 0 -> new ItemStack(AstralContent.ROCKET_COCKPIT.get());
            case 1 -> new ItemStack(AstralContent.ROCKET_HULL.get());
            case 2 -> new ItemStack(AstralContent.ROCKET_ENGINE.get());
            case 3 -> new ItemStack(AstralContent.ROCKET_TAIL.get());
            case 4 -> new ItemStack(AstralContent.NAVIGATION_CORE.get());
            case 5 -> new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get(), 2);
            case 6 -> new ItemStack(AstralContent.ROCKET_TANK.get());
            case 7 -> new ItemStack(AstralContent.INDUSTRIAL_FRAME.get());
            default -> throw new IndexOutOfBoundsException(slot);
        };
    }

    public boolean matches(Container inputs) {
        for (int slot = 0; slot < INPUT_COUNT; slot++) {
            ItemStack need = requirement(slot);
            ItemStack actual = inputs.getItem(slot);
            if (need.isEmpty() ? !actual.isEmpty() : !actual.is(need.getItem()) || actual.getCount() < need.getCount()) {
                return false;
            }
        }
        return true;
    }
}
