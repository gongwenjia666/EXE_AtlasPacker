package com.atlaspacker;

import com.badlogic.gdx.tools.texturepacker.TexturePacker;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * 打包引擎封装。
 *
 * <p>实际排布算法复用 libGDX 的 {@code gdx-tools} 里的 TexturePacker（MaxRects 装箱），
 * 这里只负责把界面选项翻译成它的 Settings，并在需要 JSON 时做一次格式转换。</p>
 */
public final class Packer {

    /** 界面上的全部可调项。 */
    public static final class Options {
        public File inputDir;
        public File outputDir;
        public String packName = "pack";

        public int maxWidth = 2048;
        public int maxHeight = 2048;
        public int paddingX = 2;
        public int paddingY = 2;
        public float scale = 1f;

        public boolean edgePadding = true;
        public boolean rotation = false;
        public boolean stripWhitespace = false;
        public boolean combineSubdirectories = false;
        public boolean powerOfTwo = false;
        public boolean ignoreBlankImages = true;
        public boolean debugLines = false;

        /** atlas=libGDX 文本图集；json=TexturePacker 风格 JSON。 */
        public String format = "atlas";
        /** png 或 jpg。 */
        public String imageFormat = "png";
        public float jpegQuality = 0.9f;
    }

    private Packer() {
    }

    /** 执行一次打包，返回生成的图集描述文件。 */
    public static List<File> pack(Options o) throws Exception {
        if (o.inputDir == null || !o.inputDir.isDirectory()) {
            throw new IllegalArgumentException("图片目录不存在：" + o.inputDir);
        }
        if (o.outputDir == null) {
            throw new IllegalArgumentException("请先选择输出目录");
        }
        if (!o.outputDir.isDirectory() && !o.outputDir.mkdirs()) {
            throw new IllegalArgumentException("无法创建输出目录：" + o.outputDir);
        }
        if (o.powerOfTwo && (!isPowerOfTwo(o.maxWidth) || !isPowerOfTwo(o.maxHeight))) {
            throw new IllegalArgumentException("勾选了「2 的幂」时，最大宽高必须是 2 的幂（如 512 / 1024 / 2048 / 4096）");
        }
        if (o.maxWidth < 16 || o.maxHeight < 16) {
            throw new IllegalArgumentException("最大宽高不能小于 16");
        }
        if (o.scale <= 0f) {
            throw new IllegalArgumentException("缩放必须是大于 0 的数字");
        }

        TexturePacker.Settings settings = new TexturePacker.Settings();
        settings.maxWidth = o.maxWidth;
        settings.maxHeight = o.maxHeight;
        settings.minWidth = 16;
        settings.minHeight = 16;
        settings.paddingX = o.paddingX;
        settings.paddingY = o.paddingY;
        settings.edgePadding = o.edgePadding;
        settings.rotation = o.rotation;
        settings.pot = o.powerOfTwo;
        settings.multipleOfFour = false;
        settings.stripWhitespaceX = o.stripWhitespace;
        settings.stripWhitespaceY = o.stripWhitespace;
        settings.combineSubdirectories = o.combineSubdirectories;
        settings.ignoreBlankImages = o.ignoreBlankImages;
        settings.square = false;
        settings.debug = o.debugLines;
        settings.outputFormat = o.imageFormat;
        settings.jpegQuality = o.jpegQuality;
        settings.prettyPrint = true;
        // 新版文本格式（bounds/offsets）更容易被转换器解析，这里固定用它
        settings.legacyOutput = false;
        // 不把文件名末尾的数字当动画帧序号剥掉：保留 hero_01 这样的完整名字，
        // 否则 hero_01/hero_02 会变成同名的 hero + index，转成 JSON 后会重名
        settings.useIndexes = false;
        settings.atlasExtension = ".atlas";
        settings.scale = new float[]{o.scale};
        settings.scaleSuffix = new String[]{""};

        String atlasName = o.packName + settings.atlasExtension;
        System.out.println("开始打包：" + o.inputDir.getAbsolutePath()
                + " → " + o.outputDir.getAbsolutePath() + " / " + atlasName);
        System.out.println("最大尺寸 " + o.maxWidth + "x" + o.maxHeight
                + "，内边距 " + o.paddingX + "/" + o.paddingY
                + "，缩放 " + o.scale
                + "，图集格式 " + o.format + "，图片格式 " + o.imageFormat);

        TexturePacker.process(settings, o.inputDir.getAbsolutePath(),
                o.outputDir.getAbsolutePath(), atlasName, null);

        File atlasFile = new File(o.outputDir, atlasName);
        List<File> produced = new ArrayList<>();
        if (!atlasFile.isFile()) {
            throw new IllegalStateException("打包结束但没有生成 " + atlasName + "，请检查图片目录里是否有 png/jpg");
        }

        if ("json".equals(o.format)) {
            File jsonFile = new File(o.outputDir, o.packName + ".json");
            AtlasJson.fromAtlas(atlasFile, jsonFile);
            produced.add(jsonFile);
            System.out.println("已转换 JSON：" + jsonFile.getName());
            Files.deleteIfExists(atlasFile.toPath());
        } else {
            produced.add(atlasFile);
        }

        for (File f : o.outputDir.listFiles()) {
            String n = f.getName().toLowerCase();
            if (n.endsWith(".png") || n.endsWith(".jpg")) {
                produced.add(f);
            }
        }
        System.out.println("完成，输出目录共 " + o.outputDir.listFiles().length + " 个文件");
        return produced;
    }

    static boolean isPowerOfTwo(int v) {
        return v > 0 && (v & (v - 1)) == 0;
    }

    /** 把某个文件复制进输出目录（预留给未来的多配置导出用）。 */
    static void copyInto(File src, File dir) throws Exception {
        Files.copy(src.toPath(), new File(dir, src.getName()).toPath(),
                StandardCopyOption.REPLACE_EXISTING);
    }
}
