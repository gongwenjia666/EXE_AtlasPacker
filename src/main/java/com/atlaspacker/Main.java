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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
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
    private final JSpinner maxWidth = new JSpinner(new SpinnerNumberModel(2048, 16, 16384, 16));
    private final JSpinner maxHeight = new JSpinner(new SpinnerNumberModel(2048, 16, 16384, 16));
    private final JSpinner padX = new JSpinner(new SpinnerNumberModel(2, 0, 64, 1));
    private final JSpinner padY = new JSpinner(new SpinnerNumberModel(2, 0, 64, 1));
    private final JComboBox<String> formatBox = new JComboBox<>(new String[]{"libGDX 图集 (.atlas)", "JSON 图集 (.json)"});
    private final JComboBox<String> imageBox = new JComboBox<>(new String[]{"png", "jpg"});
    private final JCheckBox edgePadding = new JCheckBox("边缘留白", true);
    private final JCheckBox rotation = new JCheckBox("允许旋转", false);
    private final JCheckBox stripWhitespace = new JCheckBox("去除透明边", false);
    private final JCheckBox combineSubdirs = new JCheckBox("合并子目录", false);
    private final JCheckBox powerOfTwo = new JCheckBox("尺寸取 2 的幂", false);
    private final JCheckBox ignoreBlank = new JCheckBox("忽略全透明图", true);
    private final JTextArea logArea = new JTextArea(10, 60);
    private final JProgressBar progress = new JProgressBar();
    private final JButton packButton = new JButton("开始打包");
    private final JButton openButton = new JButton("打开输出目录");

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
        namePanel.add(Box.createHorizontalGlue());
        row = addRow(form, c, row, "基本", namePanel);

        JPanel sizePanel = new JPanel();
        sizePanel.setLayout(new BoxLayout(sizePanel, BoxLayout.X_AXIS));
        sizePanel.add(new JLabel("宽"));
        sizePanel.add(Box.createHorizontalStrut(6));
        sizePanel.add(maxWidth);
        sizePanel.add(Box.createHorizontalStrut(14));
        sizePanel.add(new JLabel("高"));
        sizePanel.add(Box.createHorizontalStrut(6));
        sizePanel.add(maxHeight);
        sizePanel.add(Box.createHorizontalStrut(18));
        sizePanel.add(new JLabel("内边距 X"));
        sizePanel.add(Box.createHorizontalStrut(6));
        sizePanel.add(padX);
        sizePanel.add(Box.createHorizontalStrut(10));
        sizePanel.add(new JLabel("Y"));
        sizePanel.add(Box.createHorizontalStrut(6));
        sizePanel.add(padY);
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
        row = addRow(form, c, row, "选项", checks);

        JLabel hint = new JLabel("说明：把单张图片放进一个目录，输出到另一个目录。图集默认按 MaxRects 排布，超出最大尺寸会自动分页（pack.png / pack2.png…）。");
        hint.setFont(hint.getFont().deriveFont(Font.PLAIN, hint.getFont().getSize2D() - 1f));
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 2;
        form.add(hint, c);

        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("日志"));
        logScroll.setPreferredSize(new Dimension(720, 240));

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
        frame.add(logScroll, BorderLayout.CENTER);
        frame.add(bottom, BorderLayout.SOUTH);

        packButton.addActionListener(e -> startPack());
        openButton.addActionListener(e -> openOutput());

        redirectSystemStreams();

        frame.pack();
        frame.setMinimumSize(new Dimension(780, 560));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        print("就绪。选择图片目录和输出目录后点击「开始打包」。");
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
                if (isInput && outputField.getText().trim().isEmpty()) {
                    outputField.setText(new File(dir.getParentFile(), dir.getName() + "-packed").getAbsolutePath());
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
        o.maxWidth = (Integer) maxWidth.getValue();
        o.maxHeight = (Integer) maxHeight.getValue();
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

    private void redirectSystemStreams() {
        OutputStream out = new OutputStream() {
            private final StringBuilder buffer = new StringBuilder();

            @Override
            public void write(int b) {
                buffer.append((char) b);
                if (b == '\n') {
                    flushLine();
                }
            }

            private void flushLine() {
                String text = buffer.toString();
                buffer.setLength(0);
                SwingUtilities.invokeLater(() -> print(text.trim()));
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
