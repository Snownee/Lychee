package snownee.lychee.gametest.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.ReportGameListener;
import net.minecraft.server.level.ServerLevel;

import snownee.lychee.gametest.LycheeGameTestCommand;

@Mixin(ReportGameListener.class)
public abstract class ReportGameListenerMixin {
	@Inject(method = "say", at = @At("HEAD"), cancellable = true)
	private static void lychee$suppressTestChat(ServerLevel level, ChatFormatting formatting, String message, CallbackInfo ci) {
		if (LycheeGameTestCommand.shouldSuppressTestChat()) {
			ci.cancel();
		}
	}
}
