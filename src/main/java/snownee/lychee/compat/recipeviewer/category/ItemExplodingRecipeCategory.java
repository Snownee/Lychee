package snownee.lychee.compat.recipeviewer.category;

import java.util.Objects;

import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import net.minecraft.world.entity.EntityTypes;
import snownee.lychee.RecipeTypes;
import snownee.lychee.client.gui.GuiGameElement;
import snownee.lychee.client.gui.RenderElement;
import snownee.lychee.compat.recipeviewer.element.ExplosionField;
import snownee.lychee.recipes.ItemExplodingRecipe;
import snownee.lychee.util.predicates.BlockPredicateExtensions;

public class ItemExplodingRecipeCategory extends ItemShapelessRecipeCategory<ItemExplodingRecipe> {
	public static final TntRenderState tnt = new TntRenderState();
	private static final int FUSE_TICKS = 80;
	private static final int BLOCK_SIZE = 14;
	private static final float TNT_SCALE = 12;
	/**
	 * Screen offset from the entity origin to the center of the tnt block: the entity is drawn one and a half blocks
	 * below the element center, and the block itself is half a block above the entity origin before the isometric
	 * rotation.
	 */
	private static final float TNT_BLOCK_CENTER_OFFSET = 1.5F + GuiGameElement.createBlockRotation()
			.transform(new Vector3f(0, 0.5F, 0)).y;

	public ItemExplodingRecipeCategory() {
		super(RecipeTypes.ITEM_EXPLODING);
		tnt.entityType = EntityTypes.TNT;
	}

	@Override
	public void setupDecorations(DecorationMapBuilder<ItemExplodingRecipe> mapBuilder) {
		super.setupDecorations(mapBuilder);
		mapBuilder.condition("icon", _ -> false);

		mapBuilder.put(
				"tnt", (builder, recipeHolder) -> {
					builder.addElement(RenderElement.create(
							GuiGameElement.of(tnt)
									.scale(TNT_SCALE)
									.atLocal(0, 1.5F, 1)
									.withSize(width, height),
							$ -> {
								Minecraft minecraft = Minecraft.getInstance();
								minecraft.getEntityRenderDispatcher().blockModelResolver.update(
										tnt.blockState,
										BlockPredicateExtensions.anyBlockState(recipeHolder.value().displayTNT()),
										BlockDisplayContext.create());
								int fuse = FUSE_TICKS - (int) Objects.requireNonNull(minecraft.level).getGameTime() % FUSE_TICKS;
								$.visible = fuse < 40;
								tnt.fuseRemainingInTicks = fuse + minecraft.getDeltaTracker().getGameTimeDeltaTicks();
							}));

					// the explosion is a separate element, so the tnt can keep its entity renderer and fuse animation
					ExplosionField field = new ExplosionField(FUSE_TICKS);
					GuiGameElement.GuiRenderBuilder volumeElement = GuiGameElement.of(field.volume())
							.scale(TNT_SCALE)
							.withSize(BLOCK_SIZE);
					float centerX = width / 2F;
					float centerY = height / 2F + TNT_SCALE * TNT_BLOCK_CENTER_OFFSET;
					builder.addElement(RenderElement.create(graphics -> {
								Minecraft minecraft = Minecraft.getInstance();
								long gameTime = Objects.requireNonNull(minecraft.level).getGameTime();
								field.update(gameTime, minecraft.getDeltaTracker().getGameTimeDeltaTicks());
								volumeElement.render(graphics);
							})
							.at(centerX - BLOCK_SIZE / 2F, centerY - BLOCK_SIZE / 2F)
							.withSize(BLOCK_SIZE)
							.sortOrder(-1));
				});
	}
}
