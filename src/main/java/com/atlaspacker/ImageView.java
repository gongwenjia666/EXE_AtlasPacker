package com.atlaspacker;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** 带方格底、按窗口等比缩放的图片画布。 */
final class ImageView extends JComponent {

    private BufferedImage image;
    private static final Color CHECKER_A = new Color(0x3A3A3A);
    private static final Color CHECKER_B = new Color(0x2E2E2E);

    void setImage(BufferedImage image) {
        this.image = image;
        repaint();
    }

    BufferedImage getImage() {
        return image;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int w = getWidth();
        int h = getHeight();

        int cell = 12;
        for (int y = 0; y < h; y += cell) {
            for (int x = 0; x < w; x += cell) {
                boolean dark = ((x / cell) + (y / cell)) % 2 == 0;
                g2.setColor(dark ? CHECKER_A : CHECKER_B);
                g2.fillRect(x, y, cell, cell);
            }
        }

        if (image != null && image.getWidth() > 0 && image.getHeight() > 0) {
            double fit = Math.min((w - 16) / (double) image.getWidth(), (h - 16) / (double) image.getHeight());
            // 小图最多放大 2 倍，大图缩到窗口内
            double scale = Math.min(fit, 2.0);
            if (scale <= 0) {
                scale = 0.01;
            }
            int dw = Math.max(1, (int) Math.round(image.getWidth() * scale));
            int dh = Math.max(1, (int) Math.round(image.getHeight() * scale));
            int dx = (w - dw) / 2;
            int dy = (h - dh) / 2;
            g2.drawImage(image, dx, dy, dw, dh, null);
            g2.setColor(new Color(0x66FFFFFF, true));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRect(dx, dy, dw, dh);
        }

        g2.dispose();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(360, 320);
    }
}
