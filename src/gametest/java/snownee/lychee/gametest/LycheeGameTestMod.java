package snownee.lychee.gametest;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class LycheeGameTestMod implements ModInitializer {
	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> LycheeGameTestCommand.register(dispatcher));
		ServerTickEvents.END_SERVER_TICK.register(LycheeGameTestCommand::onServerTick);
		ServerLifecycleEvents.SERVER_STOPPING.register(LycheeGameTestCommand::onServerStopping);
	}
}
