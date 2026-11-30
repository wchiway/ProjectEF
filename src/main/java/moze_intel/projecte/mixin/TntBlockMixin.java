package moze_intel.projecte.mixin;

import moze_intel.projecte.gameObjs.blocks.ProjectETNT;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Routes static vanilla ignition calls through the custom ProjectEF TNT entity while the block is
 * still present. Fire spread replaces the block before priming, so {@link FireBlockMixin} handles
 * that path separately. Like {@link TntBlock#prime}, this returns false on the client or when the
 * server has TNT disabled, and true after spawning the custom entity.
 */
@Mixin(TntBlock.class)
public abstract class TntBlockMixin {

	@Inject(method = "prime(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
	private static void projecte$primeCustomTnt(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (level.getBlockState(pos).getBlock() instanceof ProjectETNT tnt) {
			if (level instanceof ServerLevel serverLevel && serverLevel.getGameRules().get(GameRules.TNT_EXPLODES)) {
				tnt.createAndAddEntity(serverLevel, pos, null);
				serverLevel.gameEvent(null, GameEvent.PRIME_FUSE, pos);
				cir.setReturnValue(true);
			} else {
				cir.setReturnValue(false);
			}
		}
	}
}
