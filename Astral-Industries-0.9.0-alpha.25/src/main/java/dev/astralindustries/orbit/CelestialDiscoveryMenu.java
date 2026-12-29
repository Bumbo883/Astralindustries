package dev.astralindustries.orbit;

import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.rocket.FlightSite;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** A05 inc. 1 (AS-08): observation list + server-validated discovery recording. */
public final class CelestialDiscoveryMenu extends AbstractContainerMenu {
    public static final int RECORD_BASE = 100;
    public static final int UNLOCK_BASE = 200;
    public static final int EXPORT_BASE = 300;
    public static final int UPGRADE = 400;
    public static final int RADIO_ARRAY_COST = 3;
    public static final int DEEP_FIELD_COST = 6;
    /** Deterministic on client and server (catalog map order is not). */
    public static final List<CelestialBody> BODIES = CelestialCatalog.DEFAULT.bodies().stream()
            .sorted(Comparator.comparing(CelestialBody::id)).toList();

    private final Player owner;
    private final RadioObservatoryEntity observatory;
    private final net.minecraft.world.inventory.ContainerLevelAccess access;
    private final SimpleContainerData data = new SimpleContainerData(13);

    public CelestialDiscoveryMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public CelestialDiscoveryMenu(int id, Inventory inventory, RadioObservatoryEntity observatory) {
        super(Machines.CELESTIAL_DISCOVERY_MENU.get(), id);
        owner = inventory.player;
        this.observatory = observatory;
        access = observatory == null ? net.minecraft.world.inventory.ContainerLevelAccess.NULL
                : net.minecraft.world.inventory.ContainerLevelAccess.create(owner.level(), observatory.getBlockPos());
        addDataSlots(data);
        if (owner.level() instanceof ServerLevel level) refresh(level);
    }

    public boolean discovered(int index) { return (data.get(0) & (1 << index)) != 0; }
    public int stellarData() { return data.get(1); }
    public int observatoryTier() { return data.get(3); }
    public boolean canUpgrade() { return data.get(4) != 0; }
    public boolean prerequisiteVisited(int tier) { return (data.get(5) & (1 << tier)) != 0; }
    public boolean orbitalMode() { return data.get(9) != 0; }
    public int scanCost() { return data.get(8); }
    public int storedEnergy() { return (data.get(7) << 16) | (data.get(6) & 0xffff); }
    public boolean hasUnlock(int slot) { return (data.get(2) & (1 << slot)) != 0; }

    public int eventKind(){return data.get(10);}
    public boolean eventActive(){return data.get(11)!=0;}
    public int eventMinutes(){return data.get(12);}

    private void refresh(ServerLevel level) {
        var discoveries = CelestialDiscoveryData.get(level);
        var discovered = discoveries.discovered(owner.getUUID());
        int mask = 0;
        for (int i = 0; i < BODIES.size(); i++) {
            if (discovered.contains(BODIES.get(i).id())) mask |= 1 << i;
        }
        data.set(0, mask);
        if(observatory!=null){long now=level.getServer().overworld().getOverworldClockTime();var w=AstronomicalEvents.get(level).forecast(now);data.set(10,w.kind().ordinal());data.set(11,w.active(now)?1:0);data.set(12,(int)Math.min(32767,Math.max(0,((w.active(now)?w.end():w.start())-now+1199)/1200)));}
        var research = CelestialResearchData.get(level);
        data.set(1, research.balance(owner.getUUID(), discoveries));
        int unlockMask = 0;
        if (research.hasUnlock(owner.getUUID(), CelestialResearchData.RADIO_ARRAY)) unlockMask |= 1;
        if (research.hasUnlock(owner.getUUID(), CelestialResearchData.DEEP_FIELD)) unlockMask |= 2;
        data.set(2, unlockMask);
        int tier = observatory == null ? 0 : observatory.tier();
        data.set(3, tier);
        data.set(4, tier > 0 && tier < 6 && hasUpgradeMaterials(tier + 1) && ObservatoryProgression.visitedPrerequisite(owner, tier + 1) ? 1 : 0);
        int visited = 0;
        for (int i = 1; i <= 6; i++) if (ObservatoryProgression.visitedPrerequisite(owner, i)) visited |= 1 << i;
        data.set(5, visited);
        int energy = observatory == null ? 0 : observatory.storedEnergy();
        data.set(6, energy & 0xffff);
        data.set(7, energy >>> 16);
        data.set(9, observatory instanceof OrbitalObservatoryEntity ? 1 : 0);
        data.set(8, observatory == null ? 0 : (observatory instanceof OrbitalObservatoryEntity ? OrbitalObservatoryEntity.SCAN_COST_FE : RadioObservatoryEntity.SCAN_COST_FE) / ((unlockMask & 1) != 0 ? 2 : 1));
    }

