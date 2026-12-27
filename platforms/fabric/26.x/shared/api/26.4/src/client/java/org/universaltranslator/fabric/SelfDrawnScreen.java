package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.ui.UiCanvas;
import org.universaltranslator.core.ui.UiField;
import org.universaltranslator.core.ui.UiKey;
import org.universaltranslator.core.ui.UiMetrics;
import org.universaltranslator.core.ui.UiPanel;
import org.universaltranslator.core.ui.UiRect;
import org.universaltranslator.core.ui.UiTheme;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hosts a {@link UiPanel} in Minecraft 26.4: drawing, input and the text boxes.
 *
 * <p>The panel replaces every vanilla widget except the text boxes. Those stay because they carry
 * input-method composition, selection and the clipboard; they are drawn without their own border
 * inside the frame the panel paints.
 */
abstract class SelfDrawnScreen extends Screen {
    /** Room for the scroll bar, which the game keeps outside the width of the box. */
    private static final int AREA_SCROLLBAR = 6;

    private static final class Field {
        private final UiField spec;
        /** Null while an area has not been on screen since the window changed. */
        private AbstractWidget box;
        /** Colours an area was built with; it cannot change the one of its cursor later. */
        private UiTheme theme;

        private Field(UiField spec) {
            this.spec = spec;
        }
    }

    protected final Screen parent;
    private final Map<String, Field> fields = new LinkedHashMap<String, Field>();
    private UiPanel panel;
    private String narrated = "";
    /** Set while a box is given its value, which is not something the player typed. */
    private boolean filling;

    SelfDrawnScreen(Screen parent, Component title) {
        super(title);
        this.parent = parent;
    }

    /** Builds the panel and registers its text fields; called once, before the first frame. */
    protected abstract UiPanel createPanel();

    /** Refreshes the status and footer texts; called before every frame. */
    protected abstract void beforeFrame();

    protected final UiPanel panel() {
        return panel;
    }

    protected final void addFields(List<UiField> specs) {
        for (UiField spec : specs) {
            fields.put(spec.id, new Field(spec));
        }
    }

    /** Shows the value of the model again after something other than typing changed it. */
    protected final void refreshField(String id) {
        Field field = fields.get(id);
        String value = field.spec.read.get();
        value = value == null ? "" : value;
        filling = true;
        try {
            if (field.box instanceof EditBox) {
                EditBox box = (EditBox) field.box;
                box.setValue(value);
                // A long address is recognised by its beginning, not by its tail.
                box.moveCursorToStart(false);
            } else if (field.box instanceof MultiLineEditBox) {
                ((MultiLineEditBox) field.box).setValue(value);
            }
        } finally {
            filling = false;
        }
    }

    /** Types {@code text} into a field where its cursor is, and leaves the keyboard there. */
    protected final void insertText(String id, String text) {
        AbstractWidget box = fields.get(id).box;
        if (box == null) {
            return;
        }
        // A box only takes characters while it has the keyboard.
        setFocused(box);
        text.codePoints().forEach(character -> box.charTyped(new CharacterEvent(character)));
    }

    private void write(Field field, String value) {
        if (!filling) {
            field.spec.write.accept(value);
        }
    }

    protected final UiMetrics metrics() {
        return SelfDrawnCanvas.metrics(this.font);
    }

    @Override
    protected void init() {
        boolean first = panel == null;
        if (first) {
            panel = createPanel().themedBy(SelfDrawnAppearance::current);
        }
        // A resize drops the widgets but not the panel, so the page, the scroll position and whatever
        // was typed all survive it: every keystroke has already been written to the model.
        for (Field field : fields.values()) {
            field.box = null;
            if (field.spec.kind == UiField.Kind.AREA) {
                // Wraps its lines at the width it is created with, which only the panel knows.
                continue;
            }
            Component label = Component.literal(field.spec.label);
            EditBox box = field.spec.kind == UiField.Kind.SECRET ? new SecretBox(this.font, label)
                    : new EditBox(this.font, 0, 0, 10, 10, label);
            box.setMaxLength(field.spec.maxLength);
            box.setBordered(false);
            box.setTextShadow(false);
            box.setResponder(value -> write(field, value));
            box.setVisible(false);
            field.box = addRenderableWidget(box);
            refreshField(field.spec.id);
        }
    }

    /** The box of an area, created again whenever its width or its colours are no longer right. */
    private MultiLineEditBox area(Field field, UiRect bounds) {
        UiTheme theme = SelfDrawnAppearance.current().theme();
        int width = bounds.width() - AREA_SCROLLBAR;
        if (field.box != null && field.box.getWidth() == width && field.theme.text == theme.text) {
            return (MultiLineEditBox) field.box;
        }
        if (field.box != null) {
            removeWidget(field.box);
        }
        MultiLineEditBox box = MultiLineEditBox.builder().setShowBackground(false).setShowDecorations(false)
                .setTextShadow(false).setTextColor(theme.text).setCursorColor(theme.text)
                .build(this.font, width, bounds.height(), Component.literal(field.spec.label));
        box.setCharacterLimit(field.spec.maxLength);
        box.setValueListener(value -> write(field, value));
        field.theme = theme;
        // Not among the widgets the screen draws; see drawAreas.
        field.box = addWidget(box);
        refreshField(field.spec.id);
        return box;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        beforeFrame();
        UiCanvas canvas = new SelfDrawnCanvas(graphics, this.font);
        panel.draw(canvas, this.width, this.height, graphics.mouseX(), graphics.mouseY(), System.nanoTime());
        placeFields();
        super.extractRenderState(graphics);
        drawAreas(graphics, canvas);
        if (panel.listOpen()) {
            // A new stratum puts the list above the text boxes that were just drawn.
            graphics.nextStratum();
            panel.drawOverlay(canvas, graphics.mouseX(), graphics.mouseY());
        }
    }

