package snownee.lychee.gametest.mixin;

import java.util.function.Function;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

import snownee.lychee.gametest.LycheeGameTestCommand;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
	@Inject(method = "broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", at = @At("HEAD"), cancellable = true)
	private void lychee$suppressSystemMessage(Component message, boolean bypassHiddenChat, CallbackInfo ci) {
		if (LycheeGameTestCommand.shouldSuppressTestChat()) {
			ci.cancel();
		}
	}

	@Inject(method = "broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Ljava/util/function/Function;Z)V", at = @At("HEAD"), cancellable = true)
	private void lychee$suppressFormattedSystemMessage(
			Component message,
			Function<ServerPlayer, Component> formatter,
			boolean bypassHiddenChat,
			CallbackInfo ci
	) {
		if (LycheeGameTestCommand.shouldSuppressTestChat()) {
			ci.cancel();
		}
	}
}
