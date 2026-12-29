package dev.astralindustries.aris;
import dev.astralindustries.AstralIndustries;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
/** Reject obsolete or unregistered physical representations before entity-manager insertion.
 * Never loads a chunk: only reads the existing global identity ledger.
 */
@EventBusSubscriber(modid=AstralIndustries.MOD_ID)
public final class ArisIdentityEvents {
 @SubscribeEvent(priority=EventPriority.HIGHEST)
 public static void joining(EntityJoinLevelEvent event){
  if(!(event.getLevel() instanceof ServerLevel l)||!(event.getEntity() instanceof ArisEntity robot))return;
  var owner=robot.owner();
  if(owner==null||!ArisRegistry.get(l).current(owner,robot.getUUID())){
   event.setCanceled(true);
   LogUtils.getLogger().info("A.R.I.S. rejected unregistered/obsolete physical identity {}",robot.getUUID());return;
  }
  robot.setTier(ArisRegistry.get(l).record(owner).tier());
 }
}
