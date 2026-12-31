package com.contentvault.view.idea;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.LayoutManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import com.contentvault.model.Idea;
import com.contentvault.model.IdeaFilter;
import com.contentvault.model.IdeaStatus;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Buttons;
import com.contentvault.view.component.ColumnLayout;
import com.contentvault.view.component.DragMouse;
import com.contentvault.view.component.Panels;
import com.contentvault.view.component.RowLayout;
import com.contentvault.view.component.ShapeIcon;
import com.contentvault.view.component.Texts;
import com.contentvault.view.theme.Theme;

/** One column per stage. Cards can be dragged to another stage or to another place in the same column. */
public class BoardView implements IdeaView {

    private static final int COLUMN_WIDTH = 252;
    /** More cards than this in one column would make the board slow and unreadable. */
    private static final int COLUMN_LIMIT = 100;

    private final MainFrame window;
    private final JPanel board = new JPanel(new BoardLayout());
    private final JScrollPane scroll = new JScrollPane(board, JScrollPane.VERTICAL_SCROLLBAR_NEVER,
            JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
    private final List<Column> columns = new ArrayList<>();

    public BoardView(MainFrame window) {
        this.window = window;
        board.setBackground(Theme.color("content"));
        Panels.pad(board, 14, 20, 12, 20);
        scroll.setBorder(null);
        scroll.getHorizontalScrollBar().setUnitIncrement(24);
        for (IdeaStatus status : IdeaStatus.values()) {
            Column column = new Column(status);
            columns.add(column);
            board.add(column);
        }
    }

    @Override
    public JComponent getComponent() { return scroll; }

    @Override
    public Idea getFocused() {
        for (Column column : columns) {
            Idea focused = IdeaView.findFocused(column.cards, column.ideas);
            if (focused != null) {
                return focused;
            }
        }
        return null;
    }

    /** The board needs the filter instead of a list, because the order inside a column is set by hand. */
    public void show(IdeaFilter filter) {
        for (Column column : columns) {
            boolean wanted = filter.getStatuses().isEmpty() || filter.getStatuses().contains(column.status);
            column.setVisible(wanted);
            column.fill(wanted ? window.getApp().ideas().findColumn(column.status, filter) : List.of());
        }
        scroll.revalidate();
        scroll.repaint();
    }

    @Override
    public void show(List<Idea> ideas) {
        throw new UnsupportedOperationException("The board shows a filter, not a list");
    }

    /** Where a card would land. */
    private record Target(Column column, int index) {
    }

    private Target targetAt(Point onBoard) {
        for (Column column : columns) {
            Rectangle bounds = column.getBounds();
            if (column.isVisible() && onBoard.x >= bounds.x && onBoard.x < bounds.x + bounds.width + 6) {
                return new Target(column, column.indexAt(SwingUtilities.convertPoint(board, onBoard, column.cards)));
            }
        }
        return null;
    }

    /** Handles dragging one card. */
    private final class CardDrag implements DragMouse.Handler {

        private final IdeaCard card;
        private Target target;

        CardDrag(IdeaCard card) {
            this.card = card;
        }

        @Override
        public void dragged(Component source, Point point) {
            Point onBoard = SwingUtilities.convertPoint(source, point, board);
            scrollNearEdge(onBoard.x);
            Target next = targetAt(onBoard);
            if (target != null && (next == null || next.column() != target.column())) {
                target.column().markInsertion(-1);
            }
            target = next;
            if (next != null) {
                next.column().markInsertion(next.index());
            }
        }

        private void scrollNearEdge(int x) {
            Rectangle visible = scroll.getViewport().getViewRect();
            int edge = 50;
            if (x > visible.x + visible.width - edge) {
                board.scrollRectToVisible(new Rectangle(x + edge, visible.y, 1, 1));
            } else if (x < visible.x + edge) {
                board.scrollRectToVisible(new Rectangle(Math.max(0, x - edge), visible.y, 1, 1));
            }
        }

        @Override
        public void dropped() {
            clearMarks();
            if (target == null) {
                return;
            }
            Idea idea = card.getIdea();
            Column column = target.column();
            Idea above = column.ideaAbove(target.index(), idea);
            Runnable move = () -> window.getApp().ideas().move(idea, column.status, above);
            if (idea.getStatus() == column.status) {
                window.run(move); // The new order is easy to see, so it needs no message.
            } else {
                window.runWithUndo(idea.getKey() + " moved to " + column.status.getLabel(), move);
            }
        }

        @Override
        public void cancelled() {
            clearMarks();
            target = null;
        }

        private void clearMarks() {
            for (Column column : columns) {
                column.markInsertion(-1);
            }
        }
    }

    /** One stage: a heading, a button to add an idea, and the cards. */
    private final class Column extends JPanel {

        private static final long serialVersionUID = 1L;
        private final IdeaStatus status;
        private final JLabel count = Texts.muted("");
        private final CardList cards = new CardList();
        private transient List<Idea> ideas = List.of();

        Column(IdeaStatus status) {
            super(new java.awt.BorderLayout(0, 8));
            this.status = status;
            setOpaque(false);
            JPanel header = Panels.with(new RowLayout(7));
            header.add(Texts.withIcon(Texts.strong(status.getLabel()), ShapeIcon.status(status)));
            header.add(count, RowLayout.GROW);
            JButton add = Buttons.icon("plus", "New idea in " + status.getLabel(), () -> {
                Idea draft = new Idea();
                draft.setStatus(status);
                window.newIdea(draft);
            });
            header.add(add);
            Panels.pad(header, 0, 6, 0, 2);
            add(header, java.awt.BorderLayout.NORTH);
            add(Panels.scroll(cards), java.awt.BorderLayout.CENTER);
        }

        void fill(List<Idea> all) {
            ideas = all.subList(0, Math.min(COLUMN_LIMIT, all.size()));
            count.setText(String.valueOf(all.size()));
            cards.removeAll();
            for (Idea idea : ideas) {
                IdeaCard card = new IdeaCard(idea, false, null, () -> window.openIdea(idea));
                card.setComponentPopupMenu(IdeaMenu.create(window, idea));
                DragMouse.install(card, new CardDrag(card));
                cards.add(card);
            }
            if (all.size() > COLUMN_LIMIT) {
                cards.add(Texts.muted((all.size() - COLUMN_LIMIT) + " more. Use a filter to see them."));
            }
            cards.revalidate();
            cards.repaint();
        }

        /** The number of cards above a point. */
        int indexAt(Point point) {
            for (int i = 0; i < ideas.size(); i++) {
                Rectangle bounds = cards.getComponent(i).getBounds();
                if (point.y < bounds.y + bounds.height / 2) {
                    return i;
                }
            }
            return ideas.size();
        }

        /** The card that will be right above the dropped one, skipping the dropped card itself. */
        Idea ideaAbove(int index, Idea dropped) {
            for (int i = index - 1; i >= 0; i--) {
                if (ideas.get(i) != dropped) {
                    return ideas.get(i);
                }
            }
            return null;
        }

        void markInsertion(int index) { cards.setInsertion(index); }
    }

    /** The cards of one column, with a line that shows where a dragged card will land. */
    private static final class CardList extends JPanel {

        private static final long serialVersionUID = 1L;
        private static final int GAP = 8;
        private int insertion = -1;

        CardList() {
            super(new ColumnLayout(GAP));
            setOpaque(false);
            Panels.pad(this, 4, 0, 20, 4);
        }

        void setInsertion(int insertion) {
            if (this.insertion != insertion) {
                this.insertion = insertion;
                repaint();
            }
        }

        @Override
        protected void paintChildren(Graphics graphics) {
            super.paintChildren(graphics);
            if (insertion < 0) {
                return;
            }
            int y = 2;
            if (insertion > 0 && insertion <= getComponentCount()) {
                Rectangle above = getComponent(insertion - 1).getBounds();
                y = above.y + above.height + GAP / 2 - 1;
            }
            Color accent = Theme.color("accent");
            graphics.setColor(accent);
            graphics.fillRoundRect(0, Math.max(1, y - 1), getWidth() - 4, 3, 3, 3);
        }
    }

    /** Columns next to each other, as high as the window and at least a fixed width. */
    private static final class BoardLayout implements LayoutManager {

        private static final int GAP = 12;

        private static List<Component> visible(java.awt.Container parent) {
            List<Component> list = new ArrayList<>();
            for (Component component : parent.getComponents()) {
                if (component.isVisible()) {
                    list.add(component);
                }
            }
            return list;
        }

        @Override
        public Dimension preferredLayoutSize(java.awt.Container parent) {
            int count = visible(parent).size();
            return new Dimension(count * (COLUMN_WIDTH + GAP) - GAP + parent.getInsets().left + parent.getInsets().right, 200);
        }

        @Override
        public void layoutContainer(java.awt.Container parent) {
            int x = parent.getInsets().left;
            int height = parent.getHeight() - parent.getInsets().top - parent.getInsets().bottom;
            for (Component component : visible(parent)) {
                component.setBounds(x, parent.getInsets().top, COLUMN_WIDTH, height);
                x += COLUMN_WIDTH + GAP;
            }
        }

        @Override
        public Dimension minimumLayoutSize(java.awt.Container parent) { return new Dimension(0, 0); }

        @Override
        public void addLayoutComponent(String name, Component component) { }

        @Override
        public void removeLayoutComponent(Component component) { }
    }
}
