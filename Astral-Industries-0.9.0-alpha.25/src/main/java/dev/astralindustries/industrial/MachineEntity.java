package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.registry.Machines;
import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.orbit.OrbitalLogistics;
import dev.astralindustries.orbit.DysonArray;
import dev.astralindustries.orbit.BlackHoleArray;
import dev.astralindustries.orbit.OrbitalStation;
import dev.astralindustries.rocket.FlightSite;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class MachineEntity extends BlockEntity {
    public enum Kind {
        GENERATOR(1, 40_000, 0), BATTERY(0, 1_000_000, 0),
        PRESS(1, 20_000, 100), ALLOY_SMELTER(2, 20_000, AlloyRecipe.WORK_TICKS), AEROSPACE_FORGE(2, 20_000, ForgingRecipe.WORK_TICKS),
        OXYGENATOR(1, 24_000, OxygenRecipe.WORK_TICKS), PRESSURE_CONTROLLER(0, 24_000, 0),
        ORBITAL_RECEIVER(0, 8_000, 0), ORBITAL_REFINER(1, 2_000, OrbitalRefiningRecipe.WORK_TICKS),
        OIL_PUMP(1, 12_000, 80), OIL_REFINERY(1, 16_000, OilRefiningRecipe.WORK_TICKS),
        ANTIMATTER_SYNTHESIZER(2, 32_768, AntimatterSynthesisRecipe.WORK_TICKS),
        DARK_ENERGY_BATTERY(0, 8_000_000, 0),
        DARK_ENERGY_RECEIVER(1, 65_536, DarkEnergyExtractionRecipe.WORK_PER_CELL);

        final int slots;
        final int capacity;
        final int workTicks;
        final int inputSlots;

        Kind(int inputSlots, int capacity, int workTicks) {
            this.inputSlots = inputSlots;
            this.slots = inputSlots + (workTicks > 0 ? 1 : 0);
            this.capacity = capacity;
            this.workTicks = workTicks;
        }

        boolean processesRecipes() { return workTicks() > 0; }
        /** Effective capacity: storage kinds read the server config (TA-04), others use the built-in default. */
        int capacity() {
            return switch (this) {
                case GENERATOR -> IndustrialConfig.GENERATOR_CAPACITY.get();
                case BATTERY -> IndustrialConfig.BATTERY_CAPACITY.get();
                case DARK_ENERGY_BATTERY -> IndustrialConfig.DARK_ENERGY_BATTERY_CAPACITY.get();
                default -> capacity;
            };
        }
        /** Effective work ticks: recipe kinds read the server config (TA-04), others use the built-in default. */
        int workTicks() {
            return switch (this) {
                case PRESS -> IndustrialConfig.PRESS_WORK_TICKS.get();
                case ALLOY_SMELTER -> IndustrialConfig.ALLOY_SMELTER_WORK_TICKS.get();
                case OXYGENATOR -> IndustrialConfig.OXYGENATOR_WORK_TICKS.get();
                case ORBITAL_REFINER -> IndustrialConfig.ORBITAL_REFINER_WORK_TICKS.get();
                case OIL_PUMP -> IndustrialConfig.OIL_PUMP_WORK_TICKS.get();
                case OIL_REFINERY -> IndustrialConfig.OIL_REFINERY_WORK_TICKS.get();
                case ANTIMATTER_SYNTHESIZER -> IndustrialConfig.ANTIMATTER_SYNTHESIS_WORK_TICKS.get();
                case DARK_ENERGY_RECEIVER -> IndustrialConfig.DARK_ENERGY_WORK_PER_CELL.get();
                default -> workTicks;
            };
        }
        boolean storesEnergyForDistribution() { return this == BATTERY || this == DARK_ENERGY_BATTERY; }
        boolean generatesEnergy() { return this == GENERATOR || this == ORBITAL_RECEIVER; }
        boolean handlesFluids() { return this == OIL_PUMP || this == OIL_REFINERY || this == ALLOY_SMELTER; }

        boolean accepts(int slot, ItemStack stack) {
            if (this == OIL_PUMP) return slot == 0 && stack.is(AstralContent.EMPTY_OIL_CANISTER.get());
            return slot >= 0 && slot < inputSlots && (this == GENERATOR ? stack.is(Items.COAL) : !stack.isEmpty());
        }
    }

    public enum DarkEnergyLink { READY, STATION_REQUIRED, RING_REQUIRED }

    public enum SynthesisLink { READY, STATION_REQUIRED, SPHERE_REQUIRED, RECEIVER_REQUIRED }

    private static final Identifier FLUID_OIL_REFINING = id("fluid_oil_refining");
    private static final Identifier FLUID_ROCKET_FUEL = id("fluid_rocket_fuel");
    private static final Identifier FLUID_METHANE_FUEL = id("fluid_methane_fuel");
    private static final Identifier FLUID_TITAN_POLYMER = id("fluid_titan_polymer");
    private static final int METHANE_PER_POLYMER = 4 * PropellantFluids.MILLIBUCKETS_PER_BUCKET;
    private static final Identifier FLUID_CRYOGENIC_FUEL = id("fluid_cryogenic_fuel");
    private static final int CRYOGENIC_FUEL_UNITS_PER_BATCH = 16;

    private java.util.UUID managementOwner;
    private boolean industrialPaused;
    private boolean highPriority;
    public static final int ENERGY_COMMAND_FE=50;
    public boolean energyPrioritySupported(){return industrialSupported()||kind==Kind.BATTERY||kind==Kind.DARK_ENERGY_BATTERY||kind==Kind.OIL_PUMP||kind==Kind.OIL_REFINERY;}
    public boolean highPriority(){return highPriority;}
    public int energyControl(Player p){
        if(!energyPrioritySupported()||!managementOwnedBy(p)||!(getLevel() instanceof ServerLevel l)||p.level()!=l||!l.mayInteract(p,getBlockPos()))return 0;
        var u=dev.astralindustries.aris.ArisRegistry.get(l).record(p.getUUID());
        if(u==null||u.tier()<5||!u.energyModule().is(dev.astralindustries.aris.ArisContent.ENERGY_MODULE.get()))return highPriority?4:0;
        var state=dev.astralindustries.aris.ArisModuleTasks.managementState(l,p,getBlockPos(),5,dev.astralindustries.aris.ArisContent.ENERGY_MODULE.get(),ENERGY_COMMAND_FE);
        return state==dev.astralindustries.aris.ArisModuleTasks.State.READY?(highPriority?2:1):(highPriority?4:3);
    }
    public boolean energyToggle(Player p){
        if(!(getLevel() instanceof ServerLevel l)||!inventory.stillValid(p))return false;
        int state=energyControl(p);if(state==0||state==3)return false;
        if(state!=4&&!dev.astralindustries.aris.ArisModuleTasks.spendManagement(l,p,getBlockPos(),5,dev.astralindustries.aris.ArisContent.ENERGY_MODULE.get(),ENERGY_COMMAND_FE))return false;
        highPriority=!highPriority;setChanged();return true;
    }
    private int[] priorityWeights(ServerLevel world,java.util.List<EnergyRoutes.Target> routes){
        int[] weights=new int[routes.size()];java.util.Arrays.fill(weights,1);
        if(managementOwner==null)return weights;
        var p=world.getPlayerByUUID(managementOwner);
        if(p==null||dev.astralindustries.aris.ArisModuleTasks.managementState(world,p,getBlockPos(),5,dev.astralindustries.aris.ArisContent.ENERGY_MODULE.get(),0)!=dev.astralindustries.aris.ArisModuleTasks.State.READY)return weights;
        // Mixed/unknown/third-party networks and any life-support recipient retain the original equal-share algorithm.
        for(var route:routes){if(!(world.getBlockEntity(route.pos()) instanceof MachineEntity other)||!managementOwner.equals(other.managementOwner)||other.kind==Kind.OXYGENATOR||other.kind==Kind.PRESSURE_CONTROLLER)return weights;}
        for(int i=0;i<routes.size();i++){var route=routes.get(i);var other=(MachineEntity)world.getBlockEntity(route.pos());if(other.highPriority&&other.energyPrioritySupported()&&dev.astralindustries.aris.ArisModuleTasks.managementState(world,p,route.pos(),5,dev.astralindustries.aris.ArisContent.ENERGY_MODULE.get(),0)==dev.astralindustries.aris.ArisModuleTasks.State.READY)weights[i]=2;}
        return weights;
    }
    public static final int INDUSTRIAL_COMMAND_FE=25;
    public void recordPlacementOwner(ServerPlayer p){if(getLevel() instanceof ServerLevel l&&p.level()==l&&managementOwner==null){managementOwner=p.getUUID();setChanged();}}
    public java.util.UUID managementOwner(){return managementOwner;}
    public boolean managementOwnedBy(Player p){return managementOwner!=null&&p!=null&&managementOwner.equals(p.getUUID());}
    public boolean industrialSupported(){return kind==Kind.PRESS||kind==Kind.ALLOY_SMELTER||kind==Kind.AEROSPACE_FORGE;}
    public boolean industrialPaused(){return industrialPaused;} public int resourceInputSlots(){return industrialSupported()?kind.inputSlots:0;}public int resourceOutputSlot(){return industrialSupported()?kind.inputSlots:-1;}public boolean resourceAccepts(int slot,ItemStack stack){return industrialSupported()&&slot>=0&&slot<kind.inputSlots&&acceptsInput(slot,stack);}
    public int industrialControl(Player p){
        if(!industrialSupported()||!managementOwnedBy(p)||!(getLevel() instanceof ServerLevel l)||p.level()!=l||!l.mayInteract(p,getBlockPos()))return 0;
        var state=dev.astralindustries.aris.ArisModuleTasks.managementState(l,p,getBlockPos(),4,dev.astralindustries.aris.ArisContent.INDUSTRIAL_MODULE.get(),INDUSTRIAL_COMMAND_FE);
        if(state==dev.astralindustries.aris.ArisModuleTasks.State.READY)return industrialPaused?2:1;
        // An owner can always undo a manual production pause; no robot loss can permanently lock a machine.
        if(industrialPaused)return 3;
        var u=dev.astralindustries.aris.ArisRegistry.get(l).record(p.getUUID());
        return u!=null&&u.tier()>=4&&u.industrialModule().is(dev.astralindustries.aris.ArisContent.INDUSTRIAL_MODULE.get())?4:0;
    }
    public boolean industrialToggle(Player p){
        if(!(getLevel() instanceof ServerLevel l)||!inventory.stillValid(p))return false;
        int state=industrialControl(p);if(state==0||state==4)return false;
        if(state!=3&&!dev.astralindustries.aris.ArisModuleTasks.spendManagement(l,p,getBlockPos(),4,dev.astralindustries.aris.ArisContent.INDUSTRIAL_MODULE.get(),INDUSTRIAL_COMMAND_FE))return false;
        industrialPaused=!industrialPaused;setChanged();return true;
    }
    private final Kind kind;
    private final Inventory inventory;
    private final SimpleEnergyHandler energy;
    private final MachineFluidTanks fluidTanks;
    private int burn;
    private int progress;
    private int titanEvidence;
    int titanEvidence(){return titanEvidence;}
    private int transferCursor;
    private Identifier activeRecipe;
    private Set<BlockPos> habitatAir = Set.of();
    private int habitatScanCountdown;
    private boolean habitatSealed;
    private boolean habitatPressurized;
    private SynthesisLink synthesisLink = SynthesisLink.STATION_REQUIRED;
    private DarkEnergyLink darkEnergyLink = DarkEnergyLink.STATION_REQUIRED;
    private int darkEnergyPairs, darkEnergyWorkRate;

    public MachineEntity(BlockPos pos, BlockState state) {
        super(Machines.ENTITY.get(), pos, state);
        if (state.is(Machines.GENERATOR.get())) kind = Kind.GENERATOR;
        else if (state.is(Machines.BATTERY.get())) kind = Kind.BATTERY;
        else if (state.is(Machines.DARK_ENERGY_BATTERY.get())) kind = Kind.DARK_ENERGY_BATTERY;
        else if (state.is(Machines.PRESS.get())) kind = Kind.PRESS;
        else if (state.is(Machines.ALLOY_SMELTER.get())) kind = Kind.ALLOY_SMELTER;
        else if (state.is(Machines.AEROSPACE_FORGE.get())) kind = Kind.AEROSPACE_FORGE;
        else if (state.is(Machines.OXYGENATOR.get())) kind = Kind.OXYGENATOR;
        else if (state.is(Machines.PRESSURE_CONTROLLER.get())) kind = Kind.PRESSURE_CONTROLLER;
        else if (state.is(Machines.ORBITAL_RECEIVER.get()) || state.is(Machines.DYSON_RECEIVER.get())) kind = Kind.ORBITAL_RECEIVER;
        else if (state.is(Machines.ORBITAL_REFINER.get())) kind = Kind.ORBITAL_REFINER;
        else if (state.is(Machines.OIL_PUMP.get())) kind = Kind.OIL_PUMP;
        else if (state.is(Machines.OIL_REFINERY.get())) kind = Kind.OIL_REFINERY;
        else if (state.is(Machines.DARK_ENERGY_RECEIVER.get())) kind = Kind.DARK_ENERGY_RECEIVER;
        else if (state.is(Machines.ANTIMATTER_SYNTHESIZER.get())) kind = Kind.ANTIMATTER_SYNTHESIZER;
        else throw new IllegalArgumentException("Unsupported machine block " + state.getBlock());
        inventory = new Inventory();
        fluidTanks = kind.handlesFluids() ? new MachineFluidTanks(this) : null;
        // The refinery draws at most 1 FE/t, leaving capacity for the habitat on a single collector.
        int receiveLimit = kind == Kind.ORBITAL_REFINER ? IndustrialConfig.ORBITAL_REFINER_FE_PER_TICK.get() : 1000;
        energy = new SimpleEnergyHandler(kind.capacity(), kind.generatesEnergy() ? 0 : receiveLimit,
                kind.generatesEnergy() || kind.storesEnergyForDistribution() ? 1000 : 0) {
            @Override protected void onEnergyChanged(int previous) {
                MachineEntity.this.setChanged();
            }
        };
    }

    public Kind kind() { return kind; }
    public WorldlyContainer inventory() { return inventory; }
    MachineFluidTanks fluidTanks() { return fluidTanks; }

    boolean acceptsInput(int slot, ItemStack stack) {
        if (!kind.accepts(slot, stack)) return false;
        if (!(getLevel() instanceof ServerLevel world)) return true;
        return switch (kind) {
            case PRESS -> world.recipeAccess().getRecipeFor(PressRecipe.TYPE.get(),
                    new SingleRecipeInput(stack), world).isPresent();
            case OXYGENATOR -> world.recipeAccess().getRecipeFor(OxygenRecipe.TYPE.get(),
                    new SingleRecipeInput(stack), world).isPresent();
            case DARK_ENERGY_RECEIVER -> world.recipeAccess().getRecipeFor(DarkEnergyExtractionRecipe.TYPE.get(),
                    new SingleRecipeInput(stack), world).isPresent();
            case ORBITAL_REFINER -> world.recipeAccess().getRecipeFor(OrbitalRefiningRecipe.TYPE.get(),
                    new SingleRecipeInput(stack), world).isPresent();
            case OIL_REFINERY -> world.recipeAccess().getRecipeFor(OilRefiningRecipe.TYPE.get(),
                    new SingleRecipeInput(stack), world).isPresent();
            case AEROSPACE_FORGE -> acceptsPairedInput(slot, stack, world.recipeAccess().recipeMap()
                    .byType(ForgingRecipe.TYPE.get()).stream().map(recipe -> recipe.value().ingredients()));
            case ALLOY_SMELTER -> acceptsFluidAdditive(slot, stack) || acceptsPairedInput(slot, stack, world.recipeAccess().recipeMap()
                    .byType(AlloyRecipe.TYPE.get()).stream().map(recipe -> recipe.value().ingredients()));
            case ANTIMATTER_SYNTHESIZER -> acceptsPairedInput(slot, stack, world.recipeAccess().recipeMap()
                    .byType(AntimatterSynthesisRecipe.TYPE.get()).stream().map(recipe -> recipe.value().ingredients()));
            default -> true;
        };
    }

    private boolean acceptsFluidAdditive(int slot, ItemStack stack) {
        ItemStack other = inventory.getItem(1 - slot);
        if (slot == 0) {
            return stack.is(Machines.EUROPA_ICE.get().asItem()) && (other.isEmpty() || other.is(Items.COPPER_INGOT));
        }
        return stack.is(Items.COPPER_INGOT) && (other.isEmpty() || other.is(Machines.EUROPA_ICE.get().asItem()));
    }

    private boolean acceptsPairedInput(int slot, ItemStack stack, Stream<List<Ingredient>> recipes) {
        int otherSlot = 1 - slot;
        ItemStack other = inventory.getItem(otherSlot);
        return recipes.anyMatch(ingredients -> ingredients.get(slot).test(stack)
                && (other.isEmpty() || ingredients.get(otherSlot).test(other)));
    }

    DarkEnergyLink darkEnergyLink() { return darkEnergyLink; }
    int darkEnergyPairs() { return darkEnergyPairs; }
    int darkEnergyWorkRate() { return darkEnergyWorkRate; }
    SynthesisLink synthesisLink() { return synthesisLink; }
    public EnergyHandler energy() { return energy; }
    int stored() { return energy.getAmountAsInt(); }
    int transferCursor() { return transferCursor; }
    int workRemaining() {
        return switch (kind) {
            case GENERATOR -> burn;
            case PRESSURE_CONTROLLER -> habitatPressurized ? 1 : 0;
            default -> progress;
        };
    }

    boolean habitatPressurized() { return habitatPressurized; }

    boolean tryRefillPlayer(ServerPlayer player) {
        if (kind != Kind.OXYGENATOR || !(getLevel() instanceof ServerLevel world)
                || !MoonSurvival.requiresOxygen(world) || inventory.getItem(kind.inputSlots).isEmpty()) return false;
        return refillFromStoredCanister(player);
    }

    boolean refillFromStoredCanister(ServerPlayer player) {
        if (kind != Kind.OXYGENATOR || getLevel()!=player.level()
                || getLevel().getBlockEntity(getBlockPos())!=this || !player.isWithinBlockInteractionRange(getBlockPos(),0D)
                || !inventory.getItem(kind.inputSlots).is(AstralContent.OXYGEN_CANISTER.get())) return false;
        if (MoonSurvival.oxygen(player) >= MoonSurvival.oxygenCapacity(player)) {
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.astral_industries.oxygen_full"));
            return true;
        }
        MoonSurvival.refill(player, MoonSurvival.CANISTER_OXYGEN_TICKS);
        if (!player.getAbilities().instabuild) inventory.removeItem(kind.inputSlots, 1);
        player.sendOverlayMessage(MoonSurvival.refillMessage(player));
        return true;
    }

    public void tick() {
        if (!(getLevel() instanceof ServerLevel world)) return;
        int stored = stored();
        boolean active = false; boolean burning=false; boolean collecting=false;
        if (kind == Kind.GENERATOR && stored <= kind.capacity() - IndustrialConfig.GENERATOR_FE_PER_TICK.get()) {
            if (burn == 0 && kind.accepts(0, inventory.getItem(0))) {
                inventory.removeItem(0, 1);
                burn = IndustrialConfig.GENERATOR_FUEL_TICKS.get();
            }
            if (burn > 0) {
                active = true; burning=true;
                burn--;
                energy.set(stored + IndustrialConfig.GENERATOR_FE_PER_TICK.get());
                setChanged();
            }
        }
        if (kind == Kind.PRESS&&!industrialPaused) active = tickPress(world, stored);
        if (kind == Kind.OIL_PUMP) active = tickOilPump(world, stored);
        if (kind == Kind.OIL_REFINERY) active = tickOilRefinery(world, stored);
        if (kind == Kind.ALLOY_SMELTER&&!industrialPaused) active = tickAlloy(world, stored);
        if (kind == Kind.AEROSPACE_FORGE&&!industrialPaused) active = tickForging(world, stored);
        if (kind == Kind.ANTIMATTER_SYNTHESIZER) active = tickSynthesis(world, stored);
        if (kind == Kind.DARK_ENERGY_RECEIVER) active = tickDarkEnergy(world, stored);
        if (kind == Kind.OXYGENATOR) active = tickOxygenator(world, stored);
        if (kind == Kind.PRESSURE_CONTROLLER) active = tickPressureController(world, stored);
        if (kind == Kind.ORBITAL_RECEIVER) { collecting=tickOrbitalReceiver(world, stored);active=collecting; }
        if (kind == Kind.ORBITAL_REFINER && FlightSite.at(world) != null && FlightSite.at(world).isStation()) {
            var input = new SingleRecipeInput(inventory.getItem(0));
            var recipe = world.recipeAccess().getRecipeFor(OrbitalRefiningRecipe.TYPE.get(), input, world).orElse(null);
            active = process(recipe, input, stored, IndustrialConfig.ORBITAL_REFINER_FE_PER_TICK.get());
        }
        if ((kind.generatesEnergy() || kind.storesEnergyForDistribution()) && stored() > 0) {
            if (distributeEnergy(world)) active = true;
        }
        // Short process-specific cues: an active transition or a staggered repeat.
        BlockState state = getBlockState();
        if (active && !kind.storesEnergyForDistribution() && (kind != Kind.GENERATOR || burning)
                && (!state.getValue(MachineBlock.ACTIVE)
                    || dev.astralindustries.registry.AstralSounds.machineCueDue(world.getGameTime(), getBlockPos()))) {
            var cue = switch (kind) {
                case GENERATOR -> dev.astralindustries.registry.AstralSounds.GENERATOR;
                case PRESS -> dev.astralindustries.registry.AstralSounds.PRESS;
                case ALLOY_SMELTER -> dev.astralindustries.registry.AstralSounds.SMELTER;
                case AEROSPACE_FORGE -> dev.astralindustries.registry.AstralSounds.FORGE;
                case OIL_PUMP -> dev.astralindustries.registry.AstralSounds.PUMP;
                case OIL_REFINERY -> dev.astralindustries.registry.AstralSounds.REFINERY;
                case OXYGENATOR -> dev.astralindustries.registry.AstralSounds.OXYGENATOR;
                case PRESSURE_CONTROLLER -> dev.astralindustries.registry.AstralSounds.PRESSURE;
                case ORBITAL_RECEIVER -> dev.astralindustries.registry.AstralSounds.ORBITAL_RECEIVER;
                case ORBITAL_REFINER -> dev.astralindustries.registry.AstralSounds.ORBITAL_REFINER;
                case ANTIMATTER_SYNTHESIZER -> dev.astralindustries.registry.AstralSounds.ANTIMATTER;
                case DARK_ENERGY_RECEIVER -> dev.astralindustries.registry.AstralSounds.DARK_ENERGY;
                default -> null;
            };
            if (cue != null) dev.astralindustries.registry.AstralSounds.machine(world, getBlockPos(), cue.get());
        }
        BlockState visual = state.setValue(MachineBlock.ACTIVE, active);
        if (state.hasProperty(AdvancedProcessBlock.PHASE)) {
            boolean linked = switch(kind) {
                case ORBITAL_REFINER -> FlightSite.at(world)!=null && FlightSite.at(world).isStation();
                case ANTIMATTER_SYNTHESIZER -> synthesisLink==SynthesisLink.READY;
                case DARK_ENERGY_RECEIVER -> darkEnergyLink==DarkEnergyLink.READY;
                default -> false;
            };
            int pose = !linked && !inventory.getItem(0).isEmpty()?11:
                       progress>0?(active?Math.min(8,1+(int)((long)progress*8/Math.max(1,kind.workTicks()))):9):
                       !inventory.getItem(kind.inputSlots).isEmpty()?10:0;
            visual=visual.setValue(AdvancedProcessBlock.PHASE,pose);
        }
        if (kind == Kind.ORBITAL_RECEIVER && state.hasProperty(ReceiverBlock.COLLECTING)) visual=visual.setValue(ReceiverBlock.COLLECTING,collecting).setValue(ReceiverBlock.LEVEL,BatteryBlock.gauge(energy.getAmountAsLong(),energy.getCapacityAsLong()));
        if (state.hasProperty(LifeSupportBlock.PHASE)) {
            if (kind == Kind.OXYGENATOR) visual=visual.setValue(LifeSupportBlock.PHASE,progress>0?(active?1:2):!inventory.getItem(kind.inputSlots).isEmpty()?3:0);
            if (kind == Kind.PRESSURE_CONTROLLER) visual=visual.setValue(LifeSupportBlock.PHASE,habitatPressurized?3:habitatSealed?2:stored()>0?1:0);
        }
        if (kind.storesEnergyForDistribution() && state.hasProperty(BatteryBlock.LEVEL)) visual=visual.setValue(BatteryBlock.LEVEL,BatteryBlock.gauge(energy.getAmountAsLong(),energy.getCapacityAsLong()));
        if (kind == Kind.PRESS && state.hasProperty(PressBlock.PHASE)) {
            // Server-derived pose; no visual-only inventory or energy mutations.
            int phase = progress > 0 ? Math.min(11, 1 + (int)((long) progress * 11 / Math.max(1, kind.workTicks())))
                    : inventory.getItem(kind.inputSlots).isEmpty() ? 0 : 12;
            visual = visual.setValue(PressBlock.PHASE, phase);
        }
        if (kind == Kind.GENERATOR && state.hasProperty(GeneratorBlock.BURNING)) visual=visual.setValue(GeneratorBlock.BURNING,burning).setValue(GeneratorBlock.COAL_LOADED,!inventory.getItem(0).isEmpty());
        if (kind == Kind.AEROSPACE_FORGE && state.hasProperty(ForgeBlock.PHASE)) visual=visual.setValue(ForgeBlock.PHASE, progress>0 ? (progress*2<kind.workTicks()?1:2) : inventory.getItem(kind.inputSlots).isEmpty()?0:3);
        if (kind == Kind.ALLOY_SMELTER && state.hasProperty(SmelterBlock.PHASE)) visual=visual.setValue(SmelterBlock.PHASE, progress>0 ? (progress*2<kind.workTicks()?1:2) : (!inventory.getItem(kind.inputSlots).isEmpty() || fluidTanks.getAmountAsInt(MachineFluidTanks.OUTPUT)>0) ? 3:0);
        if (kind == Kind.OIL_PUMP && state.hasProperty(PumpBlock.PHASE)) visual=visual.setValue(PumpBlock.PHASE,progress>0 ? Math.min(12,1+(int)((long)progress*12/Math.max(1,kind.workTicks()))):0).setValue(PumpBlock.READY,!inventory.getItem(kind.inputSlots).isEmpty() || fluidTanks.getAmountAsInt(MachineFluidTanks.OUTPUT)>0);
        if (kind == Kind.OIL_REFINERY && state.hasProperty(RefineryBlock.INPUT_LEVEL)) {
            int bucket=PropellantFluids.MILLIBUCKETS_PER_BUCKET;
            int in=Math.min(8,(fluidTanks.getAmountAsInt(MachineFluidTanks.INPUT)+bucket-1)/bucket);
            int out=Math.min(8,(fluidTanks.getAmountAsInt(MachineFluidTanks.OUTPUT)+bucket-1)/bucket);
            if(in>0 && fluidTanks.getResource(MachineFluidTanks.INPUT).getFluid()==MethaneFluids.STILL.get()) in+=8;
            visual=visual.setValue(RefineryBlock.INPUT_LEVEL,in).setValue(RefineryBlock.OUTPUT_LEVEL,out).setValue(RefineryBlock.ITEM_READY,!inventory.getItem(kind.inputSlots).isEmpty());
        }
        if (state != visual) world.setBlock(getBlockPos(), visual, Block.UPDATE_CLIENTS);
    }

    /**
     * Moves up to the per-tick transfer budget to reachable receivers (TA-02 fairness).
     *
     * <p>Eligible receivers first receive an equal share of the budget in round-robin order starting at a
     * persistent cursor; a second pass redistributes whatever full or skipped receivers did not take.
     * Every move runs in a transaction, so energy is conserved exactly: the source is debited precisely
     * what the destination accepted, and uncommitted inserts roll back.
     */
    private boolean distributeEnergy(ServerLevel world) {
        int budget = Math.min(IndustrialConfig.TRANSFER_FE_PER_TICK.get(), stored());
        if (budget <= 0) return false;
        var receivers = new ArrayList<EnergyHandler>();
        var search=EnergyRoutes.find(world,getBlockPos()); var routes=new ArrayList<EnergyRoutes.Target>(); for (EnergyRoutes.Target target : search.targets()) {
            if (kind.storesEnergyForDistribution() && world.getBlockEntity(target.pos()) instanceof MachineEntity other
                    && other.kind.storesEnergyForDistribution()) continue;
            EnergyHandler receiver = world.getCapability(Capabilities.Energy.BLOCK, target.pos(), target.face());
            if (receiver == null || receiver == energy) continue;
            receivers.add(receiver); routes.add(target);
        }
        int count = receivers.size();
        if (count == 0) return false;
        int start = Math.floorMod(transferCursor, count);
        int[] weights=priorityWeights(world,routes);int totalWeight=java.util.Arrays.stream(weights).sum();int initialBudget=budget;int share = Math.max(1, budget / count);
        boolean movedAny = false;
        int lastServed = -1;
        for (int pass = 0; pass < 2 && budget > 0; pass++) {
            for (int i = 0; i < count && budget > 0; i++) {
                int index = (start + i) % count;
                int weightedShare=totalWeight==count?share:Math.max(1,(int)((long)initialBudget*weights[index]/totalWeight));int offer = pass == 0 ? Math.min(weightedShare, budget) : budget;
                try (Transaction tx = Transaction.openRoot()) {
                    int moved = receivers.get(index).insert(offer, tx);
                    if (moved > 0 && energy.extract(moved, tx) == moved) {
                        tx.commit();
                        budget -= moved; search.pulse(world,routes.get(index));
                        movedAny = true;
                        lastServed = index;
                    }
                }
            }
        }
        if (lastServed >= 0) {
            transferCursor = lastServed + 1;
            setChanged();
        }
        return movedAny;
    }

    private boolean tickOrbitalReceiver(ServerLevel world, int stored) {
        BlockPos pos = getBlockPos();
        if (FlightSite.at(world) != FlightSite.STATION || !pos.equals(OrbitalStation.SOLAR_RECEIVER)) return false;
        int capacity = DysonArray.receiverCapacityAtStation(world);
        if (capacity == 0) return false;
        long now = OrbitalLogistics.clock(world);
        var logistics = OrbitalLogistics.get(world);
        var dyson = DysonArray.get(world);
        logistics.update(now);
        dyson.deliver(now);
        int rate = dyson.drawSolar(now, logistics.solarRate(), Math.min(capacity, kind.capacity() - stored));
        if (rate == 0 || stored == kind.capacity()) return false;
        energy.set(Math.min(kind.capacity(), stored + rate));
        return true;
    }

    private boolean tickPressureController(ServerLevel world, int stored) {
        if (habitatScanCountdown-- <= 0) {
            HabitatPressure.Volume volume = HabitatPressure.scan(world, getBlockPos());
            habitatAir = volume.airCells();
            habitatSealed = volume.sealed();
            habitatScanCountdown = 19;
        }
        int cost = IndustrialConfig.HABITAT_PRESSURE_FE_PER_TICK.get();
        habitatPressurized = habitatSealed && stored >= cost;
        if (!habitatPressurized) return false;
        if (cost > 0) energy.set(stored - cost);
        for (ServerPlayer player : world.players()) {
            BlockPos feet = player.blockPosition();
            if (habitatAir.contains(feet) && habitatAir.contains(feet.above())) {
                MoonSurvival.markHabitatProtected(player);
            }
        }
        setChanged();
        return true;
    }

    private boolean tickOilPump(ServerLevel world, int stored) {
        int cost = IndustrialConfig.OIL_PUMP_FE_PER_TICK.get();
        int batch = PropellantFluids.MILLIBUCKETS_PER_BUCKET;
        boolean titan = world.dimension().identifier().equals(dev.astralindustries.rocket.FlightSite.TITAN.dimension());
        if ((!titan && !world.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) || stored < cost) return false;
        var crude = FluidResource.of(titan ? MethaneFluids.STILL.get() : OilFluids.STILL.get());
        boolean useCanister = !titan && kind.accepts(0, inventory.getItem(0));
        ItemStack output = inventory.getItem(1);
        boolean canFillCanister = output.isEmpty()
                || output.is(AstralContent.CRUDE_OIL.get()) && output.getCount() < output.getMaxStackSize();
        if (useCanister ? !canFillCanister : !fluidTanks.canProduce(crude, batch)) return false;
        BlockPos deposit = depositBelow(world, getBlockPos(), titan ? MethaneFluids::isDeposit : OilFluids::isDeposit);
        if (deposit == null) {
            if (progress > 0) {
                progress = 0;
                setChanged();
            }
            return false;
        }
        if (progress + 1 == kind.workTicks()) {
            var spent = world.getBlockState(deposit).is(Machines.OIL_RESERVOIR.get())
                    ? (deposit.getY() < 0 ? Blocks.DEEPSLATE : Blocks.STONE) : Blocks.AIR;
            if (useCanister) {
                if (!world.setBlockAndUpdate(deposit, spent.defaultBlockState())) return false;
                inventory.removeItem(0, 1);
                inventory.setItem(1, new ItemStack(AstralContent.CRUDE_OIL.get(), output.getCount() + 1));
            } else {
                try (Transaction tx = Transaction.openRoot()) {
                    if (fluidTanks.produce(crude, batch, tx) != batch
                            || !world.setBlockAndUpdate(deposit, spent.defaultBlockState())) return false;
                    tx.commit();
                }
            }
            if(titan)titanEvidence|=1;
            progress = 0;
        } else {
            progress++;
        }
        energy.set(stored - cost);
        setChanged();
        return true;
    }

    private boolean tickOilRefinery(ServerLevel world, int stored) {
        var input = new SingleRecipeInput(inventory.getItem(0));
        var recipe = world.recipeAccess().getRecipeFor(OilRefiningRecipe.TYPE.get(), input, world).orElse(null);
        if (recipe != null || fluidTanks.getAmountAsInt(MachineFluidTanks.INPUT) == 0) {
            return process(recipe, input, stored, IndustrialConfig.OIL_REFINERY_FE_PER_TICK.get());
        }
        var fluid = fluidTanks.getResource(MachineFluidTanks.INPUT);
        if (fluid.getFluid() == MethaneFluids.STILL.get()) {
            return tickTitanPolymer(world, fluid, stored);
        }
        int bucket = PropellantFluids.MILLIBUCKETS_PER_BUCKET;
        return processFluid(FLUID_OIL_REFINING, PropellantFluids.REFINED_OIL.get(), bucket, bucket, stored,
                IndustrialConfig.OIL_REFINERY_FE_PER_TICK.get());
    }

    private boolean tickTitanPolymer(ServerLevel world, FluidResource methane, int stored) {
        int cost = IndustrialConfig.OIL_REFINERY_FE_PER_TICK.get();
        selectRecipe(FLUID_TITAN_POLYMER);
        if (!world.dimension().identifier().equals(FlightSite.TITAN.dimension())
                || !inventory.getItem(0).isEmpty()
                || stored < cost || fluidTanks.getAmountAsInt(MachineFluidTanks.INPUT) < METHANE_PER_POLYMER) return false;
        int slot = kind.inputSlots;
        var result = new ItemStack(AstralContent.TITAN_POLYMER.get());
        var existing = inventory.getItem(slot);
        if (!existing.isEmpty() && (!ItemStack.isSameItemSameComponents(existing, result)
                || existing.getCount() >= result.getMaxStackSize())) return false;
        if (progress + 1 >= kind.workTicks()) {
            try (Transaction tx = Transaction.openRoot()) {
                if (fluidTanks.consume(methane, METHANE_PER_POLYMER, tx) != METHANE_PER_POLYMER) return false;
                inventory.setItem(slot, result.copyWithCount(existing.getCount() + 1));
                tx.commit();
            }
            progress = 0;
        } else progress++;
        energy.set(stored - cost);
        setChanged();
        return true;
    }

    static BlockPos oilBelow(ServerLevel world, BlockPos pump) {
        return depositBelow(world, pump, OilFluids::isDeposit);
    }

    private static BlockPos depositBelow(ServerLevel world, BlockPos pump,
                                         java.util.function.Predicate<BlockState> isDeposit) {
        for (int depth = 1; depth <= 8 && pump.getY() - depth >= world.getMinY(); depth++) {
            BlockPos center = pump.below(depth);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
                if (world.hasChunkAt(pos) && isDeposit.test(world.getBlockState(pos))) return pos.immutable();
            }
        }
        return null;
    }

    private boolean tickPress(ServerLevel world, int stored) {
        ItemStack input = inventory.getItem(0);
        var recipeInput = new SingleRecipeInput(input);
        var recipe = world.recipeAccess().getRecipeFor(PressRecipe.TYPE.get(), recipeInput, world).orElse(null);
        return process(recipe, recipeInput, stored, IndustrialConfig.PRESS_FE_PER_TICK.get());
    }

    private boolean tickForging(ServerLevel world, int stored) {
        var input = new AlloyRecipe.Input(inventory.getItem(0), inventory.getItem(1));
        var recipe = world.recipeAccess().getRecipeFor(ForgingRecipe.TYPE.get(), input, world).orElse(null);
        return process(recipe, input, stored, IndustrialConfig.ALLOY_SMELTER_FE_PER_TICK.get());
    }

    private boolean tickAlloy(ServerLevel world, int stored) {
        var input = new AlloyRecipe.Input(inventory.getItem(0), inventory.getItem(1));
        var recipe = world.recipeAccess().getRecipeFor(AlloyRecipe.TYPE.get(), input, world).orElse(null);
        if (recipe == null && inventory.getItem(1).is(Items.COPPER_INGOT)) {
            var fluid = fluidTanks.getResource(MachineFluidTanks.INPUT).getFluid();
            int fuelUnit = PropellantFluids.MILLIBUCKETS_PER_FUEL_ITEM;
            if (fluid == MethaneFluids.STILL.get() && inventory.getItem(0).isEmpty()) {
                int bucket = PropellantFluids.MILLIBUCKETS_PER_BUCKET;
                return processFluid(FLUID_METHANE_FUEL, PropellantFluids.ROCKET_FUEL.get(), 2 * bucket, bucket, stored,
                        IndustrialConfig.ALLOY_SMELTER_FE_PER_TICK.get(), 1);
            }
            if (fluid == PropellantFluids.REFINED_OIL.get() && inventory.getItem(0).isEmpty()) {
                int bucket = PropellantFluids.MILLIBUCKETS_PER_BUCKET;
                return processFluid(FLUID_ROCKET_FUEL, PropellantFluids.ROCKET_FUEL.get(), bucket, bucket, stored,
                        IndustrialConfig.ALLOY_SMELTER_FE_PER_TICK.get(), 1);
            }
            if (fluid == PropellantFluids.ROCKET_FUEL.get() && inventory.getItem(0).is(Machines.EUROPA_ICE.get().asItem())) {
                return processFluid(FLUID_CRYOGENIC_FUEL, PropellantFluids.CRYOGENIC_FUEL.get(), fuelUnit,
                        CRYOGENIC_FUEL_UNITS_PER_BATCH * fuelUnit, stored, IndustrialConfig.ALLOY_SMELTER_FE_PER_TICK.get(), 0, 1);
            }
        }
        return process(recipe, input, stored, IndustrialConfig.ALLOY_SMELTER_FE_PER_TICK.get());
    }

    private boolean processFluid(Identifier id, Fluid product, int required, int produced, int stored, int cost,
                                 int... additives) {
        selectRecipe(id);
        var output = FluidResource.of(product);
        if (stored < cost || fluidTanks.getAmountAsInt(MachineFluidTanks.INPUT) < required
                || !fluidTanks.canProduce(output, produced)) return false;
        if (progress + 1 >= kind.workTicks()) {
            var input = fluidTanks.getResource(MachineFluidTanks.INPUT);
            try (Transaction tx = Transaction.openRoot()) {
                if (fluidTanks.consume(input, required, tx) != required
                        || fluidTanks.produce(output, produced, tx) != produced) return false;
                tx.commit();
            }
            if(FLUID_METHANE_FUEL.equals(id)&&level!=null&&FlightSite.at(level)==FlightSite.TITAN)titanEvidence|=2;
            for (int slot : additives) inventory.removeItem(slot, 1);
            progress = 0;
        } else {
            progress++;
        }
        energy.set(stored - cost);
        setChanged();
        return true;
    }

    private boolean tickOxygenator(ServerLevel world, int stored) {
        ItemStack input = inventory.getItem(0);
        var recipeInput = new SingleRecipeInput(input);
        var recipe = world.recipeAccess().getRecipeFor(OxygenRecipe.TYPE.get(), recipeInput, world).orElse(null);
        return process(recipe, recipeInput, stored, IndustrialConfig.OXYGENATOR_FE_PER_TICK.get());
    }

    private boolean tickDarkEnergy(ServerLevel world, int stored) {
        FlightSite site = FlightSite.at(world);
        if (site == null || !site.isStation()) {
            darkEnergyLink = DarkEnergyLink.STATION_REQUIRED;
            darkEnergyPairs = 0; darkEnergyWorkRate = 0;
            return false;
        }
        var ring = BlackHoleArray.get(world);
        long now = OrbitalLogistics.clock(world);
        darkEnergyPairs = ring.isCommissioned(now) ? ring.activePairs() : 0; darkEnergyWorkRate = ring.workRate();
        darkEnergyLink = darkEnergyPairs > 0 ? DarkEnergyLink.READY : DarkEnergyLink.RING_REQUIRED;
        ItemStack cell = inventory.getItem(0);
        if (cell.isEmpty()) return false;
        var input = new SingleRecipeInput(cell);
        var recipe = world.recipeAccess().getRecipeFor(DarkEnergyExtractionRecipe.TYPE.get(), input, world).orElse(null);
        return process(recipe, input, darkEnergyPairs > 0 ? stored : 0, IndustrialConfig.DARK_ENERGY_FE_PER_WORK_UNIT.get(), ring, now);
    }

    private boolean tickSynthesis(ServerLevel world, int stored) {
        synthesisLink = checkSynthesisLink(world);
        var input = CraftingInput.of(2, 1, List.of(inventory.getItem(0), inventory.getItem(1)));
        var recipe = world.recipeAccess().getRecipeFor(AntimatterSynthesisRecipe.TYPE.get(), input, world).orElse(null);
        return process(recipe, input, synthesisLink == SynthesisLink.READY ? stored : 0,
                IndustrialConfig.ANTIMATTER_SYNTHESIS_FE_PER_TICK.get());
    }

    private static SynthesisLink checkSynthesisLink(ServerLevel world) {
        if (FlightSite.at(world) != FlightSite.STATION) return SynthesisLink.STATION_REQUIRED;
        var dyson = DysonArray.get(world);
        dyson.deliver(OrbitalLogistics.clock(world));
        if (dyson.calibratedSectors() < DysonArray.SECTORS) return SynthesisLink.SPHERE_REQUIRED;
        if (DysonArray.receiverCapacity(world) != DysonArray.ADVANCED_CAPACITY) return SynthesisLink.RECEIVER_REQUIRED;
        return SynthesisLink.READY;
    }

    private String recipeSaveKey() {
        return switch (kind) {
            case ALLOY_SMELTER -> "alloy_recipe";
            case AEROSPACE_FORGE -> "forging_recipe";
            case ANTIMATTER_SYNTHESIZER -> "antimatter_recipe";
            case DARK_ENERGY_RECEIVER -> "dark_energy_recipe";
            case OXYGENATOR -> "oxygen_recipe";
            case ORBITAL_REFINER -> "orbital_refining_recipe";
            case OIL_REFINERY -> "oil_refining_recipe";
            default -> "press_recipe";
        };
    }

    private <I extends RecipeInput> boolean process(RecipeHolder<? extends Recipe<I>> recipe, I input, int stored, int cost) {
        return process(recipe, input, stored, cost, null, 0);
    }

    private <I extends RecipeInput> boolean process(RecipeHolder<? extends Recipe<I>> recipe, I input, int stored,
                                                   int cost, BlackHoleArray ring, long now) {
        selectRecipe(recipe == null ? null : recipe.id().identifier());
        if (recipe == null || stored < cost) return false;
        ItemStack result = recipe.value().assemble(input);
        if (result.isEmpty()) return false;
        int outputSlot = kind.inputSlots;
        ItemStack output = inventory.getItem(outputSlot);
        int count = output.getCount() + result.getCount();
        if (count > result.getMaxStackSize()
                || (!output.isEmpty() && !ItemStack.isSameItemSameComponents(output, result))) return false;
        int work = ring == null ? 1 : ring.claimWork(now, affordableWork(stored, cost, kind.workTicks() - progress));
        if (work == 0) return false;
        energy.set(stored - cost * work);
        progress += work;
        if (progress >= kind.workTicks()) {
            progress = 0;
            for (int slot = 0; slot < outputSlot; slot++) inventory.removeItem(slot, 1);
            inventory.setItem(outputSlot, result.copyWithCount(count));
        }
        setChanged();
        return true;
    }

    static int affordableWork(int stored, int cost, int remaining) {
        return Math.max(0, Math.min(stored / Math.max(1, cost), remaining));
    }

    private void selectRecipe(Identifier id) {
        if (!Objects.equals(id, activeRecipe)) {
            activeRecipe = id;
            progress = 0;
            setChanged();
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, path);
    }

    private boolean storesBatteryItemEnergy() {
        return kind == Kind.BATTERY || kind == Kind.DARK_ENERGY_BATTERY;
    }

    @Override protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter input) {
        super.applyImplicitComponents(input);
        if (storesBatteryItemEnergy()) {
            Integer charge = input.get(Machines.BATTERY_ENERGY.get());
            if (charge != null) energy.set(Math.clamp(charge, 0, energy.getCapacityAsInt()));
        }
    }
    @Override protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (storesBatteryItemEnergy() && stored() > 0) builder.set(Machines.BATTERY_ENERGY.get(), stored());
    }
    @Override public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        if (storesBatteryItemEnergy()) output.discard("energy");
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.storeNullable("aris_management_owner",net.minecraft.core.UUIDUtil.CODEC,managementOwner);if(industrialPaused)out.putBoolean("aris_industrial_paused",true);if(highPriority)out.putBoolean("aris_energy_priority",true);out.putInt("energy", stored());
        out.putInt("burn", burn);
        out.putInt("progress", progress);
        if(titanEvidence!=0)out.putInt("titan_industrial_evidence",titanEvidence);
        out.putInt("transfer_cursor", transferCursor);
        if (kind == Kind.DARK_ENERGY_RECEIVER) out.putBoolean("dark_energy_work_units", true);
        out.storeNullable(recipeSaveKey(), Identifier.CODEC, activeRecipe);
        if (fluidTanks != null) fluidTanks.save(out);
        for (int slot = 0; slot < kind.slots; slot++) {
            out.store("slot_" + slot, ItemStack.OPTIONAL_CODEC, inventory.getItem(slot));
        }
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        managementOwner=in.read("aris_management_owner",net.minecraft.core.UUIDUtil.CODEC).orElse(null);industrialPaused=managementOwner!=null&&industrialSupported()&&in.getBooleanOr("aris_industrial_paused",false);highPriority=managementOwner!=null&&energyPrioritySupported()&&in.getBooleanOr("aris_energy_priority",false);energy.set(Math.clamp(in.getIntOr("energy", 0), 0, kind.capacity()));
        burn = Math.clamp(in.getIntOr("burn", 0), 0, IndustrialConfig.GENERATOR_FUEL_TICKS.get());
        titanEvidence=in.getIntOr("titan_industrial_evidence",0)&3;
        int savedProgress = in.getIntOr("progress", 0);
        if (kind == Kind.DARK_ENERGY_RECEIVER && !in.getBooleanOr("dark_energy_work_units", false)) {
            // Old receivers stored progress in a 400-tick cycle.
            savedProgress = Math.clamp(savedProgress, 0, 399) * kind.workTicks() / 400;
        }
        progress = Math.clamp(savedProgress, 0, Math.max(0, kind.workTicks() - 1));
        transferCursor = Math.max(0, in.getIntOr("transfer_cursor", 0));
        activeRecipe = in.read(recipeSaveKey(), Identifier.CODEC).orElseGet(() ->
                kind == Kind.PRESS && progress > 0 && in.getIntOr("input", 0) > 0
                        ? Identifier.fromNamespaceAndPath("astral_industries", "press_aerospace_plate")
                        : null);
        if (fluidTanks != null) fluidTanks.load(in);
        switch (kind) {
            case GENERATOR -> inventory.setItem(0, in.read("slot_0", ItemStack.OPTIONAL_CODEC).orElseGet(
                    () -> new ItemStack(Items.COAL, Math.clamp(in.getIntOr("fuel", 0), 0, 64))));
            case PRESS -> {
                inventory.setItem(0, in.read("slot_0", ItemStack.OPTIONAL_CODEC).orElseGet(
                        () -> new ItemStack(AstralContent.AEROSPACE_STEEL.get(), Math.clamp(in.getIntOr("input", 0), 0, 64))));
                inventory.setItem(1, in.read("slot_1", ItemStack.OPTIONAL_CODEC).orElseGet(
                        () -> new ItemStack(AstralContent.AEROSPACE_PLATE.get(), Math.clamp(in.getIntOr("output", 0), 0, 64))));
            }
            case ALLOY_SMELTER, AEROSPACE_FORGE, OXYGENATOR, ORBITAL_REFINER, OIL_PUMP, OIL_REFINERY, ANTIMATTER_SYNTHESIZER, DARK_ENERGY_RECEIVER -> {
                for (int slot = 0; slot < kind.slots; slot++) {
                    inventory.setItem(slot, in.read("slot_" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
                }
            }
            case PRESSURE_CONTROLLER -> { }
            case BATTERY, DARK_ENERGY_BATTERY, ORBITAL_RECEIVER -> { }
        }
    }

    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (getLevel() instanceof ServerLevel world) {
            for (int slot = 0; slot < kind.slots; slot++) {
                Block.popResource(world, pos, inventory.removeItemNoUpdate(slot));
            }
        }
        super.preRemoveSideEffects(pos, state);
    }

    private final class Inventory extends SimpleContainer implements WorldlyContainer {
        Inventory() { super(kind.slots); }

        @Override public void setChanged() { MachineEntity.this.setChanged(); }
        @Override public boolean stillValid(Player player) {
            return net.minecraft.world.Container.stillValidBlockEntity(MachineEntity.this, player);
        }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return acceptsInput(slot, stack); }
        @Override public int[] getSlotsForFace(Direction side) {
            return switch (kind) {
                case BATTERY, DARK_ENERGY_BATTERY, ORBITAL_RECEIVER -> new int[0];
                case PRESSURE_CONTROLLER -> new int[0];
                case GENERATOR -> side == Direction.DOWN ? new int[0] : new int[]{0};
                case PRESS, OXYGENATOR, ORBITAL_REFINER, OIL_PUMP, OIL_REFINERY, DARK_ENERGY_RECEIVER -> new int[]{side == Direction.DOWN ? 1 : 0};
                case ALLOY_SMELTER, AEROSPACE_FORGE, ANTIMATTER_SYNTHESIZER -> new int[]{switch (side) {
                    case UP -> 0;
                    case DOWN -> 2;
                    default -> 1;
                }};
            };
        }
        @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side != Direction.DOWN && canPlaceItem(slot, stack);
        }
        @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return kind.processesRecipes() && slot == kind.inputSlots && side == Direction.DOWN;
        }
    }
}






