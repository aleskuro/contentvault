package com.contentvault.view.library;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.JComponent;
import javax.swing.SwingWorker;

import com.contentvault.view.component.Texts;
import com.contentvault.view.theme.Theme;

/** Shows an image file. It is read in the background and made smaller first, so large photos do not slow anything down. */
public class ImageView extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final int CACHE_SIZE = 80;

    /** Images that were read before. The oldest ones make room for new ones. */
    private static final Map<String, BufferedImage> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) { return size() > CACHE_SIZE; }
    };

    private final int height;
    private final boolean fill;
    private transient BufferedImage image;
    private String message = "";

    /** @param fill true to cut off what does not fit, false to show the whole image */
    public ImageView(Path file, int height, boolean fill) {
        this.height = height;
        this.fill = fill;
        int size = fill ? 400 : 900;
        String key = file + "@" + size;
        image = CACHE.get(key);
        if (image == null) {
            new SwingWorker<BufferedImage, Void>() {
                @Override
                protected BufferedImage doInBackground() throws IOException { return read(file, size); }

                @Override
                protected void done() {
                    try {
                        image = get();
                        CACHE.put(key, image);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException problem) {
                        message = "This image cannot be shown";
                    }
                    revalidate();
                    repaint();
                }
            }.execute();
        }
    }

    /** Reads only every second, third, ... pixel of a large image. That needs far less memory. */
    static BufferedImage read(Path file, int size) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(file.toFile())) {
            Iterator<ImageReader> readers = input == null ? null : ImageIO.getImageReaders(input);
            if (readers == null || !readers.hasNext()) {
                throw new IOException("Not a readable image: " + file.getFileName());
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int step = Math.max(1, Math.min(reader.getWidth(0), reader.getHeight(0)) / size);
                ImageReadParam settings = reader.getDefaultReadParam();
                settings.setSourceSubsampling(step, step, 0, 0);
                return reader.read(0, settings);
            } finally {
                reader.dispose();
            }
        }
    }

    @Override
    public Dimension getPreferredSize() {
        if (!fill && image != null && getWidth() > 0) {
            double scale = Math.min(1, Math.min((double) getWidth() / image.getWidth(), (double) height / image.getHeight()));
            return new Dimension(100, (int) Math.ceil(image.getHeight() * scale));
        }
        return new Dimension(100, height);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        Shape frame = new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 12, 12);
        g.setColor(Theme.color("well"));
        g.fill(frame);
        if (image == null) {
            g.setColor(Theme.color("muted"));
            g.setFont(Theme.font(Theme.SMALL));
            javax.swing.plaf.basic.BasicGraphicsUtils.drawString(Texts.muted(""), g, message, 12, getHeight() / 2f);
        } else {
            double across = (double) getWidth() / image.getWidth();
            double down = (double) getHeight() / image.getHeight();
            double scale = fill ? Math.max(across, down) : Math.min(1, Math.min(across, down));
            int width = (int) Math.round(image.getWidth() * scale);
            int scaledHeight = (int) Math.round(image.getHeight() * scale);
            g.clip(frame);
            g.drawImage(image, (getWidth() - width) / 2, (getHeight() - scaledHeight) / 2, width, scaledHeight, null);
        }
        g.dispose();
    }
}
