package org.universaltranslator.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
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
 * Hosts a {@link UiPanel} in Minecraft: drawing, input and the text boxes.
 *
 * <p>The panel replaces every vanilla widget except the text boxes. Those stay because they carry
 * input-method composition, selection and the clipboard; they are drawn without their own border
 * inside the frame the panel paints.
 */
abstract class SelfDrawnScreen extends GameScreen {
    /** Room for the scroll bar, which the game keeps outside the width of the box. */
    private static final int AREA_SCROLLBAR = 6;

    private static final class Field {
        private final UiField spec;
        /** Null while an area has not been on screen since the window changed. */
        private AbstractWidget box;
        /** Where that area is. */
        private UiRect place;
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
            if (field.box != null && field.spec.kind == UiField.Kind.AREA) {
                TextArea.show(field.box, value);
            } else if (field.box != null) {
                EditBox box = (EditBox) field.box;
                box.setValue(value);
                // A long address is recognised by its beginning, not by its tail.
                box.setCursorPosition(0);
                box.setHighlightPos(0);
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
        text.codePoints().forEach(character -> GameInput.type(box, character));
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
            Component label = Texts.literal(field.spec.label);
            EditBox box = field.spec.kind == UiField.Kind.SECRET ? new SecretBox(this.font, label)
                    : new TextBox(this.font, label, false);
            box.setMaxLength(field.spec.maxLength);
            box.setBordered(false);
            box.setResponder(value -> write(field, value));
            box.setVisible(false);
            field.box = addRenderableWidget(box);
            refreshField(field.spec.id);
        }
    }

    /** The box of an area, created again whenever its width or its colours are no longer right. */
    private AbstractWidget area(Field field, UiRect bounds) {
        UiTheme theme = SelfDrawnAppearance.current().theme();
        int width = bounds.width() - AREA_SCROLLBAR;
        if (field.box != null && field.box.getWidth() == width && field.theme.text == theme.text) {
            return field.box;
        }
        if (field.box != null) {
            removeWidget(field.box);
        }
        AbstractWidget box = TextArea.create(this.font, width, bounds.height(), theme.text,
                Texts.literal(field.spec.label), field.spec.maxLength, value -> write(field, value));
        field.theme = theme;
        // Not among the widgets the screen draws; see drawAreas.
        field.box = addWidget(box);
        refreshField(field.spec.id);
        return box;
    }

    @Override
    protected void drawFrame(GamePainter painter, int mouseX, int mouseY) {
        beforeFrame();
        UiCanvas canvas = new SelfDrawnCanvas(painter, this.font);
        panel.draw(canvas, this.width, this.height, mouseX, mouseY, System.nanoTime());
        placeFields();
        drawWidgets(painter);
        drawAreas(painter, canvas);
        if (panel.listOpen()) {
            // A new layer puts the list above the text boxes that were just drawn.
            painter.layer();
            panel.drawOverlay(canvas, mouseX, mouseY);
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
                    AbstractWidget box = area(field, bounds);
                    field.place = bounds;
                    WidgetPlace.move(box, bounds.left, bounds.top);
                    resize(box, bounds.height());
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
                WidgetPlace.move(box, bounds.left, bounds.top);
                box.setWidth(bounds.width());
                resize(box, bounds.height());
            }
        }
        syncFocus();
    }

    /**
     * Draws the areas and, in place of the scroll bar of the game, one that matches the panel.
     */
    private void drawAreas(GamePainter painter, UiCanvas canvas) {
        for (Field field : fields.values()) {
            if (field.spec.kind != UiField.Kind.AREA || field.box == null) {
                continue;
            }
            AbstractWidget box = field.box;
            UiRect place = field.place;
            int right = place.left + box.getWidth();
            painter.clip(place.left, place.top, right, place.bottom);
            try {
                drawWidget(painter, box);
            } finally {
                painter.unclip();
            }
            int hidden = TextArea.hidden(box);
            if (hidden > 0) {
                int track = place.height() - 6;
                int thumb = Math.max(10, track * track / (track + hidden));
                int top = place.top + 3 + (int) Math.round((track - thumb) * TextArea.scrolled(box) / hidden);
                canvas.roundFill(right + 1, top, right + 4, top + thumb, 1,
                        SelfDrawnAppearance.current().theme().textDisabled);
            }
        }
    }

    /** The area under the pointer, or null. */
    private AbstractWidget areaAt(double x, double y) {
        for (Field field : fields.values()) {
            if (field.spec.kind == UiField.Kind.AREA && field.box != null && field.box.isMouseOver(x, y)) {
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
    protected boolean clicked(double x, double y, boolean left, Runnable toWidgets) {
        // Only the left button operates the panel; anything else must not change a setting.
        if (!left) {
            return false;
        }
        if (panel.click(x, y)) {
            if (panel.focusedField() == null) {
                // Asked of a widget: the call that makes the sound changed in 1.21.2 and again in 26.4.
                new ClickSound().playDownSound(this.minecraft.getSoundManager());
            } else {
                // Lets the text box put its cursor where the click landed and start a selection.
                toWidgets.run();
            }
        }
        syncFocus();
        return true;
    }

    @Override
    protected boolean dragged(double x, double y) {
        return panel.drag(x, y);
    }

    @Override
    protected boolean released() {
        return panel.release();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        AbstractWidget area = panel.listOpen() ? null : areaAt(mouseX, mouseY);
        if (area != null && scroll(area, mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        return panel.wheel(scrollY);
    }

    @Override
    protected boolean takeKey(boolean escape, InputConstants.Key pressed) {
        return false;
    }

    @Override
    protected boolean typed(UiKey key) {
        if (!panel.key(key)) {
            return false;
        }
        syncFocus();
        String narration = panel.narration();
        if (!narration.isEmpty() && !narration.equals(narrated)) {
            Narration.say(narration);
        }
        narrated = narration;
        return true;
    }

    /** ESC closes an open list first, then a sub-page, and the screen only after that. */
    @Override
    public boolean shouldCloseOnEsc() {
        return !panel.dismiss() && super.shouldCloseOnEsc();
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            GameGui.open(this.minecraft, parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ text

    protected static String tr(String key, Object... arguments) {
        return Texts.translatable(key, arguments).getString();
    }

    protected static String describe(Exception error) {
        String message = error.getMessage();
        return message == null || message.trim().isEmpty() ? error.getClass().getSimpleName() : message;
    }

    /** Never on screen; only there for the sound every button of the game makes. */
    private static final class ClickSound extends SpokenButton {
        private ClickSound() {
            super(0, 0, Texts.empty());
        }

        @Override
        protected void draw(GamePainter painter) {
            // Nothing to see.
        }

        @Override
        protected void pressed() {
            // Nothing to press.
        }
    }

    /** Runs {@code task} on the render thread, which owns the panel and every text it shows. */
    protected final void onRenderThread(Runnable task) {
        this.minecraft.execute(task);
    }
}
