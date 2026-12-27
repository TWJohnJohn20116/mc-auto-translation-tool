package org.universaltranslator.fabric;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.universaltranslator.core.ui.UiCanvas;
import org.universaltranslator.core.ui.UiKey;
import org.universaltranslator.core.ui.UiMetrics;
import org.universaltranslator.core.ui.UiPanel;
import org.universaltranslator.core.ui.UiRect;
import org.universaltranslator.core.ui.UiTheme;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Hosts a {@link UiPanel} in Minecraft 26.4: drawing, input and the text boxes.
 *
 * <p>The panel replaces every vanilla widget except {@link EditBox}. The text boxes stay because they
 * carry input-method composition, selection and the clipboard; they are drawn without their own
 * border inside the frame the panel paints.
 */
abstract class SelfDrawnScreen extends Screen {
    private static final class Field {
        private final String label;
        private final int maxLength;
        private final Supplier<String> read;
        private final Consumer<String> write;
        private EditBox box;

        private Field(String label, int maxLength, Supplier<String> read, Consumer<String> write) {
            this.label = label;
            this.maxLength = maxLength;
            this.read = read;
            this.write = write;
        }
    }

    protected final Screen parent;
    private final Map<String, Field> fields = new LinkedHashMap<String, Field>();
    private UiPanel panel;
    private String narrated = "";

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

    protected final void addField(String id, String label, int maxLength, Supplier<String> read,
            Consumer<String> write) {
        fields.put(id, new Field(label, maxLength, read, write));
    }

    /** Puts a value chosen elsewhere, such as in a list, into the text box and the model. */
    protected final void setField(String id, String value) {
        EditBox box = fields.get(id).box;
        box.setValue(value);
        box.moveCursorToStart(false);
    }

    protected final UiMetrics metrics() {
        return this::measure;
    }

    @Override
    protected void init() {
        boolean first = panel == null;
        if (first) {
            panel = createPanel();
        }
        // A resize drops the widgets but not the panel, so the page, the scroll position and whatever
        // was typed all survive it: every keystroke has already been written to the model.
        for (Field field : fields.values()) {
            EditBox box = new EditBox(this.font, 0, 0, 10, 10, Component.literal(field.label));
            box.setMaxLength(field.maxLength);
            box.setBordered(false);
            box.setTextShadow(false);
            box.setTextColor(UiTheme.TEXT);
            box.setResponder(field.write);
            String value = field.read.get();
            box.setValue(value == null ? "" : value);
            // A long address or prompt is recognised by its beginning, not by its tail.
            box.moveCursorToStart(false);
            box.setVisible(false);
            field.box = addRenderableWidget(box);
        }
        if (first) {
            panelReady();
        }
    }

    /** Called once after the text boxes have applied their length limits to the model. */
    protected void panelReady() {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        beforeFrame();
        UiCanvas canvas = new Canvas(graphics, this.font);
        panel.draw(canvas, this.width, this.height, graphics.mouseX(), graphics.mouseY(), System.nanoTime());
        placeFields();
        super.extractRenderState(graphics);
        if (panel.listOpen()) {
            // A new stratum puts the list above the text boxes that were just drawn.
            graphics.nextStratum();
            panel.drawOverlay(canvas, graphics.mouseX(), graphics.mouseY());
        }
    }

    /** Moves the text boxes into the frames of this frame and hides those scrolled out of view. */
    private void placeFields() {
        for (Map.Entry<String, Field> entry : fields.entrySet()) {
            EditBox box = entry.getValue().box;
            UiRect bounds = panel.fieldBounds(entry.getKey());
            box.setVisible(bounds != null);
            if (bounds != null) {
                box.setX(bounds.left);
                box.setY(bounds.top);
                box.setWidth(bounds.width());
                box.setHeight(bounds.height());
            }
        }
        syncFocus();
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
        // Only the left button operates the panel; anything else must not change a setting.
        if (event.button() != 0) {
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

    /** ESC closes an open list first and the screen only after that. */
    @Override
    public boolean shouldCloseOnEsc() {
        return !panel.closeList() && super.shouldCloseOnEsc();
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

    private int measure(String value) {
        TranslationRenderContext.pushTextInput();
        try {
            return this.font.width(value);
        } finally {
            TranslationRenderContext.popTextInput();
        }
    }

    /**
     * Draws for the panel with the mod's own translation switched off.
     *
     * <p>These texts are already localized, and some of them are endpoints, model names and error
     * messages, which must not be sent to a translation service.
     */
    private static final class Canvas implements UiCanvas {
        private final GuiGraphicsExtractor graphics;
        private final Font font;

        private Canvas(GuiGraphicsExtractor graphics, Font font) {
            this.graphics = graphics;
            this.font = font;
        }

        @Override
        public void fill(int left, int top, int right, int bottom, int argb) {
            graphics.fill(left, top, right, bottom, argb);
        }

        @Override
        public void text(String value, int x, int y, int argb) {
            TranslationRenderContext.pushTextInput();
            try {
                graphics.text(font, value, x, y, argb, false);
            } finally {
                TranslationRenderContext.popTextInput();
            }
        }
    }
}
