package com.contentvault.view;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.IllegalComponentStateException;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.SecondaryLoop;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.text.JTextComponent;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.rules.TestRule;
import org.junit.runners.model.Statement;

import com.formdev.flatlaf.FlatLaf;

import com.contentvault.controller.VaultTestBase;
import com.contentvault.view.component.FormDialog;
import com.contentvault.view.component.Popover;
import com.contentvault.view.component.Toast;
import com.contentvault.view.component.WrappedText;
import com.contentvault.view.theme.Theme;

/**
 * Uses the main window the way a person with a mouse does, but never shows it.
 * Mouse events go to the window, which decides what they hit. Tests run on the
 * event thread like the rest of Swing.
 */
public abstract class ViewTestBase extends VaultTestBase {

    private static final int PATIENCE_MILLISECONDS = 8000;

    protected MainFrame window;
    private Throwable failure;
    private final Deque<Runnable> answers = new ArrayDeque<>();
    /** The window that gets the mouse and the keys: the main window, or a dialog while it is open. */
    private Window front;

    @Rule
    public final TestRule onEventThread = (test, description) -> new Statement() {
        @Override
        public void evaluate() throws Throwable {
            Thread.setDefaultUncaughtExceptionHandler((thread, problem) -> failure = problem);
            SwingUtilities.invokeAndWait(() -> {
                try {
                    test.evaluate();
                } catch (Throwable problem) {
                    failure = failure == null ? problem : failure;
                }
            });
            if (failure != null) {
                throw failure;
            }
        }
    };

    @BeforeClass
    public static void needsAScreen() {
        assumeFalse("Swing windows need a screen", GraphicsEnvironment.isHeadless());
    }

    @Before
    public void openWindow() {
        if (!(UIManager.getLookAndFeel() instanceof FlatLaf)) {
            Theme.install(false);
        }
        FormDialog.setPresenter(dialog -> {
            if (answers.isEmpty()) {
                throw new AssertionError("Nobody expected the window \"" + dialog.getTitle() + "\": " + textsIn(dialog));
            }
            Window behind = front;
            front = dialog;
            answers.remove().run();
            front = behind;
            settle();
        });
        createWindow();
    }

    /** Sends the mouse and the keys to another window. */
    protected void use(Window other) {
        front = other;
        settle();
    }

    /** Says what to do in the next dialog. Dialogs are filled in and closed without ever being shown. */
    protected void answer(Runnable steps) {
        answers.add(steps);
    }

    /** Presses a button in the next dialog. */
    protected void answer(String button) {
        answer(() -> click(button));
    }

    /** The dialog that is being answered. */
    protected Window dialog() { return front; }

    /** All texts that can be read in the dialog, or else in the main window. */
    protected List<String> texts() {
        return textsIn(front);
    }

    /** All texts that can be read in a window or panel. */
    private static List<String> textsIn(Container area) {
        List<String> texts = new ArrayList<>();
        findAll(area, JLabel.class).forEach(label -> texts.add(label.getText()));
        findAll(area, WrappedText.class).forEach(text -> texts.add(nameOf(text)));
        return texts;
    }

    /** Opens a new window for the current workspace, as after signing in. */
    protected void createWindow() {
        closeWindow();
        window = new MainFrame(app);
        window.addNotify();
        window.setSize(1300, 800);
        front = window;
        settle();
    }

    @After
    public void closeWindow() {
        if (window != null) {
            window.getCurrent().leave(); // Saves what was typed, as closing the program does.
            window.dispose();
            window = null;
        }
        assertTrue("A dialog that was expected did not open", answers.isEmpty());
    }

    @Override
    protected void restart() {
        closeWindow();
        super.restart();
        createWindow();
    }

    /** Handles everything that waits in the event queue, such as a refresh after a change. */
    protected void settle() {
        for (int round = 0; round < 3; round++) {
            SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
            SwingUtilities.invokeLater(loop::exit);
            loop.enter();
            window.validate();
            front.validate();
        }
    }

