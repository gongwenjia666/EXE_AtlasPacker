package com.atlaspacker;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** 图集打包器主窗口。 */
public final class Main {

    private final JFrame frame = new JFrame("AtlasPacker 图集打包器");
    private final JTextField inputField = new JTextField(30);
    private final JTextField outputField = new JTextField(30);
    private final JTextField nameField = new JTextField("pack", 12);
    private final JTextField scaleField = new JTextField("1.0", 6);
    // 尺寸用普通文本框：随便填任意像素，不受微调框步进限制，也不会显示成 2,048
    private final JTextField maxWidthField = new JTextField("2048", 7);
    private final JTextField maxHeightField = new JTextField("2048", 7);
    private final JSpinner padX = new JSpinner(new SpinnerNumberModel(2, 0, 256, 1));
    private final JSpinner padY = new JSpinner(new SpinnerNumberModel(2, 0, 256, 1));
    private final JComboBox<String> formatBox = new JComboBox<>(new String[]{"libGDX 图集 (.atlas)", "JSON 图集 (.json)"});
    private final JComboBox<String> imageBox = new JComboBox<>(new String[]{"png", "jpg"});
    private final JCheckBox edgePadding = new JCheckBox("边缘留白", true);
    private final JCheckBox rotation = new JCheckBox("允许旋转", false);
    private final JCheckBox stripWhitespace = new JCheckBox("去除透明边", false);
    private final JCheckBox combineSubdirs = new JCheckBox("合并子目录", false);
    private final JCheckBox powerOfTwo = new JCheckBox("尺寸取 2 的幂", false);
    private final JCheckBox ignoreBlank = new JCheckBox("忽略全透明图", true);
    private final JTextArea logArea = new JTextArea(10, 50);
    private final JProgressBar progress = new JProgressBar();
    private final JButton packButton = new JButton("开始打包");
    private final JButton openButton = new JButton("打开输出目录");
    private final PreviewPanel preview = new PreviewPanel();
    /** 目录输入框的防抖：停止输入 400ms 后再扫描，避免每敲一个字符就扫一遍盘 */
    private final Timer sourceTimer = new Timer(400, e -> refreshSourcePreview());

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // 用默认外观
        }
        SwingUtilities.invokeLater(() -> new Main().show());
    }

    private void show() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(8, 8));

        // 内边距微调框去掉千分位显示
        for (JSpinner spinner : new JSpinner[]{padX, padY}) {
            spinner.setEditor(new JSpinner.NumberEditor(spinner, "0"));
            spinner.setPreferredSize(new Dimension(64, 26));
            spinner.setMaximumSize(new Dimension(64, 26));
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        row = addPathRow(form, c, row, "图片目录", inputField, true);
        row = addPathRow(form, c, row, "输出目录", outputField, false);

        JPanel namePanel = new JPanel();
        namePanel.setLayout(new BoxLayout(namePanel, BoxLayout.X_AXIS));
        namePanel.add(new JLabel("图集名称"));
        namePanel.add(Box.createHorizontalStrut(8));
        namePanel.add(nameField);
        namePanel.add(Box.createHorizontalStrut(18));
        namePanel.add(new JLabel("缩放"));
        namePanel.add(Box.createHorizontalStrut(8));
        namePanel.add(scaleField);
        namePanel.add(Box.createHorizontalStrut(8));
        JLabel scaleHint = smallHint("（1 = 原尺寸，0.5 = 一半）");
        namePanel.add(scaleHint);
        namePanel.add(Box.createHorizontalGlue());
        row = addRow(form, c, row, "基本", namePanel);

        JPanel sizePanel = new JPanel();
        sizePanel.setLayout(new BoxLayout(sizePanel, BoxLayout.X_AXIS));
        sizePanel.add(new JLabel("宽"));
        sizePanel.add(Box.createHorizontalStrut(6));
        sizePanel.add(maxWidthField);
        sizePanel.add(Box.createHorizontalStrut(14));
        sizePanel.add(new JLabel("高"));
        sizePanel.add(Box.createHorizontalStrut(6));
        sizePanel.add(maxHeightField);
        sizePanel.add(Box.createHorizontalStrut(18));
        sizePanel.add(new JLabel("内边距 X"));
        sizePanel.add(Box.createHorizontalStrut(6));
        sizePanel.add(padX);
        sizePanel.add(Box.createHorizontalStrut(10));
        sizePanel.add(new JLabel("Y"));
        sizePanel.add(Box.createHorizontalStrut(6));
        sizePanel.add(padY);
        sizePanel.add(Box.createHorizontalStrut(10));
        sizePanel.add(smallHint("（像素，任意填 16–16384）"));
        sizePanel.add(Box.createHorizontalGlue());
        row = addRow(form, c, row, "最大尺寸", sizePanel);

        JPanel formatPanel = new JPanel();
        formatPanel.setLayout(new BoxLayout(formatPanel, BoxLayout.X_AXIS));
        formatPanel.add(new JLabel("图集格式"));
        formatPanel.add(Box.createHorizontalStrut(6));
        formatPanel.add(formatBox);
        formatPanel.add(Box.createHorizontalStrut(18));
        formatPanel.add(new JLabel("图片格式"));
        formatPanel.add(Box.createHorizontalStrut(6));
        formatPanel.add(imageBox);
        formatPanel.add(Box.createHorizontalGlue());
        row = addRow(form, c, row, "输出", formatPanel);

        JPanel checks = new JPanel();
        checks.setLayout(new BoxLayout(checks, BoxLayout.X_AXIS));
        checks.add(edgePadding);
        checks.add(Box.createHorizontalStrut(8));
        checks.add(rotation);
        checks.add(Box.createHorizontalStrut(8));
        checks.add(stripWhitespace);
        checks.add(Box.createHorizontalStrut(8));
        checks.add(combineSubdirs);
        checks.add(Box.createHorizontalStrut(8));
        checks.add(powerOfTwo);
        checks.add(Box.createHorizontalStrut(8));
        checks.add(ignoreBlank);
        checks.add(Box.createHorizontalGlue());
        addRow(form, c, row, "选项", checks);

        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("日志"));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, logScroll, preview);
        split.setResizeWeight(0.48);
        split.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        split.setContinuousLayout(true);

        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setBorder(BorderFactory.createEmptyBorder(4, 12, 12, 12));
        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.add(packButton);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(openButton);
        buttons.add(Box.createHorizontalGlue());
        progress.setIndeterminate(false);
        progress.setPreferredSize(new Dimension(220, 18));
        buttons.add(progress);
        bottom.add(buttons, BorderLayout.CENTER);

        frame.add(form, BorderLayout.NORTH);
        frame.add(split, BorderLayout.CENTER);
        frame.add(bottom, BorderLayout.SOUTH);

        packButton.addActionListener(e -> startPack());
        openButton.addActionListener(e -> openOutput());

        sourceTimer.setRepeats(false);
        inputField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                sourceTimer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                sourceTimer.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                sourceTimer.restart();
            }
        });

        redirectSystemStreams();

        frame.setMinimumSize(new Dimension(1000, 620));
        frame.setSize(1080, 680);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        print("就绪。选好图片目录和输出目录后点「开始打包」，右侧会显示图集预览。");
    }

    private JLabel smallHint(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.PLAIN, label.getFont().getSize2D() - 2f));
        return label;
    }

    private int addPathRow(JPanel form, GridBagConstraints c, int row, String label, JTextField field, boolean isInput) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        panel.add(field);
        panel.add(Box.createHorizontalStrut(8));
        JButton browse = new JButton("浏览…");
        browse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            chooser.setDialogTitle("选择" + label);
            String current = field.getText().trim();
            if (!current.isEmpty()) {
                chooser.setCurrentDirectory(new File(current));
            }
            if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                File dir = chooser.getSelectedFile();
                field.setText(dir.getAbsolutePath());
                if (isInput) {
                    if (outputField.getText().trim().isEmpty()) {
                        outputField.setText(new File(dir.getParentFile(), dir.getName() + "-packed").getAbsolutePath());
                    }
                    preview.loadSource(dir);
                }
            }
        });
        panel.add(browse);
        return addRow(form, c, row, label, panel);
    }

    private int addRow(JPanel form, GridBagConstraints c, int row, String label, JComponent comp) {
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 1;
        c.weightx = 0;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        form.add(comp, c);
        return row + 1;
    }

    private void startPack() {
        Packer.Options o = new Packer.Options();
        o.inputDir = new File(inputField.getText().trim());
        o.outputDir = new File(outputField.getText().trim());
        String name = nameField.getText().trim();
        o.packName = name.isEmpty() ? "pack" : name;

        int width;
        int height;
        try {
            width = Integer.parseInt(maxWidthField.getText().trim().replace(",", ""));
            height = Integer.parseInt(maxHeightField.getText().trim().replace(",", ""));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(frame, "最大尺寸要填整数像素，例如 2048", "参数有误", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (width < 16 || height < 16 || width > 16384 || height > 16384) {
            JOptionPane.showMessageDialog(frame, "最大尺寸范围是 16–16384 像素", "参数有误", JOptionPane.WARNING_MESSAGE);
            return;
        }
        o.maxWidth = width;
        o.maxHeight = height;
        o.paddingX = (Integer) padX.getValue();
        o.paddingY = (Integer) padY.getValue();
        o.edgePadding = edgePadding.isSelected();
        o.rotation = rotation.isSelected();
        o.stripWhitespace = stripWhitespace.isSelected();
        o.combineSubdirectories = combineSubdirs.isSelected();
        o.powerOfTwo = powerOfTwo.isSelected();
        o.ignoreBlankImages = ignoreBlank.isSelected();
        o.format = formatBox.getSelectedIndex() == 1 ? "json" : "atlas";
        o.imageFormat = String.valueOf(imageBox.getSelectedItem());
        try {
            o.scale = Float.parseFloat(scaleField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(frame, "缩放要填数字，例如 1 或 0.5", "参数有误", JOptionPane.WARNING_MESSAGE);
            return;
        }

        packButton.setEnabled(false);
        progress.setIndeterminate(true);
        logArea.setText("");
        preview.clearAtlas();

        new SwingWorker<Void, Void>() {
            Exception error;

            @Override
            protected Void doInBackground() {
                try {
                    Packer.pack(o);
                } catch (Exception ex) {
                    error = ex;
                }
                return null;
            }

            @Override
            protected void done() {
                progress.setIndeterminate(false);
                packButton.setEnabled(true);
                if (error != null) {
                    print("失败：" + error.getMessage());
                    JOptionPane.showMessageDialog(frame,
                            String.valueOf(error.getMessage()), "打包失败", JOptionPane.ERROR_MESSAGE);
                } else {
                    print("打包成功。");
                    preview.loadAtlas(o.outputDir, o.packName);
                }
            }
        }.execute();
    }

    private void openOutput() {
        String path = outputField.getText().trim();
        if (path.isEmpty()) {
            return;
        }
        File dir = new File(path);
        if (!dir.isDirectory()) {
            JOptionPane.showMessageDialog(frame, "输出目录还不存在：" + path, "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir);
            }
        } catch (IOException ex) {
            print("无法打开目录：" + ex.getMessage());
        }
    }

    /** 图片目录输入框变化后刷新原图预览。 */
    private void refreshSourcePreview() {
        String path = inputField.getText().trim();
        if (path.isEmpty()) {
            preview.loadSource(null);
            return;
        }
        File dir = new File(path);
        if (dir.isDirectory()) {
            preview.loadSource(dir);
        }
    }

    private void redirectSystemStreams() {
        OutputStream out = new OutputStream() {
            // 必须按字节缓冲再整体按 UTF-8 解码，否则中文会被拆成单字节变成乱码
            private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

            @Override
            public void write(int b) {
                if (b == '\n') {
                    String text = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
                    buffer.reset();
                    SwingUtilities.invokeLater(() -> print(text.trim()));
                } else {
                    buffer.write(b);
                }
            }
        };
        PrintStream stream = new PrintStream(out, true, StandardCharsets.UTF_8);
        System.setOut(stream);
        System.setErr(stream);
    }

    private void print(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        logArea.append(text + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }
}
