package snownee.lychee.mixin.recipes.randomblockticking;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import snownee.lychee.LootContextKeys;
import snownee.lychee.RecipeTypes;
import snownee.lychee.util.RandomlyTickable;
import snownee.lychee.util.context.LycheeContext;
import snownee.lychee.util.context.LycheeContextKey;

@Mixin(BlockStateBase.class)
public class BlockStateMixin {

	@Inject(at = @At("HEAD"), method = "isRandomlyTicking", cancellable = true)
	private void isRandomlyTicking(CallbackInfoReturnable<Boolean> cir) {
		@SuppressWarnings("DataFlowIssue") var blockState = (BlockState) (Object) this;
		if (((RandomlyTickable) blockState.getBlock()).lychee$isTickable(blockState)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(at = @At("HEAD"), method = "randomTick", cancellable = true)
	private void randomTick(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		@SuppressWarnings("DataFlowIssue") var blockState = (BlockState) (Object) this;

		var block = (RandomlyTickable) blockState.getBlock();
		if (block.lychee$isTickable(blockState)) {
			var context = new LycheeContext();
			context.put(LycheeContextKey.LEVEL, level);
			context.put(LycheeContextKey.RANDOM, random);
			var lootParams = context.initLootParams(RecipeTypes.RANDOM_BLOCK_TICKING);
			lootParams.set(LootContextParams.BLOCK_STATE, blockState);
			lootParams.set(LootContextParams.ORIGIN, Vec3.atCenterOf(pos));
			lootParams.set(LootContextKeys.BLOCK_POS, pos);
			var result = RecipeTypes.RANDOM_BLOCK_TICKING.process(level, blockState, context);
			if (result != null && result.getSecond().avoidDefault) {
				ci.cancel();
			}
		}
	}
}
