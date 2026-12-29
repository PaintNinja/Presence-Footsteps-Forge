package com.minelittlepony.common.client.gui.element;

import java.util.Objects;
import java.util.function.Consumer;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2i;
import org.joml.Vector2ic;

import com.minelittlepony.common.client.gui.ITextContext;
import com.minelittlepony.common.client.gui.ITickableElement;
import com.minelittlepony.common.client.gui.Tooltip;
import com.minelittlepony.common.client.gui.dimension.Bounds;
import com.minelittlepony.common.client.gui.dimension.IBounded;
import com.minelittlepony.common.client.gui.style.IStyled;
import com.minelittlepony.common.client.gui.style.Style;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.util.Mth;

/**
 * A stylable button element.
 * <p>
 * All appearance other than dimensions and position are controlled by this element's {Style}
 * to make switching and changing styles easier.
 *
 * @author     Sollace
 *
 */
public class Button extends AbstractButton implements IBounded, ITextContext, IStyled<Button>, ITickableElement {

    private Style style = new Style();

    private final Bounds bounds;

    private static final Consumer<Button> NONE = v -> {};
    @NotNull
    private Consumer<Button> action = NONE;
    @NotNull
    private Consumer<Button> update = NONE;
    @Nullable
    private Tooltip prevTooltip;

    public Button(int x, int y) {
        this(x, y, 200, 20);
    }

    public Button(int x, int y, int width, int height) {
        super(x, y, width, height, CommonComponents.EMPTY);

        bounds = new Bounds(y, x, width, height);
    }

    /**
     * Adds a listener to call when this button is clicked.
     *
     * @param callback The callback function.
     * @return {@code this} for chaining purposes.
     */
    @SuppressWarnings("unchecked")
    public Button onClick(@NotNull Consumer<? extends Button> callback) {
        action = (Consumer<Button>)Objects.requireNonNull(callback);

        return this;
    }

    /**
     * Adds a listener to call every tick for this element.
     *
     * @param callback The callback function.
     * @return {@code this} for chaining purposes.
     */
    @SuppressWarnings("unchecked")
    public Button onUpdate(@NotNull Consumer<? extends Button> callback) {
        update = (Consumer<Button>)Objects.requireNonNull(callback);

        return this;
    }

    /**
     * Enables or disables this button.
     */
    public Button setEnabled(boolean enable) {
        active = enable;
        return this;
    }

    /**
     * Hides or shows this button.
     */
    public Button setVisible(boolean visible) {
        this.visible = visible;
        return this;
    }

    /**
     * Gets this button's current styling.
     */
    @Override
    public Style getStyle() {
        return style;
    }

    /**
     * Sets this button's current styling.
     */
    @Override
    public Button setStyle(Style style) {
        this.style = style;

        return this;
    }

    @Override
    public Bounds getBounds() {
        return bounds;
    }

    @Override
    public void setBounds(Bounds bounds) {
        this.bounds.copy(bounds);

        setX(bounds.left);
        setY(bounds.top);
        setWidth(bounds.width);
        setHeight(bounds.height);
    }

    @Override
    public void setX(int x) {
        bounds.left = x;
        super.setX(x);
    }

    @Override
    public void setY(int y) {
        bounds.top = y;
        super.setY(y);
    }

    @Override
    public void setWidth(int width) {
        bounds.width = width;
        super.setWidth(width);
    }

    public void setHeight(int height) {
        bounds.height = height;
        this.height = height;
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput narrationMsg) {
        getStyle().getTooltip().ifPresent(tooltip -> tooltip.updateNarration(narrationMsg));
    }

    @Override
    public void onPress() {
        action.accept(this);
    }

    @Override
    public void tick() {
        update.accept(this);
    }

    @Override
    protected boolean clicked(double mouseX, double mouseY) {
        return isMouseOver(mouseX, mouseY);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return active && visible && getBounds().contains(mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float tickDelta) {
        if (!visible) {
            return;
        }
        getStyle().getTooltip().ifPresentOrElse(tooltip -> {
            if (tooltip != prevTooltip) {
                prevTooltip = tooltip;
                setTooltip(tooltip.toTooltip());
            }
        }, () -> setTooltip(null));
        super.render(context, mouseX, mouseY, tickDelta);
    }

    @Override
    public void renderWidget(GuiGraphics context, int mouseX, int mouseY, float tickDelta) {
        Minecraft mc = Minecraft.getInstance();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.blendFunc(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);

        renderButtonBlit(context, getX(), getY(), getTextureY(), getWidth(), height);
        renderBackground(context, mc, mouseX, mouseY);
        setMessage(getStyle().getText());
        drawIcon(context, mouseX, mouseY, tickDelta);

        int foreColor = getStyle().getColor();
        if (!active) {
            foreColor = 10526880;
        } else if (isHovered()) {
            foreColor = 16777120;
        }
        renderForground(context, mc, mouseX, mouseY, foreColor | Mth.ceil(alpha * 255F) << 24);
    }

    @Override
    protected ClientTooltipPositioner createTooltipPositioner() {
        ClientTooltipPositioner original = super.createTooltipPositioner();
        return (int screenWidth, int screenHeight, int x, int y, int width, int height) -> {
            Vector2ic pos = original.positionTooltip(screenWidth, screenHeight, x, y, width, height);
            return new Vector2i(pos.x() + getStyle().toolTipX, pos.y() + getStyle().toolTipY);
        };
    }

    protected void drawIcon(GuiGraphics context, int mouseX, int mouseY, float partialTicks) {
        if (getStyle().hasIcon()) {
            getStyle().getIcon().render(context, getX(), getY(), mouseX, mouseY, partialTicks);
        }
    }

    protected void renderForground(GuiGraphics context, Minecraft mc, int mouseX, int mouseY, int foreColor) {
        renderString(context, mc.font, foreColor);
    }

    protected void renderBackground(GuiGraphics context, Minecraft mc, int mouseX, int mouseY) {

    }

    @Override
    public void renderString(GuiGraphics context, Font textRenderer, int color) {
        Bounds bounds = getBounds();
        int left = getStyle().getIcon().getBounds().right();
        renderScrollingString(context, textRenderer, getMessage(), bounds.left + left, bounds.top, bounds.right() - 2, bounds.bottom(), color);
    }

    protected int getTextureY() {
        int i = 1;
        if (!this.active) {
            i = 0;
        } else if (this.isHoveredOrFocused()) {
            i = 2;
        }
        return 46 + i * 20;
    }

    protected final void renderButtonBlit(GuiGraphics context, int x, int y, int state, int blockWidth, int blockHeight) {
        context.blitNineSliced(WIDGETS_LOCATION, x, y, blockWidth, blockHeight, 20, 4, 200, 20, 0, state);
    }
}
