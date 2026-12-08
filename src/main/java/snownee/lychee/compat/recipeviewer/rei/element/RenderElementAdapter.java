package snownee.lychee.compat.recipeviewer.rei.element;

import java.util.List;

import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.jspecify.annotations.Nullable;


import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.compat.GuiGraphics;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.client.gui.widgets.WidgetWithBounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import snownee.lychee.client.gui.InteractiveRenderElement;
import snownee.lychee.client.gui.RenderElement;

public class RenderElementAdapter extends WidgetWithBounds {
	private final RenderElement element;
	private final Rectangle bounds;
	private final Vector2f startPoint;
	private final @Nullable ScreenRectangle clip;

	public RenderElementAdapter(RenderElement element) {
		this(element, new Vector2f(), null);
	}

	public RenderElementAdapter(RenderElement element, Point startPoint) {
		this(element, new Vector2f(startPoint.x, startPoint.y), null);
	}

	/**
	 * @param clip the area of the recipe the element is allowed to paint in, in category-local coordinates. An element
	 *             can be much bigger than the recipe card - an animated volume is - and the overflow has to be cut
	 *             instead of covering the rest of the viewer.
	 */
	public RenderElementAdapter(RenderElement element, Vector2fc startPoint, @Nullable ScreenRectangle clip) {
		this.element = element;
		this.bounds = new Rectangle(element.x(), element.y(), element.width(), element.height());
		this.startPoint = new Vector2f(startPoint);
		bounds.x += (int) startPoint.x();
		bounds.y += (int) startPoint.y();
		this.clip = clip;
	}

	@Override
	public List<? extends GuiEventListener> children() {
		return List.of();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!(element instanceof GuiEventListener listener)) {
			return false;
		}
		double relMouseX = event.x() - startPoint.x();
		double relMouseY = event.y() - startPoint.y();
		return listener.mouseClicked(new MouseButtonEvent(relMouseX, relMouseY, event.buttonInfo()), doubleClick);
	}


	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!(element instanceof GuiEventListener listener)) {
			return false;
		}
		double relMouseX = mouseX - startPoint.x();
		double relMouseY = mouseY - startPoint.y();
		return listener.mouseScrolled(relMouseX, relMouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!(element instanceof GuiEventListener listener)) {
			return false;
		}
		return listener.keyPressed(event);
	}

	@Override
	public Rectangle getBounds() {
		return bounds;
	}

	/**
	 * REI is still built against the pre-26.4 {@code Renderable} contract, where the render state was extracted with the
	 * mouse position and partial tick as arguments. Minecraft now hands them over through the extractor itself, so the
	 * 26.4 entry point has to be implemented here to forward them.
	 */
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		render(GuiGraphics.of(graphics), graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		double relMouseX = mouseX - startPoint.x();
		double relMouseY = mouseY - startPoint.y();
		if (element instanceof InteractiveRenderElement interactive) {
			interactive.updateHoverState(relMouseX, relMouseY);
			if (interactive.isHovered()) {
				var tooltip = interactive.getTooltip();
				if (tooltip != null) {
					Tooltip.create(tooltip).queue();
				}
			}
		}
		float offsetX = bounds.x - element.x();
		float offsetY = bounds.y - element.y();
		var pose = graphics.pose();
		// the pose of a widget is the screen pose, so the clip only moves by the start point of the category
		enableClip(graphics, Math.round(offsetX), Math.round(offsetY));
		pose.pushMatrix();
		pose.translate(offsetX, offsetY);
		element.render(graphics);
		pose.popMatrix();
		if (clip != null) {
			graphics.disableScissor();
		}
	}

	/**
	 * The element is drawn at the screen position of its start point plus its category-local position, so the clip
	 * rectangle is shifted by the same offset.
	 */
	private void enableClip(GuiGraphics graphics, int offsetX, int offsetY) {
		if (clip == null) {
			return;
		}
		graphics.enableScissor(
				offsetX + clip.left(),
				offsetY + clip.top(),
				offsetX + clip.right(),
				offsetY + clip.bottom());
	}
}
