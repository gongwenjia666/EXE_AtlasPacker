package com.atlaspacker;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 预览区：两个页签。
 * <ul>
 *   <li>原图：选好图片目录后立刻列出目录里的图，逐张看，不用等打包</li>
 *   <li>图集结果：打包完成后列出所有页面，可切换</li>
 * </ul>
 */
public final class PreviewPanel extends JPanel {

    private static final List<String> IMAGE_EXT = Arrays.asList(
            ".png", ".jpg", ".jpeg", ".bmp", ".gif", ".webp", ".tga");

    private final JTabbedPane tabs = new JTabbedPane();
    private final SourceView sourceView = new SourceView();
    private final AtlasView atlasView = new AtlasView();

    public PreviewPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("预览"));
        tabs.addTab("原图", sourceView);
        tabs.addTab("图集结果", atlasView);
        add(tabs, BorderLayout.CENTER);
    }

    /** 图片目录变化时调用：立即扫描并显示目录里的散图。 */
    public void loadSource(File dir) {
        sourceView.load(dir);
        tabs.setSelectedIndex(0);
    }

    /** 打包完成后调用：加载生成的图集页面并切到结果页签。 */
    public void loadAtlas(File dir, String baseName) {
        atlasView.load(dir, baseName);
        tabs.setSelectedIndex(1);
    }

    public void clearAtlas() {
        atlasView.clear();
    }

    public int getSourceCount() {
        return sourceView.count();
    }

    // ---------------------------------------------------------------- 原图页签

    private static final class SourceView extends JPanel {
        private final DefaultListModel<String> model = new DefaultListModel<>();
        private final JList<String> list = new JList<>(model);
        private final ImageView view = new ImageView();
        private final JLabel header = new JLabel("选择图片目录后，这里会列出目录里的图");
        private final JLabel info = new JLabel(" ", JLabel.CENTER);
        private final List<File> files = new ArrayList<>();
        private int loadSeq;

        SourceView() {
            setLayout(new BorderLayout(6, 6));
            setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

            JPanel top = new JPanel();
            top.setLayout(new BoxLayout(top, BoxLayout.X_AXIS));
            top.add(header);
            top.add(Box.createHorizontalGlue());
            add(top, BorderLayout.NORTH);

            list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            list.setFixedCellWidth(200);
            list.addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    showSelected();
                }
            });

            JScrollPane listScroll = new JScrollPane(list);
            listScroll.setPreferredSize(new Dimension(210, 260));
            JScrollPane viewScroll = new JScrollPane(view);

            JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listScroll, viewScroll);
            split.setResizeWeight(0);
            split.setContinuousLayout(true);
            add(split, BorderLayout.CENTER);

            info.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
            add(info, BorderLayout.SOUTH);
        }

        int count() {
            return files.size();
        }

        void load(File dir) {
            model.clear();
            files.clear();
            view.setImage(null);
            if (dir == null || !dir.isDirectory()) {
                header.setText("选择图片目录后，这里会列出目录里的图");
                info.setText(" ");
                return;
            }
            File[] all = dir.listFiles(f -> f.isFile() && isImage(f.getName()));
            if (all == null) {
                all = new File[0];
            }
            Arrays.sort(all, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
            long total = 0;
            for (File f : all) {
                files.add(f);
                model.addElement(f.getName());
                total += f.length();
            }
            header.setText("共 " + files.size() + " 张，合计 " + human(total) + "（标注了 " + IMAGE_EXT.size() + " 种后缀）");
            if (files.isEmpty()) {
                info.setText("这个目录里没有可识别为图片的文件");
                return;
            }
            list.setSelectedIndex(0);
        }

        private void showSelected() {
            int i = list.getSelectedIndex();
            if (i < 0 || i >= files.size()) {
                return;
            }
            File f = files.get(i);
            final int seq = ++loadSeq;
            info.setText(f.getName() + " · 读取中…");
            new SwingWorker<BufferedImage, Void>() {
                @Override
                protected BufferedImage doInBackground() {
                    try {
                        return ImageIO.read(f);
                    } catch (IOException ex) {
                        return null;
                    }
                }

                @Override
                protected void done() {
                    if (seq != loadSeq) {
                        return;
                    }
                    try {
                        BufferedImage img = get();
                        view.setImage(img);
                        if (img == null) {
                            info.setText(f.getName() + " · 无法解码这个格式（TGA/WebP 需要引擎侧处理）");
                        } else {
                            info.setText(f.getName() + " · " + img.getWidth() + "×" + img.getHeight()
                                    + " · " + human(f.length()));
                        }
                    } catch (Exception ex) {
                        info.setText(f.getName() + " · 读取失败：" + ex.getMessage());
                    }
                }
            }.execute();
        }

        private static boolean isImage(String name) {
            String n = name.toLowerCase(Locale.ROOT);
            for (String ext : IMAGE_EXT) {
                if (n.endsWith(ext)) {
                    return true;
                }
            }
            return false;
        }

        private static String human(long bytes) {
            if (bytes < 1024) {
                return bytes + " B";
            }
            if (bytes < 1024 * 1024) {
                return String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0);
            }
            return String.format(Locale.ROOT, "%.1f MB", bytes / 1048576.0);
        }
    }

    // ------------------------------------------------------------ 图集结果页签

    private static final class AtlasView extends JPanel {
        private final JComboBox<String> pageBox = new JComboBox<>();
        private final ImageView view = new ImageView();
        private final JLabel info = new JLabel("打包完成后在这里看图集", JLabel.CENTER);
        private final List<File> pages = new ArrayList<>();
        private boolean loading;

        AtlasView() {
            setLayout(new BorderLayout(6, 6));
            setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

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

            add(new JScrollPane(view), BorderLayout.CENTER);
            info.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
            add(info, BorderLayout.SOUTH);
        }

        void load(File dir, String baseName) {
            pages.clear();
            loading = true;
            pageBox.removeAllItems();
            if (dir != null && dir.isDirectory()) {
                File first = firstExisting(dir, baseName);
                if (first != null) {
                    pages.add(first);
                }
                for (int i = 2; i < 1000; i++) {
                    File f = firstExisting(dir, baseName + i);
                    if (f == null) {
                        break;
                    }
                    pages.add(f);
                }
            }
            if (pages.isEmpty()) {
                view.setImage(null);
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

        private static File firstExisting(File dir, String base) {
            File png = new File(dir, base + ".png");
            if (png.isFile()) {
                return png;
            }
            File jpg = new File(dir, base + ".jpg");
            return jpg.isFile() ? jpg : null;
        }

        private void showPage(int index) {
            if (index < 0 || index >= pages.size()) {
                return;
            }
            File f = pages.get(index);
            try {
                BufferedImage img = ImageIO.read(f);
                view.setImage(img);
                if (img != null) {
                    info.setText(f.getName() + " · " + img.getWidth() + "×" + img.getHeight()
                            + " · 第 " + (index + 1) + "/" + pages.size() + " 页");
                }
            } catch (IOException ex) {
                info.setText("读取失败：" + ex.getMessage());
            }
        }

        void clear() {
            pages.clear();
            loading = true;
            pageBox.removeAllItems();
            loading = false;
            view.setImage(null);
            info.setText("打包完成后在这里看图集");
        }
    }

    /** 供外部在 EDT 外触发的便捷封装。 */
    public void loadSourceLater(File dir) {
        SwingUtilities.invokeLater(() -> loadSource(dir));
    }
}