    /** For work in the background, and for timers. */
    protected void waitUntil(String what, BooleanSupplier condition) {
        long end = System.currentTimeMillis() + PATIENCE_MILLISECONDS;
        while (!condition.getAsBoolean()) {
            assertTrue("Waited too long until " + what, System.currentTimeMillis() < end);
            try {
                Thread.sleep(15);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
            settle();
        }
    }

    protected void show(Page page) {
        window.show(page);
        settle();
    }

    // Finding

    protected static <T extends Component> List<T> findAll(Container area, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : area.getComponents()) {
            if (child.isVisible()) {
                if (type.isInstance(child)) {
                    found.add(type.cast(child));
                }
                if (child instanceof Container container) {
                    found.addAll(findAll(container, type));
                }
            }
        }
        return found;
    }

    /** Finds a visible component by its text or, when it has none, by the name a screen reader would say. */
    protected static <T extends Component> T find(Container area, Class<T> type, String text) {
        T found = findOrNull(area, type, text);
        assertNotNull("There is no " + type.getSimpleName() + " \"" + text + "\"", found);
        return found;
    }

    protected static <T extends Component> T findOrNull(Container area, Class<T> type, String text) {
        for (T component : findAll(area, type)) {
            if (text.equals(textOf(component)) || text.equals(nameOf(component))) {
                return component;
            }
        }
        return null;
    }

    protected <T extends Component> T find(Class<T> type, String text) {
        return find(front, type, text);
    }

    /** Whether a text can be seen in the main area of the window. */
    protected boolean isShown(String text) {
        return findAll(window.getCurrent(), JLabel.class).stream().anyMatch(label -> text.equals(label.getText()))
                || findAll(window.getCurrent(), JComponent.class).stream().anyMatch(part -> text.equals(nameOf(part)));
    }

    private static String textOf(Component component) {
        return component instanceof AbstractButton button ? button.getText() : component instanceof JLabel label ? label.getText() : null;
    }

    protected static String nameOf(Component component) {
        return component.getAccessibleContext() == null ? null : component.getAccessibleContext().getAccessibleName();
    }

    /** The field that belongs to a label on a form. */
    protected static <T extends Component> T field(Container form, Class<T> type, String name) {
        for (JLabel label : findAll(form, JLabel.class)) {
            if (name.equals(label.getText()) && label.getLabelFor() != null) {
                Component field = label.getLabelFor();
                return type.isInstance(field) ? type.cast(field) : findAll((Container) field, type).get(0);
            }
        }
        throw new AssertionError("There is no field \"" + name + "\"");
    }

    /** The message at the bottom of the window, or an empty text. */
    protected String toast() {
        List<Toast> toasts = findAll(window.getLayeredPane(), Toast.class);
        return toasts.isEmpty() ? "" : findAll(toasts.get(0), JLabel.class).get(0).getText();
    }

    // Mouse

    protected void click(Component component) {
        click(component, component.getWidth() / 2, component.getHeight() / 2);
    }

    protected void click(Component component, int x, int y) {
        Point point = onWindow(component, x, y);
        mouse(MouseEvent.MOUSE_PRESSED, point);
        mouse(MouseEvent.MOUSE_RELEASED, point);
        mouse(MouseEvent.MOUSE_CLICKED, point);
        settle();
    }

    /** Clicks a button by its text or name. */
    protected void click(String button) {
        click(find(AbstractButton.class, button));
    }

    /** Drags from the middle of one component to a point on another. */
    protected void drag(Component source, Component target, int x, int y) {
        startDrag(source, target, x, y);
        mouse(MouseEvent.MOUSE_RELEASED, SwingUtilities.convertPoint(target, x, y, front));
        settle();
    }

    protected void startDrag(Component source, Component target, int x, int y) {
        Point from = onWindow(source, source.getWidth() / 2, source.getHeight() / 2);
        Point to = SwingUtilities.convertPoint(target, x, y, front);
        mouse(MouseEvent.MOUSE_PRESSED, from);
        for (int step = 1; step <= 5; step++) {
            mouse(MouseEvent.MOUSE_DRAGGED, new Point(from.x + (to.x - from.x) * step / 5, from.y + (to.y - from.y) * step / 5));
        }
    }

