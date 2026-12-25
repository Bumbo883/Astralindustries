package dev.astralindustries.orbit;

import com.mojang.serialization.JsonOps;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class CelestialDiscoveryGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "celestial_discovery"),
                (Consumer<GameTestHelper>) CelestialDiscoveryGameTest::discovery));
    }

    private static int bodyIndex(String id) {
        for(int i=0;i<CelestialDiscoveryMenu.BODIES.size();i++) if(CelestialDiscoveryMenu.BODIES.get(i).id().equals(id))return i;
        throw new IllegalArgumentException(id);
    }

    private static void verifyCharts(GameTestHelper helper) {
        var level = helper.getLevel();
        var paper = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER);
        var compass = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COMPASS);
        var materials = new net.minecraft.world.item.Item[]{compass.getItem(), AstralContent.LUNAR_SURVEY_DATA.get(),
                AstralContent.MARTIAN_CRYSTAL.get(), AstralContent.EUROPA_SALTS.get(),
                AstralContent.REFINED_TITAN_COMPOUND.get(), AstralContent.TRITON_CRYSTAL.get()};
        var charts = new net.minecraft.world.item.Item[]{AstralContent.LUNAR_CHART.get(), AstralContent.MARS_CHART.get(), AstralContent.EUROPA_CHART.get(), AstralContent.TITAN_CHART.get(), AstralContent.TRITON_CHART.get(), AstralContent.PROXIMA_CHART.get()};
        for(int tier=1;tier<=6;tier++){
            var slots = new java.util.ArrayList<net.minecraft.world.item.ItemStack>(java.util.Collections.nCopies(9,paper));
            slots.set(4,new net.minecraft.world.item.ItemStack(materials[tier-1]));
            if(tier>1)slots.set(7,compass);
            var old = net.minecraft.world.item.crafting.CraftingInput.of(3,3,slots);
            var oldResult = level.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,old,level).map(recipe -> recipe.value().assemble(old)).orElse(net.minecraft.world.item.ItemStack.EMPTY); helper.assertFalse(oldResult.is(charts[tier-1]),"Old chart recipe bypassed research");
            slots.set(0,new net.minecraft.world.item.ItemStack(ObservatoryProgression.navigationData(tier)));
            var input = net.minecraft.world.item.crafting.CraftingInput.of(3,3,slots);
            var result=level.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,input,level).orElseThrow().value().assemble(input);
            helper.assertTrue(result.is(charts[tier-1]),"Incorrect chart output "+tier);
        }
    }

    private static void discovery(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        UUID id = player.getUUID();

        helper.assertTrue(AstralContent.OPTICAL_TELESCOPE.get() != null, "Optical telescope item missing");
        helper.assertValueEqual(CelestialDiscoveryMenu.BODIES.size(), 13, "Menu body count");

        var data = CelestialDiscoveryData.get(level);
        helper.assertTrue(data.record(id, "earth"), "First record must be new");
        helper.assertFalse(data.record(id, "earth"), "Duplicate record must be rejected");
        helper.assertTrue(data.isDiscovered(id, "earth"), "Earth must be discovered");
        helper.assertFalse(data.isDiscovered(id, "mars"), "Mars must not be discovered yet");
        helper.assertValueEqual(data.count(id), 1, "Discovery count");

        var decoded = CelestialDiscoveryData.CODEC.parse(JsonOps.INSTANCE,
                CelestialDiscoveryData.CODEC.encodeStart(JsonOps.INSTANCE, data.discoveries()).getOrThrow()).getOrThrow();
        var restored = new CelestialDiscoveryData(decoded);
        helper.assertTrue(restored.isDiscovered(id, "earth"), "Discovery must survive a codec round trip");

        var observatory = new RadioObservatoryEntity(BlockPos.ZERO, Machines.RADIO_OBSERVATORY.get().defaultBlockState());
        helper.assertFalse(observatory.trySpendForScan(), "Empty observatory must not scan");
        for (int i = 0; i < 4; i++) {
            try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
                observatory.energy().insert(1_000, tx);
                tx.commit();
            }
        }
        helper.assertValueEqual(observatory.storedEnergy(), RadioObservatoryEntity.SCAN_COST_FE, "Observatory charge");
        helper.assertTrue(observatory.trySpendForScan(), "Charged observatory must scan");
        helper.assertValueEqual(observatory.storedEnergy(), 0, "Scan must spend exactly the scan cost");

        var research = CelestialResearchData.get(level);
        helper.assertFalse(research.purchase(id, CelestialResearchData.RADIO_ARRAY, 3, data), "Unaffordable unlock must be rejected");
        data.record(id, "mars");
        data.record(id, "europa");
        helper.assertValueEqual(research.balance(id, data), 3, "Stellar balance after three discoveries");
        helper.assertTrue(research.purchase(id, CelestialResearchData.RADIO_ARRAY, 3, data), "Affordable unlock must succeed");
        helper.assertFalse(research.purchase(id, CelestialResearchData.RADIO_ARRAY, 3, data), "Duplicate unlock must be rejected");
        helper.assertValueEqual(research.balance(id, data), 0, "Balance after purchase");
        helper.assertTrue(research.hasUnlock(id, CelestialResearchData.RADIO_ARRAY), "Unlock must persist in state");

        var orbital = new OrbitalObservatoryEntity(BlockPos.ZERO, Machines.ORBITAL_OBSERVATORY.get().defaultBlockState());
        helper.assertFalse(orbital.trySpendForScan(OrbitalObservatoryEntity.SCAN_COST_FE), "Empty orbital observatory must not scan");
        try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
            orbital.energy().insert(OrbitalObservatoryEntity.SCAN_COST_FE, tx);
            tx.commit();
        }
        helper.assertTrue(orbital.trySpendForScan(OrbitalObservatoryEntity.SCAN_COST_FE), "Charged orbital observatory must scan");
        helper.assertValueEqual(orbital.storedEnergy(), 0, "Orbital scan must spend its cheaper cost");
        var blockPos = new BlockPos(3, 2, 3);
        helper.setBlock(blockPos, Machines.RADIO_OBSERVATORY.get());
        var actual = helper.getBlockEntity(blockPos, RadioObservatoryEntity.class);
        var absolute = helper.absolutePos(blockPos);
        player.setPos(absolute.getX()+0.5,absolute.getY()+1.0,absolute.getZ()+0.5);
        var menu = new CelestialDiscoveryMenu(1, player.getInventory(), actual);
        player.containerMenu = menu;
        helper.assertValueEqual(menu.observatoryTier(), 1, "Existing observatory must start at MK I");
        helper.assertFalse(menu.clickMenuButton(player, CelestialDiscoveryMenu.EXPORT_BASE + bodyIndex("moon")), "Unpowered observatory exported navigation data");
        for (int tier = 1; tier <= 6; tier++) {
            if (tier > 1) {
                player.getInventory().add(new net.minecraft.world.item.ItemStack(ObservatoryProgression.upgradeMaterial(tier), 2));
                player.getInventory().add(new net.minecraft.world.item.ItemStack(AstralContent.ADVANCED_CIRCUIT.get()));
                helper.assertFalse(menu.clickMenuButton(player, CelestialDiscoveryMenu.UPGRADE), "Upgrade accepted without previous landing");
                PlanetaryStations.recordLanding(player, SurveyTarget.values()[tier-2].site());
                helper.assertTrue(menu.clickMenuButton(player, CelestialDiscoveryMenu.UPGRADE), "Valid tier upgrade refused");
                helper.assertValueEqual(actual.tier(), tier, "Upgrade failed to persist physical block tier");
                helper.assertValueEqual(player.getInventory().countItem(ObservatoryProgression.upgradeMaterial(tier)), 0, "Upgrade did not debit planetary material");
            }
            for (int i=0;i<24;i++) {
                try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) { actual.energy().insert(1000, tx); tx.commit(); }
            }
            String route = switch(tier){case 1->"moon";case 2->"mars";case 3->"europa";case 4->"titan";case 5->"triton";default->"proxima_b";};
            if(tier==1) helper.assertFalse(menu.clickMenuButton(player, CelestialDiscoveryMenu.EXPORT_BASE+bodyIndex("mars")), "MK I observatory exported Mars data");
            int before = actual.storedEnergy(); int prior = player.getInventory().countItem(ObservatoryProgression.navigationData(tier));
            helper.assertTrue(menu.clickMenuButton(player, CelestialDiscoveryMenu.EXPORT_BASE+bodyIndex(route)), "Route data export denied");
            helper.assertValueEqual(actual.storedEnergy(), before - 2000*tier, "Radio array discount or scan cost changed");
            helper.assertValueEqual(player.getInventory().countItem(ObservatoryProgression.navigationData(tier)), prior+1, "Navigation data output");
            helper.assertValueEqual(menu.observatoryTier(), tier, "Menu did not sync tier");
        }
        helper.assertFalse(menu.clickMenuButton(player, CelestialDiscoveryMenu.UPGRADE), "Upgrade beyond MK VI");
        helper.assertValueEqual(level.getBlockState(absolute).getValue(RadioObservatoryBlock.TIER), 6, "Tier must be persisted in block state");
        var drops = net.minecraft.world.level.block.Block.getDrops(level.getBlockState(absolute), level, absolute, actual, player, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(Machines.RADIO_OBSERVATORY.asItem()) && stack.has(net.minecraft.core.component.DataComponents.BLOCK_STATE)), "Broken observatory must retain the tier component");
        verifyCharts(helper);
        helper.succeed();
    }
}
