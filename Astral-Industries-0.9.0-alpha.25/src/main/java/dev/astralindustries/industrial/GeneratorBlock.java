package dev.astralindustries.industrial;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
public final class GeneratorBlock extends MachineBlock {
    public static final BooleanProperty BURNING=BooleanProperty.create("burning");
    public static final BooleanProperty COAL_LOADED=BooleanProperty.create("coal_loaded");
    public GeneratorBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(BURNING,false).setValue(COAL_LOADED,false));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){super.createBlockStateDefinition(b);b.add(BURNING,COAL_LOADED);}
    @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource r){
        if(s.getValue(BURNING)&&l.isEmptyBlock(p.above())&&r.nextInt(3)==0)
            l.addParticle(ParticleTypes.SMOKE,p.getX()+0.25+(r.nextDouble()-.5)*.08,p.getY()+1.01,p.getZ()+.79+(r.nextDouble()-.5)*.08,0,.025,0);
    }
}
