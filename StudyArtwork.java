package studywords;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Icon;
import javax.swing.JPanel;

final class StudyArtwork {
    private static final Color RING = new Color(0x66FFFFFF, true);
    private static final Color STUDY_START = new Color(0xFFE0AD);
    private static final Color STUDY_END = new Color(0xFFC8AC);
    private static final Color REVIEW_START = new Color(0xFFEAD4);
    private static final Color REVIEW_END = new Color(0xF4C68B);
    private static final Color STUDY_SHAPE = new Color(0x18A83924, true);
    private static final Color REVIEW_SHAPE = new Color(0x1A9A5C25, true);

    enum Symbol implements Icon {
        BOOK, REVIEW, CARDS, CALENDAR;

        @Override
        public int getIconWidth() {
            return 20;
        }

        @Override
        public int getIconHeight() {
            return 20;
        }

        @Override
        public void paintIcon(Component owner, Graphics graphics, int x, int y) {
            Graphics2D pen = (Graphics2D) graphics.create(x, y, getIconWidth(), getIconHeight());
            try {
                pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                pen.setColor(owner.getForeground());
                pen.setStroke(new BasicStroke(1.65f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                switch (this) {
                    case BOOK:
                        pen.drawPolyline(new int[] {3, 7, 10, 13, 17, 17, 13, 10, 7, 3, 3},
                            new int[] {4, 4, 6, 4, 4, 14, 14, 16, 14, 14, 4}, 11);
                        pen.drawLine(10, 6, 10, 16);
                        break;
                    case REVIEW:
                        pen.drawArc(3, 3, 14, 14, 40, 294);
                        pen.drawPolyline(new int[] {12, 17, 17}, new int[] {6, 7, 3}, 3);
                        break;
                    case CARDS:
                        pen.drawRoundRect(3, 6, 13, 10, 3, 3);
                        pen.drawLine(6, 3, 16, 3);
                        pen.drawLine(18, 5, 18, 13);
                        pen.drawLine(6, 10, 12, 10);
                        break;
                    case CALENDAR:
                        pen.drawRoundRect(3, 5, 14, 12, 3, 3);
                        pen.drawLine(7, 3, 7, 7);
                        pen.drawLine(13, 3, 13, 7);
                        pen.drawLine(3, 9, 17, 9);
                        pen.drawPolyline(new int[] {7, 9, 13}, new int[] {13, 15, 11}, 3);
                        break;
                    default:
                        throw new AssertionError(this);
                }
            } finally {
                pen.dispose();
            }
        }
    }

    static class Card extends JPanel {
        private static final long serialVersionUID = 1L;
        private final boolean review;

        Card(LayoutManager layout, boolean review) {
            super(layout);
            this.review = review;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D paint = (Graphics2D) graphics.create();
            try {
                paint.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int width = getWidth();
                int height = getHeight();
                RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, width, height, 46, 46);
                paint.setPaint(new GradientPaint(0, 0, review ? REVIEW_START : STUDY_START,
                    width, height, review ? REVIEW_END : STUDY_END));
                paint.fill(shape);
                paint.clip(shape);
                int size = Math.min(width / 4, height);
                paint.setColor(review ? REVIEW_SHAPE : STUDY_SHAPE);
                paint.fillOval(-size / 3, height - size * 3 / 4, size, size);
                paint.fillOval(width - size * 2 / 3, -size / 4, size, size);
                paint.setColor(RING);
                paint.setStroke(new BasicStroke(2));
                paint.drawOval(width - size * 3 / 4, -size / 3, size, size);
                paint.drawOval(-size / 2, height - size / 2, size, size);
                paint.drawLine(width - size / 3, height - 28, width - size / 3 + 14, height - 28);
                paint.drawLine(width - size / 3 + 7, height - 35, width - size / 3 + 7, height - 21);
            } finally {
                paint.dispose();
            }
        }
    }

    private StudyArtwork() {
    }
}
