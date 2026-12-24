package dev.astralindustries.fauna;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.orbit.SurveyTarget;
import dev.astralindustries.rocket.FlightSite;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class PlanetFaunaGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry ->
                registry.register(Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "planetary_fauna"),
                        (Consumer<GameTestHelper>) PlanetFaunaGameTest::checkHabitats));
    }

    private static void checkHabitats(GameTestHelper helper) {
        var level = helper.getLevel();
        var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        var capPos=helper.absolutePos(new BlockPos(2,2,2));
        var iceA=PlanetFauna.type(PlanetSpecies.ICEBREAKER).create(level,EntitySpawnReason.TRIGGERED);
        var iceB=PlanetFauna.type(PlanetSpecies.ICEBREAKER).create(level,EntitySpawnReason.TRIGGERED);
        iceA.snapTo(capPos.getX()+.5,capPos.getY(),capPos.getZ()+.5,0,0);
        iceB.snapTo(capPos.getX()+1.5,capPos.getY(),capPos.getZ()+.5,0,0);
        helper.assertTrue(PlanetFauna.hasIcebreakerCapacity(level,capPos),"Empty Icebreaker region permits a natural spawn");
        level.addFreshEntity(iceA);
        helper.assertTrue(PlanetFauna.hasIcebreakerCapacity(level,capPos),"One Icebreaker permits a second natural spawn");
        level.addFreshEntity(iceB);
        helper.assertFalse(PlanetFauna.hasIcebreakerCapacity(level,capPos),"Two nearby Icebreakers block further natural spawns");
        iceA.discard();iceB.discard();
        helper.assertTrue(PlanetFauna.hasIcebreakerCapacity(level,capPos),"Capacity returns when mobs leave");

        var amberA=PlanetFauna.type(PlanetSpecies.AMBER_FLOATER).create(level,EntitySpawnReason.TRIGGERED);
        var amberB=PlanetFauna.type(PlanetSpecies.AMBER_FLOATER).create(level,EntitySpawnReason.TRIGGERED);
        amberA.snapTo(capPos.getX()+.5,capPos.getY(),capPos.getZ()+.5,0,0);
        amberB.snapTo(capPos.getX()+1.5,capPos.getY(),capPos.getZ()+.5,0,0);
        helper.assertTrue(PlanetFauna.hasAmberFloaterCapacity(level,capPos),"Open Titan habitat");
        helper.assertValueEqual(amberA.getMaxSpawnClusterSize(),1,"Amber floaters spawn individually");
        level.addFreshEntity(amberA);
        helper.assertTrue(PlanetFauna.hasAmberFloaterCapacity(level,capPos),"One local Amber Floater permits spawn");
        level.addFreshEntity(amberB);
        helper.assertFalse(PlanetFauna.hasAmberFloaterCapacity(level,capPos),"Two local Amber Floaters block further natural spawn");
        amberA.discard();amberB.discard();
        helper.assertTrue(PlanetFauna.hasAmberFloaterCapacity(level,capPos),"Capacity returns without deleting existing mobs");
        // These entities extend PathfinderMob, whose vanilla obstruction check rejects liquid.
        // Exercise actual entity obstruction (not only the spawn placement predicate).
        var wet=helper.absolutePos(new BlockPos(8,8,8));
        for(int x=-2;x<=2;x++)for(int y=0;y<=2;y++)for(int z=-2;z<=2;z++)
            level.setBlockAndUpdate(wet.offset(x,y,z),net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
        for(var aquatic: java.util.List.of(PlanetSpecies.CRYOLUME,PlanetSpecies.ABYSSAL_HUNTER)){
            var swimmer=PlanetFauna.type(aquatic).create(level,EntitySpawnReason.TRIGGERED);
            swimmer.snapTo(wet.getX()+.5,wet.getY(),wet.getZ()+.5,0,0);
            helper.assertTrue(swimmer.canBreatheUnderwater(),"Aquatic species breathes underwater "+aquatic.id());
            helper.assertTrue(swimmer.checkSpawnObstruction(level),"Aquatic obstruction permits open water "+aquatic.id());
            level.setBlockAndUpdate(wet.east(),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            helper.assertFalse(swimmer.checkSpawnObstruction(level),"Aquatic obstruction rejects solid wall "+aquatic.id());
            level.setBlockAndUpdate(wet.east(),net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
        }
        var territorial=PlanetFauna.type(PlanetSpecies.ABYSSAL_HUNTER).create(level,EntitySpawnReason.TRIGGERED);
        territorial.snapTo(wet.getX()+.5,wet.getY(),wet.getZ()+.5,0,0);
        helper.assertTrue(PlanetFauna.hasHunterCapacity(level,wet),"Empty brine pocket permits predator");
        level.addFreshEntity(territorial);
        helper.assertFalse(PlanetFauna.hasHunterCapacity(level,wet),"Occupied brine pocket rejects predator crowding");
        territorial.discard();
        helper.assertTrue(PlanetFauna.hasHunterCapacity(level,wet),"Vacant brine pocket permits predator again");
        var land=PlanetFauna.type(PlanetSpecies.ICEBREAKER).create(level,EntitySpawnReason.TRIGGERED);
        land.snapTo(wet.getX()+.5,wet.getY(),wet.getZ()+.5,0,0);
        helper.assertFalse(land.checkSpawnObstruction(level),"Terrestrial obstruction still rejects water");

        for (var species : PlanetSpecies.values()) {
            var type = PlanetFauna.type(species);
            var entity = type.create(level, EntitySpawnReason.TRIGGERED);
            helper.assertTrue(entity != null && entity.species() == species, "Entity factory: " + species.id());
            helper.assertTrue(entity.getMaxHealth() == species.health(), "Health: " + species.id()); if(species==PlanetSpecies.VOID_GUARDIAN){ helper.assertTrue(entity.getHealth()==120.0F && entity.getMaxHealth()==120.0F,"Guardian full health"); helper.assertTrue(Math.abs(entity.getBbHeight()-3.1F)<.01F,"Guardian collision height");helper.assertTrue(Math.abs(entity.getScale()-3.1F/2.7F)<.001F,"Guardian proportional render scale"); }
            // PE-06.2: swimming fauna (Cryolume/Hunter) also flies without gravity, like the floater.
            helper.assertTrue(entity.isNoGravity() == (species == PlanetSpecies.AMBER_FLOATER || species.aquatic()),
                    "Only Titan's floater and swimming fauna should hover");
            helper.assertTrue(!species.canSpawn(level, helper.absolutePos(BlockPos.ZERO)),
                    "Fauna must not spawn naturally on Earth: " + species.id());
            for (var habitat : PlanetSpecies.values()) {
                var biome = biomes.getOrThrow(ResourceKey.create(Registries.BIOME, habitat.habitat().dimension())).value();
                var list = biome.getMobSettings().getMobs(type.getCategory());
                // Sentinel and Custodian are structure-bound only: absent from every biome list by design.
                // Two lunar species share the MOON habitat, so compare habitats, not enum identity.
                boolean expectedInBiome = species.habitat() == habitat.habitat()
                        && species != PlanetSpecies.LUNAR_SENTINEL && species != PlanetSpecies.VAULT_CUSTODIAN && species!=PlanetSpecies.VOID_GUARDIAN;
                helper.assertTrue(list.unwrap().stream().anyMatch(entry -> entry.value().type() == type) == expectedInBiome,
                        "Biome spawn lists must keep " + species.id() + " exclusive to " + species.habitat());
            }
        }

        var grazer=PlanetFauna.type(PlanetSpecies.PRISMATIC_GRAZER).create(level,EntitySpawnReason.TRIGGERED);
        helper.assertTrue(grazer!=null && grazer.getTarget()==null && grazer.getMaxHealth()==22.0F,"Grazer is passive, correct health");
        helper.assertTrue(grazer.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)==0.0,"Grazer does not attack");
        helper.assertTrue(grazer.getMaxSpawnClusterSize()==1,"Grazer spawns alone");
        var forest=biomes.getOrThrow(ResourceKey.create(Registries.BIOME,Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID,"proxima_crystal_fields"))).value();
        helper.assertTrue(forest.getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.CREATURE).unwrap().stream().anyMatch(entry->entry.value().type()==PlanetFauna.type(PlanetSpecies.PRISMATIC_GRAZER)),"Grazer populated crystal forest");
        grazer.discard();
        var triton = SurveyTarget.at(FlightSite.TRITON);
        var relay = triton.siteCenter(level.getSeed(), -3, 5);
        helper.assertTrue(PlanetSpecies.ICE_WARDEN.nearRelay(level.getSeed(), relay.atY(90)),
                "A warden must be eligible near a relay at any surface elevation");
        var distant = new BlockPos(-3 * SurveyTarget.REGION, 90, 5 * SurveyTarget.REGION);
        helper.assertTrue(!PlanetSpecies.ICE_WARDEN.nearRelay(level.getSeed(), distant),
                "A warden must not spawn far from a relay");

        // PE-04 lunar fauna states: crawler neutral until provoked; sentinel dormant, wakes on
        // proximity, alert flag persists through NBT.
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var crawlerPos = helper.absolutePos(new BlockPos(2, 3, 2));
        var crawler = PlanetFauna.type(PlanetSpecies.REGOLITH_CRAWLER).create(level, EntitySpawnReason.TRIGGERED);
        helper.assertTrue(crawler != null, "Crawler factory must produce an entity");
        helper.assertTrue(Math.abs(crawler.getBbHeight() - 0.55F) < 0.01F, "Crawler height must be ~0.55 blocks");
        crawler.snapTo(crawlerPos.getX() + 0.5, crawlerPos.getY(), crawlerPos.getZ() + 0.5, 0.0F, 0.0F);
        level.addFreshEntity(crawler);
        player.snapTo(crawlerPos.getX() + 2.5, crawlerPos.getY(), crawlerPos.getZ() + 0.5, 0.0F, 0.0F);
        helper.assertTrue(crawler.getTarget() == null, "Crawler must start neutral (no target)");
        var sentinelPos = helper.absolutePos(new BlockPos(10, 3, 2));
        var sentinel = PlanetFauna.type(PlanetSpecies.LUNAR_SENTINEL).create(level, EntitySpawnReason.TRIGGERED);
        helper.assertTrue(sentinel != null, "Sentinel factory must produce an entity");
        helper.assertTrue(Math.abs(sentinel.getBbHeight() - 1.60F) < 0.01F, "Sentinel height must be ~1.6 blocks");
        helper.assertFalse(sentinel.isAlert(), "Sentinel must start dormant");
        sentinel.snapTo(sentinelPos.getX() + 0.5, sentinelPos.getY(), sentinelPos.getZ() + 0.5, 0.0F, 0.0F);
        level.addFreshEntity(sentinel);
        // NBT round-trip of the alert state (QA summon {Alert:1b} uses the same field).
        // NATURAL gate: sentinel is eligible only inside an approved lunar installation.
        var sentinelType = PlanetFauna.type(PlanetSpecies.LUNAR_SENTINEL);
        var gatePos = helper.absolutePos(new BlockPos(20, 2, 20));
        helper.assertFalse(net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(sentinelType, level,
                        EntitySpawnReason.NATURAL, gatePos, net.minecraft.util.RandomSource.create(1)),
                "Sentinel NATURAL spawns must be rejected outside installations");
        helper.assertFalse(PlanetFauna.isInLunarInstallation((net.minecraft.server.level.ServerLevel) level, gatePos),
                "No installation may be reported before a start is registered");
        level.setBlockAndUpdate(gatePos.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        helper.assertFalse(PlanetSpecies.nearStructureOrSite(level, gatePos),
                "An empty approach must not receive the structure spawn bonus");
        var domeStructure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE,
                        Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_dome"))).value();
        var domeElement = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement
                .single(AstralIndustries.MOD_ID + ":lunar_dome_r2")
                .apply(net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection.RIGID);
        var domeOrigin = helper.absolutePos(new BlockPos(20, 1, 20));
        var domeBox = domeElement.getBoundingBox(level.getStructureManager(), domeOrigin,
                net.minecraft.world.level.block.Rotation.NONE);
        var domePiece = new net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece(
                level.getStructureManager(), domeElement, domeOrigin, 1, net.minecraft.world.level.block.Rotation.NONE,
                domeBox, net.minecraft.world.level.levelgen.structure.structures.JigsawStructure.DEFAULT_LIQUID_SETTINGS);
        var domeStart = new net.minecraft.world.level.levelgen.structure.StructureStart(domeStructure,
                net.minecraft.world.level.ChunkPos.containing(domeOrigin), 0,
                new net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer(java.util.List.of(domePiece)));
        var gateChunk = level.getChunkAt(gatePos);
        gateChunk.setStartForStructure(domeStructure, domeStart);
        gateChunk.addReferenceForStructure(domeStructure, gateChunk.getPos().pack());
        helper.assertTrue(PlanetSpecies.nearStructureOrSite(level, gatePos.offset(-8, 0, 0)),
                "Crawler spawn bonus must apply on the approach to a registered installation");
        helper.assertTrue(PlanetFauna.isInLunarInstallation((net.minecraft.server.level.ServerLevel) level, gatePos),
                "A registered dome start must count as a lunar installation");
        helper.assertTrue(net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(sentinelType, level,
                        EntitySpawnReason.NATURAL, gatePos, net.minecraft.util.RandomSource.create(1)),
                "Sentinel NATURAL spawns must be eligible inside an installation");
        sentinel.setAlert(true);
        var saved = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
        sentinel.saveWithoutId(saved);
        var sentinelCopy = PlanetFauna.type(PlanetSpecies.LUNAR_SENTINEL).create(level, EntitySpawnReason.TRIGGERED);
        sentinelCopy.load(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        helper.assertTrue(sentinelCopy.isAlert(), "Sentinel alert state must persist through NBT");
        sentinelCopy.discard();
        sentinel.setAlert(false);
        player.snapTo(sentinelPos.getX() + 2.5, sentinelPos.getY(), sentinelPos.getZ() + 0.5, 0.0F, 0.0F);
        crawler.hurt(level.damageSources().playerAttack(player), 1.0F);
        // Mock players are not in level.players(), so exercise the provocation wake path here;
        // the proximity path uses the same tickSentinel() alert flag with real players in game.
        sentinel.hurt(level.damageSources().playerAttack(player), 1.0F);
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(sentinel.isAlert(), "Sentinel must wake when provoked");
            helper.assertTrue(crawler.getTarget() == player,
                    "Provoked crawler must turn defensive on its attacker");
            helper.succeed();
        });
    }
}
