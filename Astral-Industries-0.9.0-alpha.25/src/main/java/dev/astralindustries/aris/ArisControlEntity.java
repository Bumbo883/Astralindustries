package dev.astralindustries.aris;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.*;
public final class ArisControlEntity extends BlockEntity {
 private UUID owner;
 public ArisControlEntity(BlockPos pos,BlockState state){super(ArisContent.CONTROL_ENTITY.get(),pos,state);}
 public boolean owns(ServerPlayer p){return p.getUUID().equals(owner);}
 public boolean access(ServerPlayer p){if(!(level instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD||ArisRegistry.get(l).record(p.getUUID())==null)return false;if(owner==null){owner=p.getUUID();setChanged();}return owns(p);}
 public SimpleContainer modules(ServerPlayer p){if(!(level instanceof ServerLevel l)||!owns(p))throw new IllegalArgumentException("Foreign control station");return ArisRegistry.get(l).modules(owner);}
 public ArisRegistry.Unit unit(ServerPlayer p){return level instanceof ServerLevel l&&owns(p)?ArisRegistry.get(l).record(owner):null;}
 public int mode(ServerPlayer p){var u=unit(p);if(u==null||!u.known())return 0;if(u.dead())return 1;if(!(level instanceof ServerLevel l))return 0;for(var world:l.getServer().getAllLevels())if(world.getEntity(u.physical()) instanceof ArisEntity ar&&owner.equals(ar.owner())&&!ar.isRemoved())return ar.standby()?3:ar.worker()?5:4;return 2;}
 @Override protected void saveAdditional(ValueOutput out){super.saveAdditional(out);if(owner!=null)out.store("owner",UUIDUtil.CODEC,owner);}
 @Override protected void loadAdditional(ValueInput in){super.loadAdditional(in);owner=in.read("owner",UUIDUtil.CODEC).orElse(null);}
}
