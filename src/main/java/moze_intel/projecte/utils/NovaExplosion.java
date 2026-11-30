package moze_intel.projecte.utils;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class NovaExplosion extends ServerExplosion {

	private final List<BlockPos> particlePositions = new ArrayList<>();

	public NovaExplosion(ServerLevel level, @Nullable Entity entity, double x, double y, double z, float radius, BlockInteraction mode) {
		// Vanilla handles resistance, entity damage, knockback and the explosion game event. Nova explosions cause no fire.
		super(level, entity, null, null, new Vec3(x, y, z), radius, false, mode);
	}

	// Widened by the class tweaker: collect all normal block drops at the placer instead of scattering them.
	@Override
	protected void interactWithBlocks(List<BlockPos> toBlow) {
		particlePositions.clear();
		NonNullList<ItemStack> allDrops = NonNullList.create();
		Util.shuffle(toBlow, level().getRandom());
		for (BlockPos pos : toBlow) {
			BlockState state = level().getBlockState(pos);
			if (!state.isAir()) {
				particlePositions.add(pos);
			}
			state.onExplosionHit(level(), pos, this, (stack, position) -> allDrops.add(stack));
		}
		LivingEntity placer = getIndirectSourceEntity();
		WorldHelper.createLootDrop(allDrops, level(), placer == null ? center() : placer.position());
	}

	public List<BlockPos> getParticlePositions() {
		return List.copyOf(particlePositions);
	}
}
