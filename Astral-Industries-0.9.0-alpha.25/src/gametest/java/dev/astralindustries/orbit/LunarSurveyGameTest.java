package dev.astralindustries.orbit;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class LunarSurveyGameTest {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_survey"),
                (Consumer<GameTestHelper>) LunarSurveyGameTest::collect));
    }

    private static void collect(GameTestHelper helper) {
        var level = helper.getLevel();
        var prospector = AstralContent.LUNAR_PROSPECTOR.get();
        var surveyData = AstralContent.LUNAR_SURVEY_DATA.get();
        var first = helper.makeMockPlayer(GameType.SURVIVAL);
        first.setShiftKeyDown(true);
        first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(prospector));
        first.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.PAPER, 2));
        helper.assertValueEqual(prospector.use(level, first, InteractionHand.MAIN_HAND), InteractionResult.FAIL,
                "The item must reject collection outside the Moon");

        BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
        first.setPos(Vec3.atBottomCenterOf(origin.below()));
        LunarProspectorItem.surveyOutpost(level, first);
        helper.assertValueEqual(first.getOffhandItem().getCount(), 2, "Searching must preserve paper");
        helper.assertFalse(OrbitalProgress.hasOutpostSurvey(first), "Searching must not unlock the ore scanner");

        var position = ChunkPos.containing(origin);
        var chunk = level.getChunk(position.x(), position.z());
        var section = SectionPos.bottomOf(chunk);
        var outpostKey = ResourceKey.create(Registries.STRUCTURE,
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "lunar_outpost"));
        var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(outpostKey).value();
        var templates = level.getStructureManager();
        var serialization = StructurePieceSerializationContext.fromLevel(level);
        var dataBefore = first.getInventory().countItem(surveyData);
        for (String template : List.of("lunar_outpost", "lunar_dome")) {
            var second = helper.makeMockPlayer(GameType.SURVIVAL);
            var element = StructurePoolElement.single(AstralIndustries.MOD_ID + ":" + template)
                    .apply(StructureTemplatePool.Projection.RIGID);
            var box = element.getBoundingBox(templates, origin, Rotation.NONE);
            var piece = new PoolElementStructurePiece(templates, element, origin, 1, Rotation.NONE, box,
                    JigsawStructure.DEFAULT_LIQUID_SETTINGS);
            var start = new StructureStart(structure, position, 0, new PiecesContainer(List.of(piece)));
            var loaded = StructureStart.loadStaticStart(serialization, start.createTag(serialization, position), level.getSeed());
            helper.assertTrue(loaded != null && loaded.isValid(), "The saved piece metadata must load for " + template);
            level.structureManager().setStartForStructure(section, structure, loaded, chunk);
            level.structureManager().addReferenceForStructure(section, structure, position.pack(), chunk);
            first.setPos(Vec3.atBottomCenterOf(origin));
            second.setPos(Vec3.atBottomCenterOf(origin));
            first.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.PAPER, 2));
            second.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            helper.assertValueEqual(LunarProspectorItem.surveyOutpost(level, second), InteractionResult.FAIL,
                    "A player inside the piece still needs paper");
            helper.assertFalse(OrbitalProgress.hasOutpostSurvey(second), "Missing paper must not unlock prospecting");
            helper.assertTrue(LunarProspectorItem.surveyOutpost(level, first).consumesAction(),
                    "A saved piece must allow collection for " + template);
            helper.assertTrue(first.getOffhandItem().is(Items.PAPER), "One paper from the stack must remain");
            helper.assertValueEqual(first.getOffhandItem().getCount(), 1, "Each collection consumes one paper");
            dataBefore++;
            helper.assertValueEqual(first.getInventory().countItem(surveyData), dataBefore,
                    "Each collection returns one survey item");
            second.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.PAPER));
            helper.assertTrue(LunarProspectorItem.surveyOutpost(level, second).consumesAction(),
                    "The same piece remains usable by another player");
            helper.assertTrue(second.getOffhandItem().is(surveyData), "One paper must be replaced by one survey item");
        }
        helper.assertTrue(OrbitalProgress.hasOutpostSurvey(first), "Collection unlocks local ore scans");
        helper.assertFalse(OrbitalProgress.hasSatellite(first), "Collection must not deploy a satellite");
        helper.assertFalse(OrbitalProgress.hasSurveyed(first), "Collection must not grant the drone survey flag");

        var sampleSurveyor = helper.makeMockPlayer(GameType.SURVIVAL);
        sampleSurveyor.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.PAPER));
        helper.assertValueEqual(LunarProspectorItem.surveyCrystalSample(sampleSurveyor), InteractionResult.FAIL,
                "Worlds without structures require a mineral sample");
        helper.assertFalse(OrbitalProgress.hasOutpostSurvey(sampleSurveyor), "Paper alone must not unlock mining scans");
        sampleSurveyor.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AstralContent.LUNAR_CRYSTAL.get()));
        helper.assertTrue(LunarProspectorItem.surveyCrystalSample(sampleSurveyor).consumesAction(),
                "A lunar crystal can serve as a sample in a world without structures");
        helper.assertTrue(sampleSurveyor.getOffhandItem().is(surveyData), "One crystal is exchanged for one data item");
        helper.assertTrue(OrbitalProgress.hasOutpostSurvey(sampleSurveyor), "A mineral survey unlocks local scans");
        helper.succeed();
    }

    private LunarSurveyGameTest() {}
}
