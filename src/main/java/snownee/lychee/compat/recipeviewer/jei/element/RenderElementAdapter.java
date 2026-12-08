package snownee.lychee.compat.recipeviewer.jei.element;

import org.jspecify.annotations.Nullable;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import snownee.lychee.client.gui.InteractiveRenderElement;
import snownee.lychee.client.gui.RenderElement;


public class RenderElementAdapter implements IRecipeWidget, IJeiGuiEventListener, IDrawable {
	private final RenderElement element;
	private final ScreenRectangle bounds;
	private final @Nullable ScreenRectangle clip;

	public RenderElementAdapter(RenderElement element) {
		this(element, null);
	}

	/**
	 * @param clip the area of the recipe the element is allowed to paint in, in category-local coordinates. An element
	 *             can be much bigger than the recipe card - an animated volume is - and the overflow has to be cut
	 *             instead of covering the rest of the viewer.
	 */
	public RenderElementAdapter(RenderElement element, @Nullable ScreenRectangle clip) {
		this.element = element;
		this.bounds = new ScreenRectangle((int) element.x(), (int) element.y(), element.width(), element.height());
		this.clip = clip;
	}

	@Override
	public int getWidth() {
		return element.width();
	}

	@Override
	public int getHeight() {
		return element.height();
	}

	@Override
	public void draw(GuiGraphicsExtractor guiGraphics, int xOffset, int yOffset) {
		var pose = guiGraphics.pose();
		pose.pushMatrix();
		pose.translate(xOffset, yOffset);
		element.render(guiGraphics);
		pose.popMatrix();
	}

	@Override
	public void drawWidget(GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
		if (element instanceof InteractiveRenderElement interactive) {
			interactive.updateHoverState(element.x() + mouseX, element.y() + mouseY);
		}
		// the pose of a widget is the recipe pose moved to the position of the widget, so the clip moves with it
		enableClip(guiGraphics);
		draw(guiGraphics, (int) -element.x(), (int) -element.y());
		if (clip != null) {
			guiGraphics.disableScissor();
		}
	}

	private void enableClip(GuiGraphicsExtractor guiGraphics) {
		if (clip == null) {
			return;
		}
		guiGraphics.enableScissor(
				clip.left() - bounds.left(),
				clip.top() - bounds.top(),
				clip.right() - bounds.left(),
				clip.bottom() - bounds.top());
	}

	@Override
	public ScreenRectangle getArea() {
		return bounds;
	}

	@Override
	public ScreenPosition getPosition() {
		return bounds.position();
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, double mouseX, double mouseY) {
		if (!(element instanceof InteractiveRenderElement interactive) || !interactive.isHovered()) {
			return;
		}
		var components = interactive.getTooltip();
		if (components == null) {
			return;
		}
		tooltip.clear();
		tooltip.addAll(components);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (!(element instanceof GuiEventListener listener)) {
			return false;
		}
		return listener.mouseClicked(new MouseButtonEvent(mouseX, mouseY, new MouseButtonInfo(button, 0)), false);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!(element instanceof GuiEventListener listener)) {
			return false;
		}
		return listener.mouseScrolled(-1, -1, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(double mouseX, double mouseY, int keyCode, int scanCode, int modifiers) {
		if (!(element instanceof GuiEventListener listener)) {
			return false;
		}
		return listener.keyPressed(new KeyEvent(keyCode, scanCode, modifiers, false));
	}
}
