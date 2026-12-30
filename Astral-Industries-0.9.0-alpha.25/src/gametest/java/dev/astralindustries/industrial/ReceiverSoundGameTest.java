package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralSounds;
import dev.astralindustries.registry.Machines;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID)
public final class ReceiverSoundGameTest {
    private record SoundProbe(Level level, BlockPos pos, AtomicInteger count) {}
    private static SoundProbe receiverProbe;

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> registry.register(
                Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "receiver_sound"),
                (Consumer<GameTestHelper>) ReceiverSoundGameTest::distributionIsNotCollection));
    }

    @SubscribeEvent
    public static void recordSound(PlayLevelSoundEvent.AtPosition event) {
        SoundProbe probe = receiverProbe;
        if (probe != null && event.getLevel() == probe.level()
                && event.getPosition().equals(Vec3.atCenterOf(probe.pos()))
                && event.getSound() != null && event.getSound().value() == AstralSounds.ORBITAL_RECEIVER.get()) {
            probe.count().incrementAndGet();
        }
    }

    private static void distributionIsNotCollection(GameTestHelper helper) {
        var level = helper.getLevel();
        var localPos = new BlockPos(1, 2, 2);
        var localBattery = localPos.east();
        helper.setBlock(localPos, Machines.ORBITAL_RECEIVER.get());
        helper.setBlock(localBattery, Machines.BATTERY.get());
        var receiver = helper.getBlockEntity(localPos, MachineEntity.class);
        var battery = helper.getBlockEntity(localBattery, MachineEntity.class);
        var charge = new CompoundTag();
        charge.putInt("energy", 1000);
        receiver.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), charge));
        var cueCount = new AtomicInteger();
        BlockPos absolute = helper.absolutePos(localPos);
        receiverProbe = new SoundProbe(level, absolute, cueCount);
        try {
            receiver.tick();
            helper.assertTrue(battery.stored() > 0, "Receiver distributed its stored energy");
            helper.assertValueEqual(receiver.stored() + battery.stored(), 1000, "Energy conserved");
            helper.assertTrue(level.getBlockState(absolute).getValue(MachineBlock.ACTIVE), "Active reflects distribution");
            helper.assertFalse(level.getBlockState(absolute).getValue(ReceiverBlock.COLLECTING), "No solar collection");
            helper.assertValueEqual(cueCount.get(), 0, "Distributing the buffer must not sound like collection");
            // Positive control: the quiet result must not be an unavailable sound or exhausted chunk budget.
            AstralSounds.machine(level, absolute, AstralSounds.ORBITAL_RECEIVER.get());
            helper.assertValueEqual(cueCount.get(), 1, "Collection cue is available in this chunk");
        } finally {
            receiverProbe = null;
        }
        helper.succeed();
    }
}