    private Point onWindow(Component component, int x, int y) {
        assertTrue("Not in this window: " + component, SwingUtilities.isDescendingFrom(component, front));
        if (component instanceof JComponent part) {
            part.scrollRectToVisible(new Rectangle(Math.max(0, x - 10), Math.max(0, y - 10), 20, 20));
            settle();
        }
        return SwingUtilities.convertPoint(component, x, y, front);
    }

    private void mouse(int type, Point point) {
        boolean down = type == MouseEvent.MOUSE_PRESSED || type == MouseEvent.MOUSE_DRAGGED;
        front.dispatchEvent(new MouseEvent(front, type, System.currentTimeMillis(), down ? InputEvent.BUTTON1_DOWN_MASK : 0,
                point.x, point.y, 1, false, MouseEvent.BUTTON1));
    }

    // Keyboard, lists and forms

    /** Presses a key as if the component had the focus. */
    protected void press(JComponent component, String key) {
        KeyStroke stroke = KeyStroke.getKeyStroke(key);
        SwingUtilities.processKeyBindings(new KeyEvent(component, KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                stroke.getModifiers(), stroke.getKeyCode(), KeyEvent.CHAR_UNDEFINED));
        settle();
    }

    /** Leaves a field, as when someone clicks somewhere else. Windows that are not shown have no real focus. */
    protected void leaveField(JTextComponent field) {
        for (FocusListener listener : field.getFocusListeners()) {
            listener.focusLost(new FocusEvent(field, FocusEvent.FOCUS_LOST));
        }
        settle();
    }

    /** A text field or text box by its name, or by the hint it shows while it is empty. */
    protected JTextComponent text(String name) {
        for (JTextComponent field : findAll(front, JTextComponent.class)) {
            if (name.equals(nameOf(field)) || name.equals(field.getClientProperty("JTextField.placeholderText"))) {
                return field;
            }
        }
        throw new AssertionError("There is no text field \"" + name + "\"");
    }

    /** Runs an entry of an idea's menu. */
    protected void chooseFromMenu(JPopupMenu menu, String text) {
        try {
            menu.show(front, 0, 0); // Fills the menu. It cannot appear, because its window is not visible.
        } catch (IllegalComponentStateException expected) {
            menu.setInvoker(null);
        }
        for (Component entry : menu.getComponents()) {
            if (entry instanceof JMenuItem item && text.equals(item.getText())) {
                assertTrue(text + " is disabled", item.isEnabled());
                item.doClick(0);
                settle();
                return;
            }
        }
        throw new AssertionError("The menu has no entry \"" + text + "\"");
    }

    protected Popover openList() {
        List<Popover> lists = findAll(front, Popover.class);
        assertTrue("No list is open", !lists.isEmpty());
        return lists.get(0);
    }

    protected boolean isListOpen() {
        return !findAll(front, Popover.class).isEmpty();
    }

    /** Clicks an entry in the open list. */
    protected void choose(String text) {
        JList<?> list = findAll(openList(), JList.class).get(0);
        for (int i = 0; i < list.getModel().getSize(); i++) {
            if (text.equals(entry(list, i))) {
                Rectangle cell = list.getCellBounds(i, i);
                click(list, cell.x + 30, cell.y + cell.height / 2);
                return;
            }
        }
        throw new AssertionError("The list has no entry \"" + text + "\"");
    }

    private static <T> String entry(JList<T> list, int index) {
        Component row = list.getCellRenderer().getListCellRendererComponent(list, list.getModel().getElementAt(index), index, false, false);
        return ((JLabel) ((Container) row).getComponent(0)).getText();
    }

    /** Types in a field of the open form. */
    protected void type(String field, String text) {
        field(front, JTextComponent.class, field).setText(text);
    }

    /** Opens the list of a field and picks something. */
    protected void choose(String field, String option) {
        click(field(front, JButton.class, field));
        choose(option);
    }
}
