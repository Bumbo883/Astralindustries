package dev.astralindustries.rocket;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class RocketAssemblyGameTest {
    private static final int OUTPUT = RocketAssemblyMenu.RESULT_SLOT;
    private static final int FIRST_PLAYER_SLOT = OUTPUT + 1;
    private static final int PLAYER_INVENTORY_SIZE = 36;

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "rocket_assembly"),
                        (Consumer<GameTestHelper>) RocketAssemblyGameTest::assemble));
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "rocket_sneak_binding"),
                        (Consumer<GameTestHelper>) RocketAssemblyGameTest::bindRoute));
    }

    private static void bindRoute(GameTestHelper helper) {
        BlockPos pad = new BlockPos(2, 2, 2);
        helper.setBlock(pad, Machines.ROCKET_LAUNCH_PAD.get());
        BlockPos target = helper.absolutePos(pad);
        var player = helper.makeMockServerPlayerInLevel();
        var rocket = new ItemStack(AstralContent.MODULAR_ROCKET.get());
        RocketItem.setFuelLevel(rocket, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, rocket);
        player.setShiftKeyDown(true);
        var hit = new BlockHitResult(Vec3.atCenterOf(target), Direction.UP, target, false);
        var context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);

        helper.assertTrue(rocket.useOn(context).consumesAction(), "Sneak-use must consume the item interaction");
        String localRoute = player.level().dimension().identifier() + "|" + target.getX()
                + "|" + target.getY() + "|" + target.getZ();
        helper.assertValueEqual(RocketItem.destination(rocket), localRoute, "The pad destination must be saved");

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AstralContent.LUNAR_CHART.get()));
        helper.assertTrue(rocket.useOn(context).consumesAction(), "Sneak-use with a lunar chart must link the Moon");
        helper.assertValueEqual(RocketItem.destination(rocket), "astral_industries:moon|0|0|0", "Lunar chart destination");
        helper.assertValueEqual(RocketItem.fuelLevel(rocket), 3, "Linking a route must not change the fuel");

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AstralContent.ORBITAL_CHART.get()));
        helper.assertTrue(rocket.useOn(context).consumesAction(), "The orbital chart must program a T1");
        helper.assertValueEqual(RocketItem.destination(rocket), "astral_industries:orbital_station|0|0|0", "Orbital chart destination");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AstralContent.MARS_CHART.get()));
        helper.assertFalse(rocket.useOn(context).consumesAction(), "A T1 must reject the Mars chart");
        helper.assertValueEqual(RocketItem.destination(rocket), "astral_industries:orbital_station|0|0|0", "Rejected chart changed the route");
        var tierTwo = new ItemStack(AstralContent.ROCKET_TIER_2.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tierTwo);
        var marsContext = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(tierTwo.useOn(marsContext).consumesAction(), "The Mars chart must program a T2");
        helper.assertValueEqual(RocketItem.destination(tierTwo), "astral_industries:mars|0|0|0", "Mars chart destination");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AstralContent.EUROPA_CHART.get()));
        helper.assertFalse(tierTwo.useOn(marsContext).consumesAction(), "A T2 must reject Europa's chart");
        helper.assertValueEqual(RocketItem.destination(tierTwo), "astral_industries:mars|0|0|0", "A rejected chart changed the previous route");
        var tierThree = new ItemStack(AstralContent.ROCKET_TIER_3.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tierThree);
        helper.assertTrue(tierThree.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                "A T3 must accept Europa's chart");
        helper.assertValueEqual(RocketItem.destination(tierThree), "astral_industries:europa|0|0|0", "Europa chart destination");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AstralContent.TITAN_CHART.get()));
        helper.assertFalse(tierThree.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                "The T3 must reject Titan's chart");
        helper.assertValueEqual(RocketItem.destination(tierThree), "astral_industries:europa|0|0|0", "Rejected Titan chart changed the route");
        var tierFour = new ItemStack(AstralContent.ROCKET_TIER_4.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tierFour);
        helper.assertTrue(tierFour.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                "The T4 must accept Titan's chart");
        helper.assertValueEqual(RocketItem.destination(tierFour), "astral_industries:titan|0|0|0", "Titan chart destination");
        helper.succeed();
    }

    private static void assemble(GameTestHelper helper) {
        BlockPos bench = new BlockPos(1, 2, 1);
        helper.setBlock(bench, Machines.ROCKET_ASSEMBLY_BENCH.get());
        var player = helper.makeMockServerPlayerInLevel();
        BlockPos absoluteBench = helper.absolutePos(bench);
        player.setPos(absoluteBench.getX() + 0.5, absoluteBench.getY(), absoluteBench.getZ() + 1.5);
        helper.useBlock(bench, player);
        helper.assertTrue(player.containerMenu instanceof RocketAssemblyMenu, "Right-click did not open the assembly bench");
        var menu = (RocketAssemblyMenu) player.containerMenu;
        var inputs = List.of(new ItemStack(AstralContent.ROCKET_COCKPIT.get()),
                new ItemStack(AstralContent.ROCKET_HULL.get()), new ItemStack(AstralContent.ROCKET_ENGINE.get()),
                new ItemStack(AstralContent.ROCKET_TAIL.get()), new ItemStack(AstralContent.NAVIGATION_CORE.get()),
                new ItemStack(AstralContent.STRUCTURAL_ALLOY_PLATE.get(), 2),
                new ItemStack(AstralContent.ROCKET_TANK.get()), new ItemStack(AstralContent.INDUSTRIAL_FRAME.get()));
        helper.assertValueEqual(OUTPUT, inputs.size(), "T1 must use all assembly positions");
        Item rocket = AstralContent.MODULAR_ROCKET.get();
        helper.assertTrue(menu.stillValid(player), "The bench rejected a valid nearby player");

        for (int i = 0; i < inputs.size(); i++) {
            var slot = menu.getSlot(i);
            var required = inputs.get(i);
            helper.assertTrue(slot.mayPlace(required), "The assembly slot rejected its component");
            helper.assertFalse(slot.mayPlace(inputs.get((i + 1) % inputs.size())), "The assembly slot accepted a different component");
            slot.set(required.copyWithCount(2 * required.getCount()));
        }
        assertRocket(helper, menu.getSlot(OUTPUT).getItem(), rocket);
        for (int i = 0; i < inputs.size(); i++) {
            var slot = menu.getSlot(i);
            var required = inputs.get(i);
            slot.set(required.copyWithCount(required.getCount() - 1));
            helper.assertTrue(menu.getSlot(OUTPUT).getItem().isEmpty(), "The bench offered a rocket with insufficient component " + i);
            helper.assertTrue(menu.quickMoveStack(player, OUTPUT).isEmpty(), "A shift-click assembled an incomplete rocket");
            slot.set(required.copyWithCount(2 * required.getCount()));
        }

        var inventory = player.getInventory();
        for (int i = 0; i < PLAYER_INVENTORY_SIZE; i++) {
            inventory.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        helper.assertTrue(menu.quickMoveStack(player, OUTPUT).isEmpty(), "A shift-click reported success with a full inventory");
        assertEachInput(helper, menu, inputs, 2);
        assertRocket(helper, menu.getSlot(OUTPUT).getItem(), rocket);
        inventory.clearContent();

        menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        assertRocket(helper, menu.getCarried(), rocket);
        assertEachInput(helper, menu, inputs, 1);
        menu.clicked(FIRST_PLAYER_SLOT, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().isEmpty(), "The player did not put the first rocket into inventory");
        assertRocket(helper, menu.quickMoveStack(player, OUTPUT), rocket);
        assertEachInput(helper, menu, inputs, 0);
        helper.assertTrue(menu.getSlot(OUTPUT).getItem().isEmpty(), "A preview remained after all inputs were consumed");
        helper.assertValueEqual(inventory.countItem(rocket), 2, "Total rockets assembled");

        for (int i = 0; i < inputs.size(); i++) {
            menu.getSlot(i).set(inputs.get(i).copy());
        }
        assertRocket(helper, menu.getSlot(OUTPUT).getItem(), rocket);
        player.closeContainer();
        for (ItemStack input : inputs) {
            helper.assertValueEqual(inventory.countItem(input.getItem()), input.getCount(), "Unused component returned to the player");
        }
        assertEachInput(helper, menu, inputs, 0);
        helper.assertValueEqual(inventory.countItem(rocket), 2, "Closing the menu must not grant a preview rocket");
        verifyUpgrades(helper, bench, absoluteBench, player);
        helper.succeed();
    }

    private static void verifyUpgrades(GameTestHelper helper, BlockPos bench, BlockPos pos,
                                       net.minecraft.server.level.ServerPlayer player) {
        var level = helper.getLevel();
        var block = Machines.ROCKET_ASSEMBLY_BENCH.get();
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var two = new ItemStack(AstralContent.ASSEMBLY_UPGRADE_II.get());
        var three = new ItemStack(AstralContent.ASSEMBLY_UPGRADE_III.get());
        net.minecraft.world.level.GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        helper.assertFalse(block.useItemOn(three, level.getBlockState(pos), level, pos, player,
                InteractionHand.MAIN_HAND, hit).consumesAction(), "Level III must require level II");
        helper.assertValueEqual(three.getCount(), 1, "A rejected upgrade must keep its item");
        helper.useBlock(bench, player);
        var menu = (RocketAssemblyMenu) player.containerMenu;
        helper.assertValueEqual(menu.benchLevel(), 1, "An unmodified bench must start at level I");
        verifyTierTwo(helper, menu, player, craftMarsNavigation(helper));
        verifyRecipe(helper, menu, player, RocketAssemblyRecipe.CARGO, true);
        verifyRecipe(helper, menu, player, RocketAssemblyRecipe.T3, false);

        helper.assertTrue(block.useItemOn(two, level.getBlockState(pos), level, pos, player,
                InteractionHand.MAIN_HAND, hit).consumesAction(), "The level II upgrade must apply in place");
        helper.assertTrue(two.isEmpty(), "The successful upgrade must consume its item");
        verifyRecipe(helper, menu, player, RocketAssemblyRecipe.T3, true);
        verifyRecipe(helper, menu, player, RocketAssemblyRecipe.T4, true);
        verifyRecipe(helper, menu, player, RocketAssemblyRecipe.T5, false);

        helper.assertTrue(block.useItemOn(three, level.getBlockState(pos), level, pos, player,
                InteractionHand.MAIN_HAND, hit).consumesAction(), "The level III upgrade must apply in place");
        helper.assertTrue(three.isEmpty(), "The successful upgrade must consume its item");
        verifyRecipe(helper, menu, player, RocketAssemblyRecipe.T5, true);
        verifyRecipe(helper, menu, player, RocketAssemblyRecipe.T1, true);
        helper.assertValueEqual(level.getBlockState(pos).getValue(RocketAssemblyBlock.BENCH_LEVEL), 3,
                "Upgrading in place must persist the new level in the block state");
        player.closeContainer();
    }

    private static ItemStack craftMarsNavigation(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipes = level.recipeAccess();
        var core = new ItemStack(AstralContent.NAVIGATION_CORE.get());
        var crystal = new ItemStack(AstralContent.LUNAR_CRYSTAL.get());
        var data = new ItemStack(AstralContent.LUNAR_SURVEY_DATA.get());
        var paper = new ItemStack(Items.PAPER);
        var compass = new ItemStack(Items.COMPASS);

        var uncalibratedInput = CraftingInput.of(2, 1, List.of(core, crystal));
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, uncalibratedInput, level).isEmpty(),
                "Navigation core calibration must require lunar survey data");
        var calibrationInput = CraftingInput.of(3, 1, List.of(core, crystal, data));
        var calibrated = recipes.getRecipeFor(RecipeType.CRAFTING, calibrationInput, level)
                .orElseThrow().value().assemble(calibrationInput);
        helper.assertTrue(calibrated.is(AstralContent.CALIBRATED_NAVIGATION_CORE.get()),
                "Calibration must craft the core used for T2 assembly");

        var oldChartInput = CraftingInput.of(3, 3, List.of(paper, paper, paper, paper, crystal, paper, paper, compass, paper));
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, oldChartInput, level).isEmpty(),
                "The Mars chart must require survey data in place of raw lunar crystal");
        var unresearched = CraftingInput.of(3, 3, List.of(paper, paper, paper, paper, data, paper, paper, compass, paper));
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, unresearched, level).isEmpty(), "Mars chart requires observatory route data");
        var chartInput = CraftingInput.of(3, 3, List.of(new ItemStack(AstralContent.NAV_DATA_MARS.get()), paper, paper, paper, data, paper, paper, compass, paper));
        var chart = recipes.getRecipeFor(RecipeType.CRAFTING, chartInput, level).orElseThrow().value().assemble(chartInput);
        helper.assertTrue(chart.is(AstralContent.MARS_CHART.get()), "The survey data must craft the Mars chart");
        return calibrated;
    }

    private static void verifyTierTwo(GameTestHelper helper, RocketAssemblyMenu menu, Player player, ItemStack calibrated) {
        var recipe = RocketAssemblyRecipe.T2;
        helper.assertTrue(recipe.requirement(4).is(AstralContent.ILMENITE_ALLOY_PLATE.get()),
                "T2 must require ilmenite alloy plates instead of iron-based plates");
        helper.assertTrue(RocketAssemblyRecipe.CARGO.requirement(4).is(AstralContent.STRUCTURAL_ALLOY_PLATE.get()),
                "Cargo rockets must keep structural plates");
        helper.assertTrue(menu.clickMenuButton(player, recipe.ordinal()), "The level I bench must select T2");
        for (int slot = 0; slot < OUTPUT; slot++) menu.getSlot(slot).set(recipe.requirement(slot));
        var coreSlot = menu.getSlot(3);
        var formerCrystalSlot = menu.getSlot(6);
        var oldCore = new ItemStack(AstralContent.NAVIGATION_CORE.get());
        var crystal = new ItemStack(AstralContent.LUNAR_CRYSTAL.get());
        helper.assertFalse(coreSlot.mayPlace(oldCore), "The T2 bench must reject an uncalibrated core");
        helper.assertFalse(formerCrystalSlot.mayPlace(crystal), "The T2 bench must have no raw crystal slot");
        coreSlot.set(oldCore);
        helper.assertTrue(menu.getSlot(OUTPUT).getItem().isEmpty(), "The T2 preview must require a calibrated core");
        helper.assertTrue(menu.quickMoveStack(player, OUTPUT).isEmpty(), "Shift-click must require a calibrated core");
        helper.assertTrue(coreSlot.mayPlace(calibrated), "The T2 bench must accept the crafted calibrated core");
        coreSlot.set(calibrated);
        helper.assertValueEqual(recipe.requirement(4).getCount(), 4, "T2 must require four ilmenite plates");
        helper.assertTrue(recipe.requirement(6).is(AstralContent.LUNAR_ALLOY_PLATE.get()), "T2 must require processed lunar alloy");
        helper.assertValueEqual(recipe.requirement(6).getCount(), 4, "T2 must require four lunar alloy plates");
        menu.getSlot(4).set(new ItemStack(AstralContent.ILMENITE_ALLOY_PLATE.get(), 2));
        helper.assertTrue(menu.getSlot(OUTPUT).getItem().isEmpty(), "The legacy two-plate cost must not assemble T2");
        menu.getSlot(4).set(recipe.requirement(4));
        menu.getSlot(6).set(ItemStack.EMPTY);
        helper.assertTrue(menu.getSlot(OUTPUT).getItem().isEmpty(), "T2 cannot bypass lunar alloy processing");
        menu.getSlot(6).set(recipe.requirement(6));
        assertRocket(helper, menu.quickMoveStack(player, OUTPUT), AstralContent.ROCKET_TIER_2.get());
        for (int slot = 0; slot < OUTPUT; slot++) {
            helper.assertTrue(menu.getSlot(slot).getItem().isEmpty(), "T2 must consume all its assembly inputs");
        }
    }

    private static void verifyRecipe(GameTestHelper helper, RocketAssemblyMenu menu, Player player,
                                     RocketAssemblyRecipe recipe, boolean permitted) {
        helper.assertTrue(menu.clickMenuButton(player, recipe.ordinal()), "The menu should select " + recipe);
        for (int slot = 0; slot < OUTPUT; slot++) menu.getSlot(slot).set(recipe.requirement(slot));
        var output = menu.getSlot(OUTPUT).getItem();
        if (permitted) {
            assertRocket(helper, output, recipe.output().getItem());
            assertRocket(helper, menu.quickMoveStack(player, OUTPUT), recipe.output().getItem());
            for (int slot = 0; slot < OUTPUT; slot++) {
                helper.assertTrue(menu.getSlot(slot).getItem().isEmpty(), "Assembly must consume the full requirement");
            }
        } else {
            helper.assertTrue(output.isEmpty(), "A low-level bench offered " + recipe);
            helper.assertTrue(menu.quickMoveStack(player, OUTPUT).isEmpty(), "Shift-click bypassed the bench requirement");
            for (int slot = 0; slot < OUTPUT; slot++) {
                helper.assertValueEqual(menu.getSlot(slot).getItem().getCount(), recipe.requirement(slot).getCount(),
                        "Denied assembly consumed components");
                menu.getSlot(slot).set(ItemStack.EMPTY);
            }
        }
    }

    private static void assertEachInput(GameTestHelper helper, RocketAssemblyMenu menu, List<ItemStack> inputs, int sets) {
        for (int i = 0; i < inputs.size(); i++) {
            helper.assertValueEqual(menu.getSlot(i).getItem().getCount(), sets * inputs.get(i).getCount(),
                    "Remaining quantity in input slot " + i);
        }
    }

    private static void assertRocket(GameTestHelper helper, ItemStack stack, Item rocket) {
        helper.assertTrue(stack.is(rocket), "The output did not contain a modular rocket");
        helper.assertValueEqual(stack.getCount(), 1, "Rocket stack size");
    }
}
