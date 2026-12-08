package snownee.lychee.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DropperBlock;
import net.minecraft.world.level.block.Fallable;
import snownee.lychee.LycheeConfig;
import snownee.lychee.LycheeTags;
import snownee.lychee.util.CommonProxy;

@Mixin(DropItemDispenseBehavior.class)
public abstract class DropItemDispenseBehaviorMixin {

	@Inject(method = "execute", at = @At("HEAD"), cancellable = true)
	private void lychee_placeBlock(
			BlockSource source,
			ItemStack stack,
			CallbackInfoReturnable<DispenseBehavior.DispenseResult> cir) {
		if (source.state().getBlock() instanceof DropperBlock) {
			return;
		}
		if (!(stack.getItem() instanceof BlockItem item)) {
			return;
		}
		if (!(
				stack.is(LycheeTags.DISPENSER_PLACEMENT) ||
						LycheeConfig.dispenserFallableBlockPlacement && item.getBlock() instanceof Fallable)) {
			return;
		}
		Direction direction = source.state().getValue(DispenserBlock.FACING);
		// the vanilla behavior splits a single item off before dropping it, so do the same here and hand the
		// placement over to the real stack contents: a consumed copy means the block was placed
		ItemStack dispensed = stack.split(1);
		if (CommonProxy.dispensePlacement(source, dispensed, direction)) {
			cir.setReturnValue(DispenseBehavior.DispenseResult.success(stack));
		} else {
			stack.grow(dispensed.getCount());
		}
	}
}
