# 捣乱的工具箱 · 圆润深蓝风 SVG UI 库

一套自绘的 SVG 界面素材库：参考 DeepSeek 界面“蓝白、大圆角、柔和、圆润”的气质，所有图形都是手写路径（圆头描边、圆角拐点），不使用 emoji，也不依赖第三方图标库。

## 目录结构

```
design/svg-kit/
├─ icons/            46 个 24×24 线性图标（stroke=currentColor，2px 圆头描边）
├─ badges/           4 个 96×96 成就徽章（蓝 / 青 / 金 / 未解锁灰）
├─ illustrations/    原创 Logo、空状态插画、放松小站插画、横幅装饰
├─ showcase.html     完整展示页（规范 / 组件 / 图标 / 徽章 / 插画）
├─ preview.png       展示页截图
└─ generate.mjs      生成脚本：node generate.mjs 可重新产出全部 SVG 与展示页
```

## 设计规范（Tokens）

| 项目 | 值 |
| --- | --- |
| 品牌蓝 | `#4D6BFE`（浅一档 `#6E86FF`，深一档 `#3B57E8`） |
| 蓝色容器 | `#EEF2FF` / `#E4EBFF` |
| 墨蓝文字 | `#1B1F2A` · 次要 `#5C6577` · 弱化 `#949CAE` |
| 页面底色 | `#F4F6FC` · 卡片面 `#F8FAFF` / 纯白 `#FFFFFF` |
| 描边 | `#E4E9F5` · 分割线 `#EDF0F7` |
| 辅助色 | 青 `#2CC5A8`（成长/放松）· 金 `#F6B24A`（成就）· 粉 `#F2708A`（点缀） |
| 图标栅格 | 24 × 24，描边 2px，`stroke-linecap="round"` `stroke-linejoin="round"` |
| 圆角 | 小 12 · 中 16 · 大 20 · 加大 24 · 卡片 28 · 胶囊 999px |
| 投影 | 柔和蓝调 `0 18px 46px rgba(77,107,254,.08)` |

## 图标清单（46）

- **导航与基础**：home、books、quiz、sprout、timer、sliders
- **学习与检验**：sparkles、camera、wave、mic、pen、book、stack、loop、note、checklist、search、lightbulb、target
- **成长与放松**：flame、crown、medal、sun、moon、star、leaf、bubble、heart、clock、cloud、palette、chart、calendar
- **操作与状态**：plus、close、check、check-circle、chevron-right、arrow-left、lock、trash、refresh、play、pause、download、transfer

## 用法

直接引用：

```html
<img src="icons/home.svg" width="24" height="24" alt="">
```

需要跟随文字颜色（浅色/深色主题自动切换）时内联 SVG，描边使用 `currentColor`：

```html
<svg viewBox="0 0 24 24" width="24" height="24" fill="none"
     stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
  <path d="M3.4 11.2 12 3.6l8.6 7.6"/>
  ...
</svg>
```

移植到 Jetpack Compose 时，把每条 `path` 的 `d` 用小写化指令直接写进 `ImageVector.Builder` / `PathData {}` 即可，颜色由 `Icon(tint = ...)` 统一控制。徽章和插画是成品彩色 SVG，可直接作为图片资源使用。

## 预览

用浏览器打开 `showcase.html`，或直接看 `preview.png`。