    @Override public boolean stillValid(Player player) {
        return player == owner && (observatory == null ? true
                : stillValid(access, player, observatory.getBlockState().getBlock()) && access.evaluate((level, pos) -> level.getBlockEntity(pos) == observatory, false));
    }

    @Override public void broadcastChanges() {
        if (owner.level() instanceof ServerLevel level) refresh(level);
        super.broadcastChanges();
    }

    private boolean reject(String key, Object... args) {
        owner.sendOverlayMessage(Component.translatable("message.astral_industries." + key, args));
        return false;
    }

    private int count(net.minecraft.world.item.Item item) {
        return owner.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private void consume(net.minecraft.world.item.Item item, int count) {
        for (ItemStack stack : owner.getInventory().getNonEquipmentItems()) {
            if (count <= 0) break;
            if (!stack.is(item)) continue;
            int used = Math.min(stack.getCount(), count);
            stack.shrink(used);
            count -= used;
        }
    }

    private boolean hasUpgradeMaterials(int tier) {
        return count(ObservatoryProgression.upgradeMaterial(tier)) >= 2 && count(AstralContent.ADVANCED_CIRCUIT.get()) >= 1;
    }

    private boolean upgrade(ServerLevel level) {
        if (observatory == null || observatory.tier() >= 6) return false;
        int next = observatory.tier() + 1;
        if (!ObservatoryProgression.visitedPrerequisite(owner, next)) return reject("observatory_visit_required");
        if (!hasUpgradeMaterials(next)) return reject("observatory_upgrade_materials");
        if (!level.setBlockAndUpdate(observatory.getBlockPos(), observatory.getBlockState().setValue(RadioObservatoryBlock.TIER, next))) return false;
        consume(ObservatoryProgression.upgradeMaterial(next), 2);
        consume(AstralContent.ADVANCED_CIRCUIT.get(), 1);
        owner.getInventory().setChanged();
        refresh(level);
        return true;
    }

    private boolean export(ServerLevel level, int index) {
        if (observatory == null) return reject("observatory_required");
        var body = BODIES.get(index);
        int tier = ObservatoryProgression.routeTier(body.id());
        if (tier == 0) return false;
        if (tier > observatory.tier()) return reject("observatory_tier_required", tier);
        if (!ObservatoryProgression.visitedPrerequisite(owner, tier)) return reject("observatory_visit_required");
        var output = new ItemStack(ObservatoryProgression.navigationData(tier));
        var slots = owner.getInventory().getNonEquipmentItems();
        if (slots.stream().noneMatch(stack -> stack.isEmpty() || ItemStack.isSameItemSameComponents(stack, output) && stack.getCount() < stack.getMaxStackSize()))
            return reject("planetary_inventory_full");
        int cost = (observatory instanceof OrbitalObservatoryEntity ? OrbitalObservatoryEntity.SCAN_COST_FE : RadioObservatoryEntity.SCAN_COST_FE) * tier;
        if (CelestialResearchData.get(level).hasUnlock(owner.getUUID(), CelestialResearchData.RADIO_ARRAY)) cost /= 2;
        if (!observatory.trySpendForScan(cost)) return reject("celestial_insufficient_energy");
        owner.getInventory().add(output);
        owner.getInventory().setChanged();
        CelestialDiscoveryData.get(level).record(owner.getUUID(), body.id());
        owner.sendOverlayMessage(Component.translatable("message.astral_industries.observatory_data_ready"));
        refresh(level);
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (!stillValid(player) || !(owner.level() instanceof ServerLevel level)) return false;
        if (button == UPGRADE) return upgrade(level);
        if (button >= EXPORT_BASE && button < EXPORT_BASE + BODIES.size()) return export(level, button - EXPORT_BASE);
        if (button >= UNLOCK_BASE && button < UNLOCK_BASE + 2) {
            String unlockId = switch (button - UNLOCK_BASE) {
                case 0 -> CelestialResearchData.RADIO_ARRAY;
                case 1 -> CelestialResearchData.DEEP_FIELD;
                default -> null;
            };
            int cost = button - UNLOCK_BASE == 0 ? RADIO_ARRAY_COST : DEEP_FIELD_COST;
            if (unlockId == null) return false;
            var research = CelestialResearchData.get(level);
            if (research.hasUnlock(owner.getUUID(), unlockId)) {
                owner.sendOverlayMessage(Component.translatable("message.astral_industries.celestial_already_recorded"));
                return true;
            }
            if (!research.purchase(owner.getUUID(), unlockId, cost, CelestialDiscoveryData.get(level))) {
                owner.sendOverlayMessage(Component.translatable("message.astral_industries.celestial_insufficient_data", cost));
                return true;
            }
            owner.sendOverlayMessage(Component.translatable("message.astral_industries.celestial_unlocked",
                    Component.translatable("screen.astral_industries.celestial_discovery.research_" + unlockId)));
            refresh(level);
            return true;
        }
        int index = button - RECORD_BASE;
        if (index < 0 || index >= BODIES.size()) return false;
        var body = BODIES.get(index);
        if (observatory == null && !owner.getMainHandItem().is(AstralContent.OPTICAL_TELESCOPE.get())) {
            owner.sendOverlayMessage(Component.translatable("message.astral_industries.celestial_need_telescope"));
            return true;
        }
        if (body.type() == CelestialBody.Type.BLACK_HOLE) {
            owner.sendOverlayMessage(Component.translatable("message.astral_industries.celestial_locked"));
            return true;
        }
        var dataStore = CelestialDiscoveryData.get(level);
        if (dataStore.isDiscovered(owner.getUUID(), body.id())) {
            owner.sendOverlayMessage(Component.translatable("message.astral_industries.celestial_already", Component.translatable(body.nameKey())));
            return true;
        }
        var research = CelestialResearchData.get(level);
        if (observatory != null) {
            int route = ObservatoryProgression.routeTier(body.id());
            if (route > observatory.tier()) return reject("observatory_tier_required", route);
            // Observatory mode (AS-08): signal scan needs FE, no horizon requirement.
            boolean arrayDiscount = research.hasUnlock(owner.getUUID(), CelestialResearchData.RADIO_ARRAY);
            int scanCost = observatory instanceof OrbitalObservatoryEntity
                    ? (arrayDiscount ? OrbitalObservatoryEntity.SCAN_COST_FE / 2 : OrbitalObservatoryEntity.SCAN_COST_FE)
                    : (arrayDiscount ? RadioObservatoryEntity.SCAN_COST_FE / 2 : RadioObservatoryEntity.SCAN_COST_FE);
            if (!observatory.trySpendForScan(scanCost)) {
                owner.sendOverlayMessage(Component.translatable("message.astral_industries.celestial_insufficient_energy"));
                return true;
            }
        } else {
            String observer = CelestialCatalog.observerBody(FlightSite.at(level));
            double threshold = research.hasUnlock(owner.getUUID(), CelestialResearchData.DEEP_FIELD) ? -0.10 : 0.02;
            if (observer == null || observer.equals(body.id())
                    || CelestialCatalog.DEFAULT.skyElevation(observer, body.id(),
                            level.getGameTime(), level.getOverworldClockTime()) <= threshold) {
                owner.sendOverlayMessage(Component.translatable("message.astral_industries.celestial_too_low", Component.translatable(body.nameKey())));
                return true;
            }
        }
        dataStore.record(owner.getUUID(), body.id());
        owner.sendOverlayMessage(Component.translatable("message.astral_industries.celestial_discovered", Component.translatable(body.nameKey())));
        refresh(level);
        return true;
    }
}
