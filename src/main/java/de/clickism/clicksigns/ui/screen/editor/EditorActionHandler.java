package de.clickism.clicksigns.ui.screen.editor;

import de.clickism.clicksigns.sign.element.SignElement;
import de.clickism.clicksigns.ui.editable.Editable;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.elements.input.AbstractField;
import de.clickism.clickui.event.Event;
import de.clickism.clickui.event.events.DragEvent;
import de.clickism.clickui.event.events.DragStartEvent;
import de.clickism.clickui.event.events.KeyEvent;
import de.clickism.clickui.event.events.KeyHeldEvent;
import de.clickism.clickui.event.events.KeyPressEvent;
import de.clickism.clickui.layout.Point;
import de.clickism.clickui.util.versioning.KeyUtil;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;

import static de.clickism.clicksigns.ui.UiConstants.UI_SCALE;

//? if >=26.3 {
import com.mojang.blaze3d.platform.InputConstants;
//?} else {
//import org.lwjgl.glfw.GLFW;
//?}

public class EditorActionHandler {
    //? if >=26.3 {
    private static final int KEY_D = InputConstants.KEY_D;
    private static final int KEY_C = InputConstants.KEY_C;
    private static final int KEY_V = InputConstants.KEY_V;
    private static final int KEY_A = InputConstants.KEY_A;
    //?} else {
    /*private static final int KEY_D = GLFW.GLFW_KEY_D;
    private static final int KEY_C = GLFW.GLFW_KEY_C;
    private static final int KEY_V = GLFW.GLFW_KEY_V;
    private static final int KEY_A = GLFW.GLFW_KEY_A;
    *///?}

    /**
     * Global clipboard
     */
    private static final Set<Editable<SignElement>> CLIPBOARD = new HashSet<>();
    private static final int SPAWN_OFFSET = 4;
    private static final int ARROW_MOVE_STEP = 1;
    private static final int ARROW_MOVE_FAST_STEP = 4;

    private final Map<Editable<SignElement>, Point> dragStartPositions = new HashMap<>();
    private final Map<Editable<SignElement>, Point> dragCurrentPositions = new HashMap<>();

    private boolean justDragged = false;

    private final SignEditorContext context;

    public EditorActionHandler(SignEditorContext context) {
        this.context = context;
    }

    /**
     * Handles key press events in the editor.
     *
     * @param event the key press event to handle
     */
    public void handleKeyPress(KeyPressEvent event) {
        // Duplicate selected elements with Ctrl+D
        var controlDown = KeyUtil.hasControlDown();
        if (controlDown && event.code() == KEY_D) {
            forEachSelectedAndClearOld(element -> {
                spawnElementNear(element, element);
            });
            event.consume();
        }
        // Copy selected elements with Ctrl+C
        if (controlDown && event.code() == KEY_C) {
            CLIPBOARD.clear();
            CLIPBOARD.addAll(context.selection());
            event.consume();
        }
        // Paste copied elements with Ctrl+V
        if (controlDown && event.code() == KEY_V) {
            context.clearSelection();
            CLIPBOARD.forEach(element -> spawnElementNear(element, element));
            event.consume();
        }
        // Select all elements with Ctrl+A
        if (controlDown && event.code() == KEY_A) {
            context.clearSelection();
            context.roadSign().elements().forEach(context::toggleSelection);
            event.consume();
        }
        // Delete selected elements with Delete key
        if (event.code() == KeyUtil.KEY_DELETE) {
            // Don't use the delete key for text elements
            forEachSelectedAndClearOld(element -> {
                context.roadSign().removeElement(element.id());
            });
            event.consume();
        }
        // Move selected elements with arrow keys
        handleArrowKeys(event);
    }

    /**
     * Handles key held events in the editor.
     *
     * @param event the key held event to handle
     */
    public void handleKeyHeld(KeyHeldEvent event) {
        handleArrowKeys(event);
    }

