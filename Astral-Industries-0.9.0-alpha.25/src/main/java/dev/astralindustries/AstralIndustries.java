package dev.astralindustries;
import dev.astralindustries.moon.LunarOutpostStructure;
import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.orbit.OrbitalProgress;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.rocket.RocketItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
@Mod(AstralIndustries.MOD_ID)
public final class AstralIndustries {
    public static final String MOD_ID = "astral_industries";
    public AstralIndustries(IEventBus bus, net.neoforged.fml.ModContainer container) {
        dev.astralindustries.registry.AstralSounds.register(bus);
        RocketItem.register(bus);
        dev.astralindustries.industrial.OilFluids.register(bus);
        dev.astralindustries.industrial.MethaneFluids.register(bus);
        dev.astralindustries.industrial.TitanMethaneLakeFeature.register(bus);
        dev.astralindustries.industrial.TitanChemicalPocket.register(bus);
        dev.astralindustries.industrial.TitanDepotFeature.register(bus);
        dev.astralindustries.industrial.TritonResources.register(bus);
        dev.astralindustries.industrial.TritonOutposts.register(bus);
        dev.astralindustries.industrial.VaultSecurity.register(bus);
        dev.astralindustries.industrial.TritonVaultStructure.register(bus);
        dev.astralindustries.industrial.PropellantFluids.register(bus);
        dev.astralindustries.industrial.FluidNetwork.register(bus);
        dev.astralindustries.industrial.OilFieldFeature.register(bus);
        dev.astralindustries.industrial.OilRefiningRecipe.register(bus);
        MoonSurvival.register(bus);
        dev.astralindustries.orbit.AstronomicalEvents.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(dev.astralindustries.orbit.AstronomicalEvents::tick);
        dev.astralindustries.moon.LunarCraterFeature.register(bus);
        dev.astralindustries.moon.LunarDecor.register(bus);
        dev.astralindustries.moon.LunarLandscape.register(bus);
        dev.astralindustries.mars.MarsReliefFeature.register(bus);
        dev.astralindustries.mars.MarsDecor.register(bus);
        dev.astralindustries.mars.MarsLandscape.register(bus);
        dev.astralindustries.worldgen.IcyMoonReliefFeature.register(bus);
        LunarOutpostStructure.register(bus);
        dev.astralindustries.mars.MarsSiteStructure.register(bus);
        dev.astralindustries.moon.MoonAnchorPlacement.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(dev.astralindustries.moon.MoonBunkerCommands::register);
        OrbitalProgress.register(bus);
        dev.astralindustries.orbit.SurveySiteFeature.register(bus);
        dev.astralindustries.industrial.TitanDecor.register(bus);
        dev.astralindustries.industrial.TitanLandscape.register(bus);
        dev.astralindustries.industrial.TritonDecor.register(bus);
        dev.astralindustries.industrial.TritonLandscape.register(bus);
        dev.astralindustries.europa.EuropaDecor.register(bus);
        dev.astralindustries.europa.EuropaLandscape.register(bus);
        dev.astralindustries.europa.EuropaFissureFeature.register(bus);
        dev.astralindustries.europa.EuropaMineFeature.register(bus);
        dev.astralindustries.europa.EuropaStationFeature.register(bus);
        dev.astralindustries.europa.EuropaLabFeature.register(bus);
        dev.astralindustries.europa.EuropaVentFeature.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(MoonSurvival::onPlayerTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(MoonSurvival::onLivingBreathe);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(MoonSurvival::onPlayerChangedDimension);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(MoonSurvival::onLivingFall);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(dev.astralindustries.europa.EuropaStationEvents::onRightClick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                dev.astralindustries.orbit.PlanetaryMiningRules::onHarvestCheck);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                dev.astralindustries.orbit.PlanetaryMiningRules::onExplosionDetonate);
        dev.astralindustries.fauna.PlanetFauna.register(bus);
        dev.astralindustries.proxima.ProximaDecor.register(bus);
        dev.astralindustries.proxima.ProximaVault.register(bus);
        dev.astralindustries.proxima.ProximaVaultSiteStructure.register(bus);
        dev.astralindustries.proxima.ProximaResources.register(bus);
        dev.astralindustries.eventide.EventideOutcrop.register(bus); dev.astralindustries.proxima.ProximaLandscape.register(bus); dev.astralindustries.proxima.ProximaSiteStructure.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(dev.astralindustries.proxima.GraviticAnomaly::onLevelTick);
        dev.astralindustries.eventide.EventideWave.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(dev.astralindustries.eventide.EventideWave::tick);
        dev.astralindustries.eventide.EventideContent.register(bus);
        dev.astralindustries.aris.ArisContent.register(bus);
        dev.astralindustries.eventide.EventideFacilityFeature.register(bus);
        AstralContent.register(bus);
        dev.astralindustries.industrial.PressRecipe.register(bus);
        dev.astralindustries.industrial.AlloyRecipe.register(bus);
        dev.astralindustries.industrial.BatteryUpgradeRecipe.register(bus);
        dev.astralindustries.industrial.ForgingRecipe.register(bus);
        dev.astralindustries.industrial.OxygenRecipe.register(bus);
        dev.astralindustries.industrial.OrbitalRefiningRecipe.register(bus);
        dev.astralindustries.industrial.AntimatterSynthesisRecipe.register(bus);
        dev.astralindustries.industrial.DarkEnergyExtractionRecipe.register(bus);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER,
                dev.astralindustries.industrial.IndustrialConfig.SPEC);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT,
                dev.astralindustries.client.ClientSkyConfig.SPEC);
    }
}

