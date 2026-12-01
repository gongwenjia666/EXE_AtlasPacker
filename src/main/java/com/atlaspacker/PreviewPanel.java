package com.atlaspacker;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 打包结果预览：多页时用下拉框切换，自动缩放适应面板。 */
public final class PreviewPanel extends JPanel {

    private final JComboBox<String> pageBox = new JComboBox<>();
    private final ImageCanvas canvas = new ImageCanvas();
    private final JLabel info = new JLabel("打包后在这里预览图集", SwingConstants.CENTER);
    private final List<File> pages = new ArrayList<>();
    private boolean loading;

    public PreviewPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("图集预览"));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.X_AXIS));
        top.add(new JLabel("页面"));
        top.add(Box.createHorizontalStrut(6));
        pageBox.setMaximumSize(new Dimension(220, 26));
        pageBox.addActionListener(e -> {
            if (!loading) {
                showPage(pageBox.getSelectedIndex());
            }
        });
        top.add(pageBox);
        top.add(Box.createHorizontalGlue());
        add(top, BorderLayout.NORTH);

        add(new JScrollPane(canvas), BorderLayout.CENTER);

        info.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        add(info, BorderLayout.SOUTH);
    }

    /** 扫描输出目录里属于本次图集的页面图片（pack.png、pack2.png…）。 */
    public void load(File dir, String baseName) {
        pages.clear();
        loading = true;
        pageBox.removeAllItems();
        if (dir != null && dir.isDirectory()) {
            List<File> found = new ArrayList<>();
            File direct = new File(dir, baseName + ".png");
            File directJpg = new File(dir, baseName + ".jpg");
            if (direct.isFile()) {
                found.add(direct);
            } else if (directJpg.isFile()) {
                found.add(directJpg);
            }
            for (int i = 2; i < 1000; i++) {
                File f = new File(dir, baseName + i + ".png");
                File g = new File(dir, baseName + i + ".jpg");
                if (f.isFile()) {
                    found.add(f);
                } else if (g.isFile()) {
                    found.add(g);
                } else {
                    break;
                }
            }
            found.sort(Comparator.comparing(File::getName));
            pages.addAll(found);
        }

        if (pages.isEmpty()) {
            canvas.setImage(null);
            info.setText("没有可预览的图集图片");
            loading = false;
            return;
        }
        for (File f : pages) {
            pageBox.addItem(f.getName());
        }
        pageBox.setSelectedIndex(0);
        loading = false;
        showPage(0);
    }

    private void showPage(int index) {
        if (index < 0 || index >= pages.size()) {
            return;
        }
        File f = pages.get(index);
        try {
            BufferedImage img = ImageIO.read(f);
            canvas.setImage(img);
            if (img != null) {
                info.setText(f.getName() + " · " + img.getWidth() + "×" + img.getHeight()
                        + " · 第 " + (index + 1) + "/" + pages.size() + " 页");
            }
        } catch (IOException ex) {
            info.setText("读取失败：" + ex.getMessage());
        }
    }

    public void clear() {
        pages.clear();
        loading = true;
        pageBox.removeAllItems();
        loading = false;
        canvas.setImage(null);
        info.setText("打包后在这里预览图集");
    }

    /** 画布：方格底 + 居中等比缩放。 */
    private static final class ImageCanvas extends JComponent {
        private BufferedImage image;

        void setImage(BufferedImage image) {
            this.image = image;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int w = getWidth();
            int h = getHeight();

            // 透明区域的棋盘格
            int cell = 12;
            for (int y = 0; y < h; y += cell) {
                for (int x = 0; x < w; x += cell) {
                    boolean dark = ((x / cell) + (y / cell)) % 2 == 0;
                    g2.setColor(dark ? new Color(0x3A3A3A) : new Color(0x2E2E2E));
                    g2.fillRect(x, y, cell, cell);
                }
            }

            if (image != null) {
                double fit = Math.min((w - 16) / (double) image.getWidth(), (h - 16) / (double) image.getHeight());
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
}
