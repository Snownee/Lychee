package snownee.lychee.mixin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceManagerRegistryLoadTask;
import net.minecraft.server.packs.resources.ResourceManager;
import snownee.lychee.util.RecipeResourceManager;

@Mixin(ResourceManagerRegistryLoadTask.class)
public abstract class ResourceManagerRegistryLoadTaskMixin {
	@Shadow
	@Final
	@Mutable
	private ResourceManager resourceManager;

	@Inject(method = "load", at = @At("HEAD"))
	private void lychee_wrapRecipeResources(
			RegistryOps.RegistryInfoLookup context,
			Executor executor,
			CallbackInfoReturnable<CompletableFuture<?>> cir) {
		if (resourceManager instanceof RecipeResourceManager) {
			return;
		}
		resourceManager = new RecipeResourceManager(resourceManager, context);
	}
}