    /** Moves the text boxes into the frames of this frame and hides those scrolled out of view. */
    private void placeFields() {
        int textColor = SelfDrawnAppearance.current().theme().text;
        for (Map.Entry<String, Field> entry : fields.entrySet()) {
            Field field = entry.getValue();
            UiRect bounds = panel.fieldBounds(entry.getKey());
            if (field.spec.kind == UiField.Kind.AREA) {
                if (bounds != null) {
                    MultiLineEditBox box = area(field, bounds);
                    box.setX(bounds.left);
                    box.setY(bounds.top);
                    box.setHeight(bounds.height());
                } else if (field.box != null) {
                    removeWidget(field.box);
                    field.box = null;
                }
                continue;
            }
            EditBox box = (EditBox) field.box;
            box.setVisible(bounds != null);
            if (bounds != null) {
                box.setTextColor(textColor);
                box.setX(bounds.left);
                box.setY(bounds.top);
                box.setWidth(bounds.width());
                box.setHeight(bounds.height());
            }
        }
        syncFocus();
    }

    /**
     * Draws the areas without the scroll bar of the game and with the mod's translation off.
     *
     * <p>The mod leaves single-line boxes alone by itself, but would take the lines of an area for
     * text to translate and send the player's prompt to the service.
     */
    private void drawAreas(GuiGraphicsExtractor graphics, UiCanvas canvas) {
        for (Field field : fields.values()) {
            if (!(field.box instanceof MultiLineEditBox)) {
                continue;
            }
            MultiLineEditBox box = (MultiLineEditBox) field.box;
            int right = box.getX() + box.getWidth();
            graphics.enableScissor(box.getX(), box.getY(), right, box.getY() + box.getHeight());
            TranslationRenderContext.pushTextInput();
            try {
                box.extractRenderState(graphics);
            } finally {
                TranslationRenderContext.popTextInput();
                graphics.disableScissor();
            }
            int hidden = box.maxScrollAmount();
            if (hidden > 0) {
                int track = box.getHeight() - 6;
                int thumb = Math.max(10, track * track / (track + hidden));
                int top = box.getY() + 3 + (int) Math.round((track - thumb) * box.scrollAmount() / hidden);
                canvas.roundFill(right + 1, top, right + 4, top + thumb, 1,
                        SelfDrawnAppearance.current().theme().textDisabled);
            }
        }
    }

    /** The area under the pointer, or null. */
    private AbstractWidget areaAt(double x, double y) {
        for (Field field : fields.values()) {
            if (field.box instanceof MultiLineEditBox && field.box.isMouseOver(x, y)) {
                return field.box;
            }
        }
        return null;
    }

    /**
     * Gives the keyboard to the text box the panel considers focused, or takes it away.
     *
     * <p>Repeated every frame, so a list that opens by itself when a model catalog arrives cannot
     * leave a covered text box collecting what the player types.
     */
    private void syncFocus() {
        String id = panel.focusedField();
        GuiEventListener wanted = id == null ? null : fields.get(id).box;
        if (getFocused() != wanted) {
            setFocused(wanted);
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        // Only the left button operates the panel; anything else must not change a setting. Compared
        // with the constant because Minecraft 26.3 renumbered the buttons: the left one is 1, not 0.
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        if (panel.click(event.x(), event.y())) {
            if (panel.focusedField() == null) {
                AbstractWidget.playButtonClickSound(this.minecraft.getSoundManager());
            } else {
                // Lets the text box put its cursor where the click landed and start a selection.
                super.mouseClicked(event, doubleClick);
            }
        }
        syncFocus();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        return panel.drag(event.x(), event.y()) || super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return panel.release() || super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        AbstractWidget area = panel.listOpen() ? null : areaAt(mouseX, mouseY);
        if (area != null && area.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        return panel.wheel(scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        UiKey key = event.isEscape() ? null : keyOf(event);
        if (key == null || !panel.key(key)) {
            return super.keyPressed(event);
        }
        syncFocus();
        String narration = panel.narration();
        if (!narration.isEmpty() && !narration.equals(narrated)) {
            // Does nothing while the narrator is off.
            this.minecraft.getNarrator().saySystemNow(narration);
        }
        narrated = narration;
        return true;
    }

    private static UiKey keyOf(KeyEvent event) {
        if (event.hasControlDown() || event.hasAltDown()) {
            return null;
        }
        if (event.isCycleFocus()) {
            return event.hasShiftDown() ? UiKey.PREVIOUS : UiKey.NEXT;
        }
        if (event.isUp()) {
            return UiKey.UP;
        }
        if (event.isDown()) {
            return UiKey.DOWN;
        }
        if (event.isLeft()) {
            return UiKey.LEFT;
        }
        if (event.isRight()) {
            return UiKey.RIGHT;
        }
        return event.isSelection() ? UiKey.ACTIVATE : null;
    }

    /** ESC closes an open list first, then a sub-page, and the screen only after that. */
    @Override
    public boolean shouldCloseOnEsc() {
        return !panel.dismiss() && super.shouldCloseOnEsc();
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            FabricScreenOpener.open(this.minecraft, parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ text

    protected static String tr(String key, Object... arguments) {
        return Component.translatable(key, arguments).getString();
    }

    protected static String describe(Exception error) {
        String message = error.getMessage();
        return message == null || message.trim().isEmpty() ? error.getClass().getSimpleName() : message;
    }

    /** Runs {@code task} on the render thread, which owns the panel and every text it shows. */
    protected final void onRenderThread(Runnable task) {
        this.minecraft.execute(task);
    }
}
