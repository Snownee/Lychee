package snownee.lychee.compat.recipeviewer.category;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LightningBoltRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import snownee.lychee.RecipeTypes;
import snownee.lychee.client.gui.GuiGameElement;
import snownee.lychee.client.gui.RenderElement;
import snownee.lychee.compat.recipeviewer.element.LightningSparkField;
import snownee.lychee.compat.recipeviewer.element.ShadowElement;
import snownee.lychee.recipes.LightningChannelingRecipe;

public class LightningChannelingRecipeCategory extends ItemShapelessRecipeCategory<LightningChannelingRecipe> {
	public static final int BLOCK_SIZE = 15;
	private static final float SPARK_SCALE = 15;
	private static final int ROD_ELEMENT_SIZE = 16;
	private final LightningBoltRenderState lightningBolt = new LightningBoltRenderState();
	private final ShadowElement shadowElement = new ShadowElement(BLOCK_SIZE, 11, 4);

	public LightningChannelingRecipeCategory() {
		super(RecipeTypes.LIGHTNING_CHANNELING);
		lightningBolt.entityType = EntityTypes.LIGHTNING_BOLT;
	}

	@Override
	public void setupDecorations(DecorationMapBuilder<LightningChannelingRecipe> mapBuilder) {
		super.setupDecorations(mapBuilder);
		mapBuilder.condition("icon", _ -> false);

		mapBuilder.put(
				"lightning_bolt", (builder, _) -> {
					int width = builder.width();
					int height = builder.height();
					builder.addElement(RenderElement.create(
							GuiGameElement.of(lightningBolt)
									.scale(7)
									.atLocal(0, 1.5, 1)
									.withSize(width, height),
							$ -> {
								long time = Objects.requireNonNull(Minecraft.getInstance().level).getGameTime();
								if (time % 3 == 0) {
									lightningBolt.seed = time;
								}
								time = time % LightningSparkField.CYCLE_TICKS;
								$.visible = time < LightningSparkField.STRIKE_TICKS;
							}
					));
				});

		// The rod is drawn as a block volume, so the electric sparks can leave its tip and be occluded by the rod
		// itself. The strike window is taken from the game time, which is also what the lightning bolt element uses.
		mapBuilder.put(
				"lightning_rod", (builder, _) -> {
					LightningSparkField field = new LightningSparkField();
					GuiGameElement.GuiRenderBuilder volumeElement = GuiGameElement.of(field.volume())
							.scale(SPARK_SCALE)
							.withSize(ROD_ELEMENT_SIZE);
					Supplier<BlockState> blockStateSupplier = () -> {
						int time = Math.floorMod(
								Objects.requireNonNull(Minecraft.getInstance().level).getGameTime(),
								LightningSparkField.CYCLE_TICKS);
						BlockState blockState = Blocks.LIGHTNING_ROD.weathering().unaffected().defaultBlockState();
						if (time < LightningSparkField.STRIKE_TICKS) {
							blockState = blockState.setValue(LightningRodBlock.POWERED, true);
						}
						return blockState;
					};
					Function<BlockState, RenderElement> blockElement = blockState -> RenderElement.create(graphics -> {
						Minecraft minecraft = Minecraft.getInstance();
						long gameTime = Objects.requireNonNull(minecraft.level).getGameTime();
						float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaTicks();
						field.setRodPowered(blockState.getValue(LightningRodBlock.POWERED));
						field.update(gameTime, partialTick);
						volumeElement.render(graphics);
					});
					builder.addElement(shadowElement
							.blockWithShadow(blockStateSupplier, blockElement)
							.at((float) builder.width() / 2 - 7.5F, 37)
							.withSize(ROD_ELEMENT_SIZE));
				});
	}
}
