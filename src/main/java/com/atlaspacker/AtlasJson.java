package com.atlaspacker;

import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 把 libGDX 新版文本图集（bounds / offsets 格式）转成常见的 JSON 图集格式。
 *
 * <p>frames[].frame 是图集内的像素矩形，rotated 为 true 时该矩形是旋转后占位，
 * spriteSourceSize / sourceSize 描述原图裁剪信息，和 TexturePacker 的 JSON(Array) 习惯一致。</p>
 */
public final class AtlasJson {

    private AtlasJson() {
    }

    private static final class Frame {
        String name;
        String page;
        int x, y, w, h;
        boolean rotated;
        boolean trimmed;
        int offX, offY, srcW, srcH;
    }

    private static final class Page {
        String image;
        int w, h;
        final List<Frame> frames = new ArrayList<>();
    }

    public static void fromAtlas(File atlasFile, File jsonFile) throws IOException {
        List<String> lines = Files.readAllLines(atlasFile.toPath(), StandardCharsets.UTF_8);
        List<Page> pages = new ArrayList<>();
        Page page = null;
        Frame frame = null;

        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            if (raw.trim().isEmpty()) {
                continue;
            }

            if (!raw.startsWith("\t")) {
                String header = raw.trim();
                String next = null;
                for (int j = i + 1; j < lines.size(); j++) {
                    if (!lines.get(j).trim().isEmpty()) {
                        next = lines.get(j);
                        break;
                    }
                }
                boolean isPage = next != null && next.trim().startsWith("size:");
                if (isPage || page == null) {
                    page = new Page();
                    page.image = header;
                    pages.add(page);
                    frame = null;
                } else {
                    frame = new Frame();
                    frame.name = header;
                    frame.page = page.image;
                    page.frames.add(frame);
                }
                continue;
            }

            String kv = raw.trim();
            int colon = kv.indexOf(':');
            if (colon < 0) {
                continue;
            }
            String key = kv.substring(0, colon).trim();
            String value = kv.substring(colon + 1).trim();

            if ("bounds".equals(key) && frame != null) {
                int[] v = ints(value);
                if (v.length >= 4) {
                    frame.x = v[0];
                    frame.y = v[1];
                    frame.w = v[2];
                    frame.h = v[3];
                }
            } else if ("offsets".equals(key) && frame != null) {
                int[] v = ints(value);
                if (v.length >= 4) {
                    frame.trimmed = true;
                    frame.offX = v[0];
                    frame.offY = v[1];
                    frame.srcW = v[2];
                    frame.srcH = v[3];
                }
            } else if ("rotate".equals(key) && frame != null) {
                frame.rotated = Boolean.parseBoolean(value);
            } else if ("size".equals(key) && page != null && frame == null) {
                int[] v = ints(value);
                if (v.length >= 2) {
                    page.w = v[0];
                    page.h = v[1];
                }
            }
        }

        if (pages.isEmpty()) {
            throw new IOException("图集内容为空，无法转换：" + atlasFile.getName());
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"frames\": [\n");
        boolean firstFrame = true;
        for (Page p : pages) {
            for (Frame f : p.frames) {
                if (!firstFrame) {
                    sb.append(",\n");
                }
                firstFrame = false;
                int srcW = f.srcW > 0 ? f.srcW : f.w;
                int srcH = f.srcH > 0 ? f.srcH : f.h;
                sb.append("    {\n");
                sb.append("      \"filename\": ").append(quote(f.name)).append(",\n");
                sb.append("      \"frame\": {\"x\": ").append(f.x).append(", \"y\": ").append(f.y)
                        .append(", \"w\": ").append(f.w).append(", \"h\": ").append(f.h).append("},\n");
                sb.append("      \"rotated\": ").append(f.rotated).append(",\n");
                sb.append("      \"trimmed\": ").append(f.trimmed).append(",\n");
                sb.append("      \"spriteSourceSize\": {\"x\": ").append(f.offX).append(", \"y\": ").append(f.offY)
                        .append(", \"w\": ").append(f.w).append(", \"h\": ").append(f.h).append("},\n");
                sb.append("      \"sourceSize\": {\"w\": ").append(srcW).append(", \"h\": ").append(srcH).append("},\n");
                sb.append("      \"page\": ").append(quote(p.image)).append("\n");
                sb.append("    }");
            }
        }
        sb.append("\n  ],\n  \"meta\": {\n");
        sb.append("    \"app\": \"AtlasPacker\",\n");
        sb.append("    \"version\": \"1.0\",\n");
        sb.append("    \"image\": ").append(quote(pages.get(0).image)).append(",\n");
        sb.append("    \"format\": \"RGBA8888\",\n");
        sb.append("    \"size\": {\"w\": ").append(pages.get(0).w).append(", \"h\": ").append(pages.get(0).h).append("},\n");
        sb.append("    \"scale\": \"1\"");
        if (pages.size() > 1) {
            sb.append(",\n    \"pages\": [\n");
            for (int i = 0; i < pages.size(); i++) {
                Page p = pages.get(i);
                sb.append("      {\"image\": ").append(quote(p.image))
                        .append(", \"w\": ").append(p.w).append(", \"h\": ").append(p.h).append("}");
                sb.append(i + 1 < pages.size() ? ",\n" : "\n");
            }
            sb.append("    ]");
        }
        sb.append("\n  }\n}\n");

        try (Writer w = new OutputStreamWriter(Files.newOutputStream(jsonFile.toPath()), StandardCharsets.UTF_8)) {
            w.write(sb.toString());
        }
    }

    private static int[] ints(String s) {
        String[] parts = s.split(",");
        int[] out = new int[parts.length];
        int n = 0;
        for (String p : parts) {
            String t = p.trim();
            if (t.isEmpty()) {
                continue;
            }
            try {
                out[n++] = Integer.parseInt(t);
            } catch (NumberFormatException ignored) {
                // 忽略非数字字段（例如 float 精度尾巴）
            }
        }
        int[] trimmed = new int[n];
        System.arraycopy(out, 0, trimmed, 0, n);
        return trimmed;
    }

    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.append('"').toString();
    }
}