    private <E extends Event & KeyEvent> void handleArrowKeys(E event) {
        if (context.selection().isEmpty()) {
            return;
        }
        if (event.element() instanceof AbstractField<?> field && field.listening()) {
            return;
        }
        int step = KeyUtil.hasShiftDown() ? ARROW_MOVE_FAST_STEP : ARROW_MOVE_STEP;
        int deltaX = 0;
        int deltaY = 0;
        int code = event.code();
        if (code == KeyUtil.KEY_LEFT) {
            deltaX = -step;
        } else if (code == KeyUtil.KEY_RIGHT) {
            deltaX = step;
        } else if (code == KeyUtil.KEY_UP) {
            deltaY = step;
        } else if (code == KeyUtil.KEY_DOWN) {
            deltaY = -step;
        } else {
            return;
        }

        moveSelected(deltaX, deltaY);
        event.consume();
    }

    private void moveSelected(int deltaX, int deltaY) {
        forEachSelected(element -> {
            var currentElement = element.current();
            if (currentElement == null) return;
            context.roadSign().updateElement(
                element.id(),
                updatedElement -> updatedElement.withPosition(
                    currentElement.x() + deltaX,
                    currentElement.y() + deltaY
                )
            );
        });
    }

    public void handleDragStart(DragStartEvent event) {
        forEachSelected(element -> {
            var current = element.current();
            if (current != null) {
                dragStartPositions.put(element, new Point(current.x(), current.y()));
                dragCurrentPositions.put(element, new Point(current.x(), current.y()));
            }
        });
    }

    public void handleDrag(DragEvent event) {
        int deltaX = (int) (event.totalDeltaX() / UI_SCALE);
        int deltaY = (int) (event.totalDeltaY() / UI_SCALE);

        forEachSelected(element -> {
            var startPos = dragStartPositions.get(element);
            if (startPos == null) return;

            int newX = startPos.x() + deltaX;
            int newY = startPos.y() - deltaY; // Invert Y axis for screen coordinates
            dragCurrentPositions.put(element, new Point(newX, newY));

            var currentElement = element.current();
            if (currentElement == null) return;

            if (newX == currentElement.x() && newY == currentElement.y()) {
                // No change
                return;
            }

            justDragged = true;

            // Replace the element in the sign with a new one at the new position
            context.roadSign().updateElement(
                element.id(),
                updatedElement -> updatedElement.withPosition(newX, newY)
            );
        });
    }

    public void handleDragEnd() {
        dragStartPositions.clear();
        dragCurrentPositions.clear();
    }

    public void handleMouseDown(Editable<SignElement> element, UiElement<?> uiElement) {
        // If ctrl is held, toggle selection
        if (KeyUtil.hasControlDown()) {
            context.setSelected(null, false); // So that no controls are shown
            context.toggleSelection(element);
        } else {
            // Don't clear selection yet, so that we can drag multiple elements
            var isSelected = context.isSelected(element);
            context.setSelected(element, !isSelected);
        }
        uiElement.focused(false);
    }

    public void handleMouseUp(Editable<SignElement> element, UiElement<?> uiElement) {
        // If ctrl is held, toggle selection
        if (!KeyUtil.hasControlDown() && !justDragged) {
            // Clear selection and select the clicked element
            context.setSelected(element, true);
            uiElement.focused(true);
        }
        justDragged = false;
    }

    /**
     * Performs the given action on each selected element and clears the old selection.
     *
     * @param action the action to perform on each selected element
     */
    private void forEachSelectedAndClearOld(Consumer<Editable<SignElement>> action) {
        // Clear old selection and set new selection
        var newSelection = new HashSet<>(context.selection());
        context.clearSelection();
        newSelection.forEach(action);
    }

    /**
     * Performs the given action on each selected element.
     *
     * @param action the action to perform on each selected element
     */
    private void forEachSelected(Consumer<Editable<SignElement>> action) {
        context.selection().forEach(action);
    }

    private void spawnElementNearSelected(@Nullable Editable<SignElement> element) {
        spawnElementNear(element, context.selected());
    }

    private void spawnElementNear(@Nullable Editable<SignElement> element, @Nullable Editable<SignElement> other) {
        if (element == null) return;
        Point position;
        if (other == null) {
            position = context.roadSign().center();
        } else {
            var current = other.current();
            position = new Point(
                // Position the new element offset 4px from the selected element, so they don't overlap
                current.x() + SPAWN_OFFSET,
                current.y() + SPAWN_OFFSET
            );
        }
        var newElement = element.current().withPosition(position.x(), position.y());
        var editable = context.roadSign().addElement(newElement);
        context.setSelected(editable, false);
    }
}
