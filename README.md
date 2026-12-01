# AtlasPacker 图集打包器

一个开源的 Windows 图形化图集（sprite sheet）打包工具：把一堆单张图片打进一张或多张大图，同时输出图集描述文件，供游戏引擎 / Spine / 自研渲染读取。

- 排布算法用 **libGDX 官方 `gdx-tools` 的 TexturePacker**（MaxRects 装箱，Apache-2.0），不是自己手写的贪心
- 界面用 Java Swing，产物是**绿色便携版 exe**：解压即用，自带运行时，不用装 Java
- 完全离线，无授权校验、无联网、无广告

## 下载

到 [Releases](../../releases) 下载 `AtlasPacker-vYYYY.MM.DD_N-win64.zip`，解压后双击 `AtlasPacker/AtlasPacker.exe`。

## 用法

1. 「图片目录」选放散图的文件夹，「输出目录」选图集落地的地方（默认在图片目录旁自动生成 `xxx-packed`）
2. 设置最大尺寸（默认 2048×2048，**可以任意手填**，16–16384 之间随便输，不受微调步进限制）、内边距、图集格式
3. 点「开始打包」，左边日志打印结果，**右边立刻出图集预览**

图片超过最大尺寸会自动分页，生成 `pack.png`、`pack2.png`…（每个页面在图集文件里独立成段）。

预览区会把所有页面列在下拉框里，点着切换；画布上透明区域用方格底显示，图大了自动等比缩到窗口内，状态栏会写清页面名、像素尺寸和当前是第几页。

## 参数说明

| 参数 | 说明 |
|---|---|
| 图集名称 | 输出文件主名，默认 `pack` |
| 最大尺寸 宽/高 | 单页最大像素，任意填 16–16384（不是固定档位），超出自动分页 |
| 内边距 X/Y | 每个切片四周留的空像素，防止采样串色 |
| 缩放 | 整体导出缩放，`1` 原尺寸，`0.5` 出一半尺寸（适合做 @2x/@1x 两套） |
| 图集格式 | `libGDX .atlas` 文本，或 `JSON`（TexturePacker JSON Array 风格） |
| 图片格式 | `png`（推荐，带透明通道）或 `jpg` |
| 边缘留白 | 图集四周也留出内边距，避免贴边采样问题 |
| 允许旋转 | 允许切片旋转 90° 摆放，能塞得更紧，但引擎侧必须支持旋转标记 |
| 去除透明边 | 裁掉切片四周的全透明像素，靠 offsets 还原，能显著省图集空间 |
| 合并子目录 | 子目录里的图也一起打进同一图集 |
| 尺寸取 2 的幂 | 页面尺寸强制为 2 的幂，兼容只吃 POT 纹理的老设备 |
| 忽略全透明图 | 完全透明的图不参与打包 |

## 界面

- 顶部：目录、图集名、缩放、最大尺寸、内边距、格式、勾选项
- 左侧：运行日志
- 右侧：两个页签
  - **原图**：填入图片目录立刻列出目录里的图（文件名、张数、总大小），点任意一张看大图，不用等打包
  - **图集结果**：打包完成后列出所有页面，下拉切换

## 输出格式

**libGDX 文本图集**（默认）：

```
pack.png
	size: 1024,1024
	format: RGBA8888
	filter: Nearest,Nearest
	repeat: none
hero_idle_0
	bounds: 0,0,64,96
	offsets: 0,0,64,96
```

**JSON**（TexturePacker JSON Array 兼容）：

```json
{
  "frames": [
    {
      "filename": "hero_idle_0",
      "frame": {"x": 0, "y": 0, "w": 64, "h": 96},
      "rotated": false,
      "trimmed": false,
      "spriteSourceSize": {"x": 0, "y": 0, "w": 64, "h": 96},
      "sourceSize": {"w": 64, "h": 96},
      "page": "pack.png"
    }
  ],
  "meta": {"app": "AtlasPacker", "image": "pack.png", "size": {"w": 1024, "h": 1024}, "scale": "1"}
}
```

多页时 `meta.pages` 会列出全部页面，每帧的 `page` 字段标明所在页面。

## 自己编译

需要 JDK 17 + Gradle 8：

```bash
gradle shadowJar
java -jar build/libs/atlaspacker.jar
```

出 Windows 便携 exe（在 Windows 上跑）：

```bash
jpackage --type app-image --name AtlasPacker --app-version 1.0.0 \
  --input build/jpackage-in --main-jar atlaspacker.jar \
  --main-class com.atlaspacker.Main --dest dist
```

推送到 `main` 分支后，GitHub Actions 会自动按 `vYYYY.MM.DD_N` 规则发版（同日递增、跨日重置），产物是这个绿色包。

## 许可与致谢

- 本项目代码：MIT
- 打包算法：libGDX `gdx-tools`（Apache-2.0），见 <https://github.com/libgdx/libgdx>

本项目与 CodeAndWeb 的 TexturePacker 无任何关系，也不包含其任何代码或资源。
