// 生成「捣乱的工具箱 · 圆润深蓝风」SVG UI 库
// 用法：node generate.mjs
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = dirname(fileURLToPath(import.meta.url));
const ICON_DIR = join(ROOT, 'icons');
const BADGE_DIR = join(ROOT, 'badges');
const ILLUS_DIR = join(ROOT, 'illustrations');
for (const d of [ICON_DIR, BADGE_DIR, ILLUS_DIR]) mkdirSync(d, { recursive: true });

const ICONS = [
  // ---------- 导航与基础 ----------
  { name: 'home', label: '首页', group: '导航与基础', body: `
    <path d="M3.4 11.2 12 3.6l8.6 7.6"/>
    <path d="M5.6 9.6v8.6A2.2 2.2 0 0 0 7.8 20.4h8.4a2.2 2.2 0 0 0 2.2-2.2V9.6"/>
    <path d="M9.8 20.4v-4.3a2.2 2.2 0 0 1 4.4 0v4.3"/>` },
  { name: 'books', label: '词库', group: '导航与基础', body: `
    <path d="M6.4 3.8h9.2A2.2 2.2 0 0 1 17.8 6v12.2a2.2 2.2 0 0 1-2.2 2.2H6.4a2.2 2.2 0 0 1-2.2-2.2V6a2.2 2.2 0 0 1 2.2-2.2Z"/>
    <path d="M8.6 3.8v16.6"/>
    <path d="M11.6 8.6h3.4M11.6 12.2h2.2"/>` },
  { name: 'quiz', label: '检验', group: '导航与基础', body: `
    <rect x="3.6" y="3.6" width="16.8" height="16.8" rx="5.4"/>
    <path d="m8.2 12.3 2.7 2.7 4.9-5.6"/>` },
  { name: 'sprout', label: '成长', group: '导航与基础', body: `
    <path d="M12 21v-9.4"/>
    <path d="M12 14.4c-4.4 0-7.2-2.4-7-6.8 4.4-.2 7 2.2 7 6.8Z"/>
    <path d="M12 12c0-4 2.6-6.4 6.8-6.4.2 4.2-2.4 6.6-6.8 6.4Z"/>` },
  { name: 'timer', label: '专注', group: '导航与基础', body: `
    <circle cx="12" cy="13.4" r="7.2"/>
    <path d="M9.8 3h4.4M12 3v2.8"/>
    <path d="M12 13.4V9.8"/>
    <path d="m12 13.4 2.8 1.7"/>` },
  { name: 'sliders', label: '设置', group: '导航与基础', body: `
    <path d="M4 6.4h4.4M12.8 6.4h7.2"/>
    <circle cx="10.6" cy="6.4" r="2.2"/>
    <path d="M4 12h9.4M17.6 12h2.4"/>
    <circle cx="15.6" cy="12" r="2.2"/>
    <path d="M4 17.6h2.4M11 17.6h9"/>
    <circle cx="8.7" cy="17.6" r="2.2"/>` },

  // ---------- 学习与检验 ----------
  { name: 'sparkles', label: 'AI 星光', group: '学习与检验', body: `
    <path fill="currentColor" stroke="none" d="M11.2 3.2c.8 5 3.4 7.6 8.4 8.4-5 .8-7.6 3.4-8.4 8.4-.8-5-3.4-7.6-8.4-8.4 5-.8 7.6-3.4 8.4-8.4Z"/>
    <path fill="currentColor" stroke="none" d="M18.6 2.6c.3 1.8 1 2.5 2.8 2.8-1.8.3-2.5 1-2.8 2.8-.3-1.8-1-2.5-2.8-2.8 1.8-.3 2.5-1 2.8-2.8Z"/>` },
  { name: 'camera', label: '拍照识别', group: '学习与检验', body: `
    <path d="M6.4 6.8h2.2l1.2-2.2h4.4l1.2 2.2h2.2A2.6 2.6 0 0 1 20.2 9.4v7.8a2.6 2.6 0 0 1-2.6 2.6H6.4a2.6 2.6 0 0 1-2.6-2.6V9.4a2.6 2.6 0 0 1 2.6-2.6Z"/>
    <circle cx="12" cy="13.2" r="3.4"/>` },
  { name: 'wave', label: '朗读 / 听写', group: '学习与检验', body: `
    <path d="M4 10.4v3.2M8 7.4v9.2M12 4.4v15.2M16 7.6v8.8M20 10.4v3.2"/>` },
  { name: 'mic', label: '语音输入', group: '学习与检验', body: `
    <rect x="9" y="3.4" width="6" height="10.6" rx="3"/>
    <path d="M5.6 11.4a6.4 6.4 0 0 0 12.8 0M12 17.8v2.8M8.8 20.6h6.4"/>` },
  { name: 'pen', label: '听写 / 书写', group: '学习与检验', body: `
    <path d="M4.4 19.6 5.2 15.4 15.6 5a2.6 2.6 0 0 1 3.7 3.7L8.9 19.1 4.4 19.6Z"/>
    <path d="m13.8 6.8 3.6 3.6"/>` },
  { name: 'book', label: '课本 / 背诵', group: '学习与检验', body: `
    <path d="M12 6.8c-1.8-1.6-4.6-2.4-7.6-2.2v13.6c3-.2 5.8.6 7.6 2.2 1.8-1.6 4.6-2.4 7.6-2.2V4.6c-3-.2-5.8.6-7.6 2.2Z"/>
    <path d="M12 6.8v13.6"/>` },
  { name: 'stack', label: '词条堆叠', group: '学习与检验', body: `
    <path d="M12 3.6 20.2 8 12 12.4 3.8 8 12 3.6Z"/>
    <path d="M4.4 12.2 12 16.2l7.6-4"/>
    <path d="M4.4 16.2 12 20.2l7.6-4"/>` },
  { name: 'loop', label: '间隔复习', group: '学习与检验', body: `
    <path d="M17 2.8 20.2 6 17 9.2"/>
    <path d="M4 11.4V9.6A3.6 3.6 0 0 1 7.6 6h12.2"/>
    <path d="M7 21.2 3.8 18 7 14.8"/>
    <path d="M20 12.6v1.8A3.6 3.6 0 0 1 16.4 18H4.2"/>` },
  { name: 'note', label: '小纸条 / 报告', group: '学习与检验', body: `
    <path d="M6.2 3.6h8.8l5 5V18a2.4 2.4 0 0 1-2.4 2.4H6.2A2.4 2.4 0 0 1 3.8 18V6a2.4 2.4 0 0 1 2.4-2.4Z"/>
    <path d="M14.8 3.8v4.6h4.8"/>
    <path d="M8 12.6h8M8 16.2h4.8"/>` },
  { name: 'checklist', label: '待办清单', group: '学习与检验', body: `
    <path d="M9.6 6.4h10.2M9.6 12h10.2M9.6 17.6h10.2"/>
    <path d="m3.6 6.2 1.5 1.5L7.4 5"/>
    <path d="m3.6 11.8 1.5 1.5 2.3-2.7"/>
    <path d="m3.6 17.4 1.5 1.5 2.3-2.7"/>` },
  { name: 'search', label: '搜索', group: '学习与检验', body: `
    <circle cx="11" cy="11" r="6.6"/>
    <path d="m16 16 4.2 4.2"/>` },
  { name: 'lightbulb', label: '灵感', group: '学习与检验', body: `
    <path d="M9.2 18h5.6M10 21h4"/>
    <path d="M8.4 14.6a6.2 6.2 0 1 1 7.2 0c-.8.6-1.2 1.3-1.2 2.2v1.2H9.6v-1.2c0-.9-.4-1.6-1.2-2.2Z"/>` },
  { name: 'target', label: '目标', group: '学习与检验', body: `
    <circle cx="12" cy="12" r="8.4"/>
    <circle cx="12" cy="12" r="4.6"/>
    <circle cx="12" cy="12" r="1.1" fill="currentColor" stroke="none"/>` },

  // ---------- 成长与放松 ----------
  { name: 'flame', label: '连续打卡', group: '成长与放松', body: `
    <path fill="currentColor" stroke="none" d="M12.4 2.6c.4 3.6 4.6 6 4.6 11.2 0 3.6-2.2 6.6-5 6.6s-5-3-5-6.6c0-2.2 1.2-3.8 2.4-5.4.3 1.8 1.1 2.7 2 2.9-.2-3.1.2-6.1 1-8.7Z"/>` },
  { name: 'crown', label: '七日坚持', group: '成长与放松', body: `
    <path d="M4.2 17.8 2.9 8.7c-.1-.8.8-1.3 1.4-.8l3.8 3c.5.4 1.2.3 1.6-.2l2-3.4c.4-.7 1.6-.7 2 0l2 3.4c.4.5 1.1.6 1.6.2l3.8-3c.6-.5 1.5 0 1.4.8l-1.3 9.1c-.1.7-.7 1.2-1.4 1.2H5.6c-.7 0-1.3-.5-1.4-1.2Z"/>
    <path d="M6.4 21.4h11.2"/>` },
  { name: 'medal', label: '成就徽章', group: '成长与放松', body: `
    <path d="M8.4 13.8 6.8 21l5.2-2.4L17.2 21l-1.6-7.2"/>
    <circle cx="12" cy="9" r="5.6"/>
    <path d="m9.8 9 1.6 1.6L14.4 7.4"/>` },
  { name: 'sun', label: '白天', group: '成长与放松', body: `
    <circle cx="12" cy="12" r="4.2"/>
    <path d="M12 2.8v2.4M12 18.8v2.4M2.8 12h2.4M18.8 12h2.4M5.5 5.5l1.7 1.7M16.8 16.8l1.7 1.7M5.5 18.5l1.7-1.7M16.8 7.2l1.7-1.7"/>` },
  { name: 'moon', label: '黑夜', group: '成长与放松', body: `
    <path fill="currentColor" stroke="none" d="M20.4 14.4c-1.2.6-2.6 1-4.1 1-4.1 0-7.4-3.3-7.4-7.4 0-1.5.4-2.9 1.1-4.1-3.8 1.3-6.5 5-6.5 9.3 0 4.2 3.3 7.4 7.5 7.4 4.2 0 7.7-2.6 9.4-6.2Z"/>` },
  { name: 'star', label: '收藏 / 星标', group: '成长与放松', body: `
    <path fill="currentColor" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" d="M12 3.8 14.4 8.9 20 9.7 15.9 13.6 17 19.2 12 16.4 7 19.2 8.1 13.6 4 9.7 9.6 8.9 12 3.8Z"/>` },
  { name: 'leaf', label: '放松呼吸', group: '成长与放松', body: `
    <path d="M5 19c-.4-6.2 3.4-12.6 14.4-14.4.4 10.2-4.8 14.8-14.4 14.4Z"/>
    <path d="M5 19l9-9"/>` },
  { name: 'bubble', label: '解压泡泡', group: '成长与放松', body: `
    <circle cx="10" cy="10.4" r="6.4"/>
    <circle cx="17.5" cy="17.2" r="2.8"/>
    <circle cx="8" cy="8.2" r="1" fill="currentColor" stroke="none"/>` },
  { name: 'heart', label: '喜欢', group: '成长与放松', body: `
    <path d="M12 20.4 4.9 13.2a4.7 4.7 0 0 1 6.6-6.7l.5.5.5-.5a4.7 4.7 0 0 1 6.6 6.7L12 20.4Z"/>` },
  { name: 'clock', label: '时间', group: '成长与放松', body: `
    <circle cx="12" cy="12" r="8.4"/>
    <path d="M12 7.6V12l3 1.8"/>` },
  { name: 'cloud', label: '云端', group: '成长与放松', body: `
    <path d="M7.4 18.4h9.2a4.1 4.1 0 0 0 .8-8.1 5.5 5.5 0 0 0-10.6 1.3 3.5 3.5 0 0 0 .6 6.8Z"/>` },
  { name: 'palette', label: '主题风格', group: '成长与放松', body: `
    <path d="M12 3.2C7.1 3.2 3.2 7 3.2 11.9c0 4.9 3.9 8.9 8.8 8.9 1.4 0 2.2-.9 2.2-2 0-.6-.2-1.1-.5-1.5-.3-.5 0-1.3.8-1.3h2c2.3 0 4.3-2 4.3-4.4 0-4.7-3.9-8.4-8.8-8.4Z"/>
    <circle cx="7.8" cy="11.6" r="1.05" fill="currentColor" stroke="none"/>
    <circle cx="10" cy="8" r="1.05" fill="currentColor" stroke="none"/>
    <circle cx="13.8" cy="7.8" r="1.05" fill="currentColor" stroke="none"/>
    <circle cx="16.8" cy="10.4" r="1.05" fill="currentColor" stroke="none"/>` },
  { name: 'chart', label: '用量统计', group: '成长与放松', body: `
    <path d="M4 20h16"/>
    <path d="M7 16.2v-5.4M12 16.2V5.6M17 16.2V8.8"/>` },
  { name: 'calendar', label: '打卡日历', group: '成长与放松', body: `
    <rect x="3.4" y="5.4" width="17.2" height="15" rx="4"/>
    <path d="M3.6 10.2h16.8M8.2 3.2v3.8M15.8 3.2v3.8"/>` },

  // ---------- 操作与状态 ----------
  { name: 'plus', label: '添加', group: '操作与状态', body: `
    <path d="M12 5v14M5 12h14"/>` },
  { name: 'close', label: '关闭', group: '操作与状态', body: `
    <path d="m6.2 6.2 11.6 11.6M17.8 6.2 6.2 17.8"/>` },
  { name: 'check', label: '对勾', group: '操作与状态', body: `
    <path d="m5 12.6 4.7 4.7L19 7.6"/>` },
  { name: 'check-circle', label: '完成', group: '操作与状态', body: `
    <circle cx="12" cy="12" r="8.6"/>
    <path d="m8 12.4 2.9 2.8 5.1-5.8"/>` },
  { name: 'chevron-right', label: '进入', group: '操作与状态', body: `
    <path d="m9.4 5.6 6.4 6.4-6.4 6.4"/>` },
  { name: 'arrow-left', label: '返回', group: '操作与状态', body: `
    <path d="M19 12H5M11.2 5.8 5 12l6.2 6.2"/>` },
  { name: 'lock', label: '未解锁', group: '操作与状态', body: `
    <rect x="5.4" y="10.6" width="13.2" height="9.2" rx="3"/>
    <path d="M8.2 10.6V8.2a3.8 3.8 0 0 1 7.6 0v2.4"/>
    <path d="M12 14.4v1.8"/>` },
  { name: 'trash', label: '删除', group: '操作与状态', body: `
    <path d="M4.6 6.8h14.8M9.4 6.6V5.2a1.8 1.8 0 0 1 1.8-1.8h1.6a1.8 1.8 0 0 1 1.8 1.8v1.4"/>
    <path d="M6.6 6.8 7.4 18.6a2 2 0 0 0 2 1.8h5.2a2 2 0 0 0 2-1.8l.8-11.8"/>
    <path d="M10.2 10.6v5.6M13.8 10.6v5.6"/>` },
  { name: 'refresh', label: '刷新', group: '操作与状态', body: `
    <path d="M4.6 12a7.4 7.4 0 0 1 12.6-5.3L20 9.5"/>
    <path d="M20 4.6v4.9h-4.9"/>
    <path d="M19.4 12a7.4 7.4 0 0 1-12.6 5.3L4 14.5"/>
    <path d="M4 19.4v-4.9h4.9"/>` },
  { name: 'play', label: '开始', group: '操作与状态', body: `
    <path fill="currentColor" stroke="currentColor" stroke-width="1.4" stroke-linejoin="round" d="M8.4 5.8c0-1.1 1.2-1.8 2.1-1.2l9 6.2c.8.6.8 1.8 0 2.4l-9 6.2c-.9.6-2.1-.1-2.1-1.2V5.8Z"/>` },
  { name: 'pause', label: '暂停', group: '操作与状态', body: `
    <rect x="6.8" y="4.8" width="3.8" height="14.4" rx="1.9" fill="currentColor" stroke="none"/>
    <rect x="13.4" y="4.8" width="3.8" height="14.4" rx="1.9" fill="currentColor" stroke="none"/>` },
  { name: 'download', label: '下载', group: '操作与状态', body: `
    <path d="M12 4.2v10.6M7.6 10.6 12 15l4.4-4.4"/>
    <path d="M4.6 19.6h14.8"/>` },
  { name: 'transfer', label: '导出导入', group: '操作与状态', body: `
    <path d="M7 4.4 3.8 7.6 7 10.8"/>
    <path d="M3.8 7.6h12.4a3.4 3.4 0 0 1 3.4 3.4v1.4"/>
    <path d="M17 19.6l3.2-3.2L17 13.2"/>
    <path d="M20.2 16.4H7.8a3.4 3.4 0 0 1-3.4-3.4v-1.4"/>` },
];

const ICON_ATTRS = 'xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"';

function iconBody(name) {
  const icon = ICONS.find((i) => i.name === name);
  if (!icon) throw new Error('unknown icon ' + name);
  return icon.body;
}
function inlineIcon(name, size = 20, cls = '') {
  return `<svg class="${cls}" xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${iconBody(name)}</svg>`;
}

// ---------- 写出单文件图标 ----------
for (const icon of ICONS) {
  const svg = `<svg ${ICON_ATTRS}>\n${icon.body.trim()}\n</svg>\n`;
  writeFileSync(join(ICON_DIR, `${icon.name}.svg`), svg, 'utf8');
}

// ---------- 徽章 ----------
function badgeSvg({ id, icon, stops, locked = false }) {
  const glyphColor = locked ? '#7B8396' : '#FFFFFF';
  const body = iconBody(icon).replaceAll('currentColor', glyphColor);
  if (locked) {
    return `<svg xmlns="http://www.w3.org/2000/svg" width="96" height="96" viewBox="0 0 96 96" fill="none">
  <defs>
    <linearGradient id="bg-${id}" x1="14" y1="10" x2="82" y2="88" gradientUnits="userSpaceOnUse">
      <stop stop-color="#EDF1FA"/><stop offset="1" stop-color="#D5DDED"/>
    </linearGradient>
  </defs>
  <circle cx="48" cy="48" r="40" fill="url(#bg-${id})"/>
  <circle cx="48" cy="48" r="33" stroke="#FFFFFF" stroke-opacity=".7" stroke-width="2.4"/>
  <circle cx="48" cy="48" r="24" fill="#FFFFFF" fill-opacity=".35"/>
  <g transform="translate(27 27) scale(1.75)" fill="none" stroke="${glyphColor}" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
${body}
  </g>
</svg>
`;
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" width="96" height="96" viewBox="0 0 96 96" fill="none">
  <defs>
    <linearGradient id="bg-${id}" x1="12" y1="8" x2="84" y2="88" gradientUnits="userSpaceOnUse">
      <stop stop-color="${stops[0]}"/><stop offset="1" stop-color="${stops[1]}"/>
    </linearGradient>
    <radialGradient id="hl-${id}" cx="0" cy="0" r="1" gradientUnits="userSpaceOnUse" gradientTransform="translate(32 26) rotate(48) scale(34)">
      <stop stop-color="#FFFFFF" stop-opacity=".36"/><stop offset="1" stop-color="#FFFFFF" stop-opacity="0"/>
    </radialGradient>
  </defs>
  <circle cx="48" cy="48" r="40" fill="url(#bg-${id})"/>
  <circle cx="48" cy="48" r="40" fill="url(#hl-${id})"/>
  <circle cx="48" cy="48" r="33" stroke="#FFFFFF" stroke-opacity=".34" stroke-width="2.4"/>
  <circle cx="48" cy="48" r="24" fill="#FFFFFF" fill-opacity=".14"/>
  <g transform="translate(27 27) scale(1.75)" fill="none" stroke="#FFFFFF" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
${body}
  </g>
</svg>
`;
}

const BADGES = [
  { file: 'badge-medal.svg', label: '全对时刻 · 蓝', opts: { id: 'medal', icon: 'medal', stops: ['#6E86FF', '#3D5BF0'] } },
  { file: 'badge-flame.svg', label: '三日之约 · 青', opts: { id: 'flame', icon: 'flame', stops: ['#3ED9BC', '#0FA88B'] } },
  { file: 'badge-crown.svg', label: '七日坚持 · 金', opts: { id: 'crown', icon: 'crown', stops: ['#FBC15E', '#EE7F2B'] } },
  { file: 'badge-locked.svg', label: '未解锁 · 灰', opts: { id: 'locked', icon: 'lock', locked: true } },
];
for (const b of BADGES) writeFileSync(join(BADGE_DIR, b.file), badgeSvg(b.opts), 'utf8');

// ---------- 插画与标志 ----------
const ILLUSTRATIONS = {
  'logo-mark.svg': `<svg xmlns="http://www.w3.org/2000/svg" width="96" height="96" viewBox="0 0 96 96" fill="none">
  <defs>
    <linearGradient id="logo-g" x1="8" y1="6" x2="88" y2="92" gradientUnits="userSpaceOnUse">
      <stop stop-color="#6E86FF"/><stop offset="1" stop-color="#3D5BF0"/>
    </linearGradient>
    <radialGradient id="logo-hl" cx="0" cy="0" r="1" gradientUnits="userSpaceOnUse" gradientTransform="translate(30 22) rotate(46) scale(52)">
      <stop stop-color="#FFFFFF" stop-opacity=".34"/><stop offset="1" stop-color="#FFFFFF" stop-opacity="0"/>
    </radialGradient>
  </defs>
  <rect x="6" y="6" width="84" height="84" rx="26" fill="url(#logo-g)"/>
  <rect x="6" y="6" width="84" height="84" rx="26" fill="url(#logo-hl)"/>
  <path d="M44 18c3.2 18 12 26.8 30 30-18 3.2-26.8 12-30 30-3.2-18-12-26.8-30-30 18-3.2 26.8-12 30-30Z" fill="#FFFFFF"/>
  <path d="M71 59c1.2 6 4.2 9 10.2 10.2-6 1.2-9 4.2-10.2 10.2-1.2-6-4.2-9-10.2-10.2 6-1.2 9-4.2 10.2-10.2Z" fill="#FFFFFF" fill-opacity=".9"/>
</svg>
`,
  'empty-books.svg': `<svg xmlns="http://www.w3.org/2000/svg" width="320" height="200" viewBox="0 0 320 200" fill="none">
  <ellipse cx="160" cy="108" rx="118" ry="74" fill="#EEF2FF"/>
  <ellipse cx="240" cy="148" rx="46" ry="22" fill="#E0E8FF"/>
  <circle cx="70" cy="52" r="15" fill="#DCE6FF"/>
  <circle cx="272" cy="62" r="7" fill="#2CC5A8" fill-opacity=".55"/>
  <circle cx="48" cy="130" r="5" fill="#4D6BFE" fill-opacity=".35"/>
  <g transform="rotate(-8 164 110)">
    <rect x="110" y="56" width="112" height="112" rx="24" fill="#C9D6FF"/>
  </g>
  <rect x="102" y="48" width="112" height="112" rx="24" fill="#FFFFFF" stroke="#4D6BFE" stroke-width="3"/>
  <path d="M126 48v112" stroke="#DCE4FF" stroke-width="3" stroke-linecap="round"/>
  <rect x="140" y="76" width="52" height="11" rx="5.5" fill="#4D6BFE"/>
  <rect x="140" y="98" width="36" height="8" rx="4" fill="#C9D6FF"/>
  <rect x="140" y="116" width="46" height="8" rx="4" fill="#E1E8FF"/>
  <rect x="140" y="134" width="28" height="8" rx="4" fill="#E1E8FF"/>
  <path d="M244 62c1.6 8 5.6 12 13.6 13.6-8 1.6-12 5.6-13.6 13.6-1.6-8-5.6-12-13.6-13.6 8-1.6 12-5.6 13.6-13.6Z" fill="#4D6BFE"/>
  <path d="M74 90c1 5 3.4 7.4 8.4 8.4-5 1-7.4 3.4-8.4 8.4-1-5-3.4-7.4-8.4-8.4 5-1 7.4-3.4 8.4-8.4Z" fill="#2CC5A8"/>
</svg>
`,
  'empty-memory.svg': `<svg xmlns="http://www.w3.org/2000/svg" width="320" height="200" viewBox="0 0 320 200" fill="none">
  <ellipse cx="160" cy="106" rx="116" ry="72" fill="#EEF2FF"/>
  <circle cx="66" cy="58" r="12" fill="#DCE6FF"/>
  <circle cx="262" cy="142" r="9" fill="#2CC5A8" fill-opacity=".45"/>
  <rect x="96" y="42" width="124" height="120" rx="26" fill="#FFFFFF" stroke="#4D6BFE" stroke-width="3"/>
  <path d="M184 44v26a10 10 0 0 0 10 10h26" fill="#E9EEFF" stroke="#4D6BFE" stroke-width="3" stroke-linejoin="round"/>
  <rect x="120" y="94" width="62" height="10" rx="5" fill="#4D6BFE"/>
  <rect x="120" y="114" width="78" height="8" rx="4" fill="#DCE4FF"/>
  <rect x="120" y="132" width="48" height="8" rx="4" fill="#E4EBFF"/>
  <path d="M242 48c1.5 7.5 5.2 11.2 12.7 12.7-7.5 1.5-11.2 5.2-12.7 12.7-1.5-7.5-5.2-11.2-12.7-12.7 7.5-1.5 11.2-5.2 12.7-12.7Z" fill="#F6B24A"/>
  <path d="M74 112c1.1 5.6 3.9 8.4 9.5 9.5-5.6 1.1-8.4 3.9-9.5 9.5-1.1-5.6-3.9-8.4-9.5-9.5 5.6-1.1 8.4-3.9 9.5-9.5Z" fill="#4D6BFE"/>
</svg>
`,
  'relax-breath.svg': `<svg xmlns="http://www.w3.org/2000/svg" width="320" height="200" viewBox="0 0 320 200" fill="none">
  <defs>
    <linearGradient id="breath-g" x1="112" y1="60" x2="204" y2="156" gradientUnits="userSpaceOnUse">
      <stop stop-color="#6E86FF"/><stop offset="1" stop-color="#2CC5A8"/>
    </linearGradient>
  </defs>
  <circle cx="160" cy="102" r="82" fill="#EEF2FF"/>
  <circle cx="160" cy="102" r="66" fill="#DCE6FF"/>
  <circle cx="160" cy="102" r="50" fill="url(#breath-g)"/>
  <circle cx="160" cy="102" r="41" stroke="#FFFFFF" stroke-opacity=".5" stroke-width="2.5"/>
  <ellipse cx="142" cy="84" rx="16" ry="10" fill="#FFFFFF" fill-opacity=".28" transform="rotate(-28 142 84)"/>
  <circle cx="54" cy="64" r="6" fill="#4D6BFE" fill-opacity=".4"/>
  <circle cx="274" cy="140" r="8" fill="#2CC5A8" fill-opacity=".4"/>
  <circle cx="268" cy="56" r="4" fill="#F6B24A" fill-opacity=".7"/>
  <path d="M52 128c8-20 26-20 34 0" stroke="#4D6BFE" stroke-width="4" stroke-linecap="round" stroke-opacity=".45"/>
  <path d="M234 128c8-20 26-20 34 0" stroke="#2CC5A8" stroke-width="4" stroke-linecap="round" stroke-opacity=".45"/>
  <text x="160" y="108" text-anchor="middle" font-family="'PingFang SC','Microsoft YaHei',sans-serif" font-size="15" font-weight="600" fill="#FFFFFF">吸气 4s</text>
</svg>
`,
  'relax-bubbles.svg': `<svg xmlns="http://www.w3.org/2000/svg" width="320" height="200" viewBox="0 0 320 200" fill="none">
  <ellipse cx="160" cy="104" rx="124" ry="74" fill="#EEF2FF"/>
  <g>
    <circle cx="84" cy="70" r="19" fill="#FFFFFF" stroke="#4D6BFE" stroke-width="3"/>
    <circle cx="76" cy="63" r="4" fill="#C9D6FF"/>
    <circle cx="134" cy="70" r="19" fill="#FFFFFF" stroke="#4D6BFE" stroke-width="3"/>
    <circle cx="126" cy="63" r="4" fill="#C9D6FF"/>
    <circle cx="184" cy="70" r="19" fill="#DCE6FF" stroke="#C9D6FF" stroke-width="3"/>
    <circle cx="234" cy="70" r="19" fill="#FFFFFF" stroke="#4D6BFE" stroke-width="3"/>
    <circle cx="226" cy="63" r="4" fill="#C9D6FF"/>
    <circle cx="84" cy="118" r="19" fill="#FFFFFF" stroke="#4D6BFE" stroke-width="3"/>
    <circle cx="76" cy="111" r="4" fill="#C9D6FF"/>
    <circle cx="134" cy="118" r="19" fill="#FFFFFF" stroke="#4D6BFE" stroke-width="3"/>
    <circle cx="126" cy="111" r="4" fill="#C9D6FF"/>
    <circle cx="184" cy="118" r="19" fill="#FFFFFF" stroke="#2CC5A8" stroke-width="3"/>
    <circle cx="176" cy="111" r="4" fill="#C7F2E9"/>
    <circle cx="234" cy="118" r="19" fill="#DCE6FF" stroke="#C9D6FF" stroke-width="3"/>
    <circle cx="84" cy="160" r="8" stroke="#4D6BFE" stroke-width="3" stroke-opacity=".45"/>
    <circle cx="134" cy="160" r="19" fill="#FFFFFF" stroke="#4D6BFE" stroke-width="3"/>
    <circle cx="126" cy="153" r="4" fill="#C9D6FF"/>
    <circle cx="184" cy="160" r="8" stroke="#4D6BFE" stroke-width="3" stroke-opacity=".45"/>
    <circle cx="234" cy="160" r="19" fill="#FFFFFF" stroke="#4D6BFE" stroke-width="3"/>
    <circle cx="226" cy="153" r="4" fill="#C9D6FF"/>
  </g>
  <path d="M286 62c1.3 6.5 4.5 9.7 11 11-6.5 1.3-9.7 4.5-11 11-1.3-6.5-4.5-9.7-11-11 6.5-1.3 9.7-4.5 11-11Z" fill="#F6B24A"/>
</svg>
`,
  'banner-waves.svg': `<svg xmlns="http://www.w3.org/2000/svg" width="640" height="220" viewBox="0 0 640 220" fill="none" preserveAspectRatio="none">
  <defs>
    <linearGradient id="wave-g" x1="40" y1="0" x2="600" y2="220" gradientUnits="userSpaceOnUse">
      <stop stop-color="#4D6BFE"/><stop offset="1" stop-color="#7B93FF"/>
    </linearGradient>
  </defs>
  <rect width="640" height="220" rx="32" fill="url(#wave-g)"/>
  <circle cx="560" cy="24" r="110" fill="#FFFFFF" fill-opacity=".10"/>
  <circle cx="610" cy="200" r="76" fill="#FFFFFF" fill-opacity=".08"/>
  <path d="M0 168c58-34 118-34 176-6s116 30 176 2 118-38 176-12 84 26 112 18v50H0Z" fill="#FFFFFF" fill-opacity=".10"/>
  <path d="M0 186c64-26 122-22 178 2s112 26 170 4 118-30 172-10 88 20 120 12v26H0Z" fill="#FFFFFF" fill-opacity=".12"/>
  <path d="M86 62c2 10 7 15 17 17-10 2-15 7-17 17-2-10-7-15-17-17 10-2 15-7 17-17Z" fill="#FFFFFF" fill-opacity=".85"/>
  <circle cx="522" cy="74" r="6" fill="#FFFFFF" fill-opacity=".5"/>
  <circle cx="488" cy="52" r="3" fill="#FFFFFF" fill-opacity=".6"/>
</svg>
`,
};
for (const [file, svg] of Object.entries(ILLUSTRATIONS)) {
  writeFileSync(join(ILLUS_DIR, file), svg, 'utf8');
}

// ---------- showcase.html ----------
const groups = [...new Set(ICONS.map((i) => i.group))];
const iconCards = (list) =>
  list
    .map(
      (i) => `<div class="icon-card">
        <div class="icon-tile">${inlineIcon(i.name, 26)}</div>
        <div class="icon-name">${i.name}</div>
        <div class="icon-label">${i.label}</div>
      </div>`
    )
    .join('\n');

const iconSections = groups
  .map((g) => {
    const list = ICONS.filter((i) => i.group === g);
    return `<div class="icon-group">
      <div class="icon-group-title"><span>${g}</span><em>${list.length}</em></div>
      <div class="icon-grid">${iconCards(list)}</div>
    </div>`;
  })
  .join('\n');

const html = `<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>捣乱的工具箱 · SVG UI 库（圆润深蓝风）</title>
<style>
  :root{
    --blue:#4D6BFE; --blue-2:#6E86FF; --blue-deep:#3B57E8; --blue-soft:#EEF2FF; --blue-soft-2:#E4EBFF;
    --ink:#1B1F2A; --ink-2:#5C6577; --ink-3:#949CAE;
    --surface:#FFFFFF; --surface-2:#F8FAFF; --bg:#F4F6FC; --line:#E4E9F5; --line-2:#EDF0F7;
    --teal:#2CC5A8; --amber:#F6B24A; --pink:#F2708A;
    --shadow-soft:0 18px 46px rgba(77,107,254,.08);
  }
  *{box-sizing:border-box}
  html,body{margin:0;padding:0}
  body{background:var(--bg);color:var(--ink);font-family:"PingFang SC","Microsoft YaHei","Noto Sans SC",system-ui,-apple-system,"Segoe UI",sans-serif;-webkit-font-smoothing:antialiased}
  .page{max-width:1240px;margin:0 auto;padding:34px 26px 46px}
  .hero{position:relative;overflow:hidden;background:var(--surface);border-radius:32px;padding:34px 38px;display:flex;gap:30px;align-items:center;justify-content:space-between;box-shadow:var(--shadow-soft)}
  .hero::before{content:"";position:absolute;right:-70px;top:-110px;width:300px;height:300px;border-radius:50%;background:radial-gradient(circle at 30% 30%,#EEF2FF,#F8FAFF)}
  .hero::after{content:"";position:absolute;left:42%;bottom:-90px;width:180px;height:180px;border-radius:50%;background:radial-gradient(circle at 30% 30%,rgba(44,197,168,.14),transparent 68%)}
  .hero-left{position:relative;display:flex;gap:22px;align-items:center;z-index:1}
  .logo-badge{width:84px;height:84px;flex:0 0 84px;filter:drop-shadow(0 14px 24px rgba(77,107,254,.28))}
  .eyebrow{display:inline-flex;align-items:center;gap:8px;padding:6px 12px;border-radius:999px;background:var(--blue-soft);color:var(--blue-deep);font-size:12px;font-weight:600;letter-spacing:.6px}
  .eyebrow i{width:6px;height:6px;border-radius:50%;background:var(--blue);display:inline-block}
  h1{margin:12px 0 8px;font-size:34px;line-height:1.18;letter-spacing:-.5px}
  .hero p{margin:0;color:var(--ink-2);font-size:15px;line-height:1.7;max-width:560px}
  .hero-stats{position:relative;z-index:1;display:grid;grid-template-columns:repeat(2,minmax(112px,1fr));gap:10px}
  .stat{background:var(--surface-2);border:1px solid var(--line);border-radius:18px;padding:12px 14px}
  .stat b{display:block;font-size:22px;letter-spacing:-.3px}
  .stat span{display:block;margin-top:2px;color:var(--ink-3);font-size:12px}
  .section{margin-top:22px;background:var(--surface);border-radius:28px;padding:26px 28px;box-shadow:var(--shadow-soft)}
  .section-head{display:flex;align-items:flex-end;justify-content:space-between;gap:16px;margin-bottom:18px}
  .section-head h2{margin:0;font-size:20px;letter-spacing:-.2px}
  .section-head p{margin:4px 0 0;color:var(--ink-2);font-size:13px;line-height:1.6}
  .tag{display:inline-flex;align-items:center;border-radius:999px;background:var(--blue-soft);color:var(--blue-deep);font-size:12px;font-weight:600;padding:5px 11px;white-space:nowrap}
  .swatches{display:grid;grid-template-columns:repeat(8,1fr);gap:12px}
  .swatch{border-radius:16px;overflow:hidden;border:1px solid var(--line-2);background:var(--surface-2)}
  .swatch .chip{height:54px}
  .swatch .meta{padding:9px 10px 10px;font-size:11px;color:var(--ink-2);line-height:1.5}
  .swatch .meta b{display:block;color:var(--ink);font-size:12px}
  .token-row{display:flex;flex-wrap:wrap;gap:10px;margin-top:14px}
  .token{display:flex;align-items:center;gap:8px;border-radius:999px;border:1px solid var(--line);background:var(--surface-2);padding:7px 12px;font-size:12px;color:var(--ink-2)}
  .token b{color:var(--ink);font-weight:600}
  .comp-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:16px}
  .comp{border:1px solid var(--line);background:var(--surface-2);border-radius:20px;padding:16px}
  .comp-title{font-size:12px;font-weight:600;color:var(--ink-3);letter-spacing:.4px;margin-bottom:12px}
  .btn{display:inline-flex;align-items:center;justify-content:center;gap:8px;height:46px;padding:0 20px;border-radius:15px;font-size:14px;font-weight:600;border:none;cursor:default}
  .btn-primary{background:linear-gradient(135deg,#5B7BFF,#4D6BFE);color:#fff;box-shadow:0 10px 22px rgba(77,107,254,.28)}
  .btn-soft{background:var(--blue-soft);color:var(--blue-deep)}
  .btn-ghost{background:transparent;color:var(--ink-2);border:1px solid var(--line)}
  .btn-row{display:flex;flex-wrap:wrap;gap:10px;align-items:center}
  .pill{display:inline-flex;align-items:center;justify-content:center;height:36px;padding:0 15px;border-radius:999px;background:var(--bg);color:var(--ink-2);font-size:13px;font-weight:600}
  .pill.on{background:var(--blue);color:#fff;box-shadow:0 8px 16px rgba(77,107,254,.24)}
  .input{display:flex;align-items:center;gap:10px;height:48px;border-radius:16px;border:1.5px solid var(--blue);background:#fff;padding:0 14px;color:var(--ink-2);font-size:14px;box-shadow:0 0 0 4px rgba(77,107,254,.08)}
  .input.off{border-color:var(--line);box-shadow:none;background:var(--surface-2)}
  .action-card{display:flex;align-items:center;gap:12px;background:#fff;border:1px solid var(--line);border-radius:18px;padding:13px 14px}
  .icon-tile{display:flex;align-items:center;justify-content:center;width:42px;height:42px;flex:0 0 42px;border-radius:14px;background:var(--blue);color:#fff;box-shadow:0 8px 16px rgba(77,107,254,.22)}
  .icon-tile.soft{background:var(--blue-soft);color:var(--blue);box-shadow:none}
  .action-card b{display:block;font-size:14px}
  .action-card span{display:block;margin-top:2px;font-size:12px;color:var(--ink-3)}
  .grow-mini{margin-left:auto;display:flex;align-items:center;gap:8px}
  .ring{width:44px;height:44px;flex:0 0 44px;border-radius:50%;background:conic-gradient(var(--blue) 0 68%,var(--blue-soft-2) 68% 100%);display:flex;align-items:center;justify-content:center}
  .ring i{width:32px;height:32px;border-radius:50%;background:#fff;display:flex;align-items:center;justify-content:center;font-style:normal;font-size:10px;font-weight:700;color:var(--blue-deep)}
  .hero-banner{position:relative;overflow:hidden;border-radius:20px;padding:16px 16px;background:linear-gradient(135deg,#4D6BFE,#7B93FF);color:#fff}
  .hero-banner::after{content:"";position:absolute;right:-36px;top:-46px;width:140px;height:140px;border-radius:50%;background:rgba(255,255,255,.12)}
  .hero-banner .lv{display:flex;align-items:center;gap:12px;position:relative;z-index:1}
  .hero-banner .lv-badge{width:46px;height:46px;border-radius:50%;background:rgba(255,255,255,.2);display:flex;flex-direction:column;align-items:center;justify-content:center;line-height:1.05}
  .hero-banner .lv-badge small{font-size:8px;opacity:.85;letter-spacing:.5px}
  .hero-banner .lv-badge b{font-size:17px}
  .hero-banner h4{margin:0;font-size:15px}
  .hero-banner p{margin:3px 0 9px;font-size:11.5px;opacity:.88}
  .bar{height:6px;border-radius:999px;background:rgba(255,255,255,.26);overflow:hidden}
  .bar i{display:block;height:100%;width:42%;border-radius:999px;background:#fff}
  .badge-row{display:flex;gap:14px;align-items:center}
  .badge-item{display:flex;flex-direction:column;align-items:center;gap:6px;font-size:11px;color:var(--ink-2)}
  .badge-item img{width:58px;height:58px}
  .nav-mock{background:#fff;border-radius:20px;border:1px solid var(--line);padding:8px 6px 6px;display:flex;justify-content:space-between}
  .nav-item{flex:1;display:flex;flex-direction:column;align-items:center;gap:3px;font-size:10px;color:var(--ink-3);font-weight:600}
  .nav-item .ico{width:36px;height:26px;border-radius:999px;display:flex;align-items:center;justify-content:center}
  .nav-item.on{color:var(--blue)}
  .nav-item.on .ico{background:var(--blue-soft)}
  .notice{display:flex;gap:10px;align-items:flex-start;background:var(--blue-soft);border-radius:14px;padding:11px 12px;font-size:12.5px;line-height:1.6;color:#3B57E8}
  .notice svg{flex:0 0 16px;margin-top:2px}
  .icon-group{margin-top:16px}
  .icon-group:first-of-type{margin-top:0}
  .icon-group-title{display:flex;align-items:center;gap:8px;font-size:13px;font-weight:600;color:var(--ink-2);margin:0 0 10px}
  .icon-group-title em{font-style:normal;font-size:11px;color:var(--ink-3);background:var(--bg);border-radius:999px;padding:2px 8px}
  .icon-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(108px,1fr));gap:10px}
  .icon-card{border:1px solid var(--line-2);background:var(--surface-2);border-radius:18px;padding:13px 8px 11px;text-align:center}
  .icon-card .icon-tile{width:46px;height:46px;margin:0 auto 9px;border-radius:14px;background:#fff;color:var(--ink);border:1px solid var(--line);box-shadow:none;transition:all .18s ease}
  .icon-card:hover .icon-tile{background:var(--blue);border-color:var(--blue);color:#fff;box-shadow:0 8px 16px rgba(77,107,254,.24)}
  .icon-name{font-size:12px;font-weight:600;color:var(--ink)}
  .icon-label{margin-top:1px;font-size:10.5px;color:var(--ink-3)}
  .badge-grid{display:grid;grid-template-columns:repeat(4,1fr);gap:14px}
  .badge-card{border:1px solid var(--line);background:var(--surface-2);border-radius:22px;padding:16px;display:flex;align-items:center;gap:14px}
  .badge-card img{width:64px;height:64px}
  .badge-card b{display:block;font-size:14px}
  .badge-card span{display:block;margin-top:3px;font-size:11.5px;color:var(--ink-3);line-height:1.5}
  .illus-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:14px}
  .illus-card{border:1px solid var(--line-2);background:var(--surface-2);border-radius:22px;padding:12px;display:flex;flex-direction:column;align-items:center;gap:8px}
  .illus-card img{width:100%;height:auto;display:block}
  .illus-card span{font-size:12px;font-weight:600;color:var(--ink-2)}
  .logo-card{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:12px;background:linear-gradient(160deg,#EEF2FF,#F8FAFF);border:1px solid var(--line-2);border-radius:22px;padding:18px}
  .logo-card img{width:96px;height:96px;filter:drop-shadow(0 14px 22px rgba(77,107,254,.25))}
  .logo-card .wordmark{display:flex;align-items:center;gap:8px;font-size:15px;font-weight:700;color:var(--ink)}
  .logo-card small{font-size:11px;color:var(--ink-3)}
  .wide{grid-column:span 2}
  .wide img{border-radius:18px}
  .footer{margin-top:22px;display:flex;justify-content:space-between;gap:20px;color:var(--ink-3);font-size:12px;line-height:1.7;padding:0 6px}
  .footer b{color:var(--ink-2)}
  .footer code{background:#fff;border:1px solid var(--line);border-radius:8px;padding:2px 7px;font-family:"SFMono-Regular",Consolas,monospace;font-size:11px;color:var(--blue-deep)}
</style>
</head>
<body>
<div class="page">
  <header class="hero">
    <div class="hero-left">
      <img class="logo-badge" src="illustrations/logo-mark.svg" alt="logo">
      <div>
        <span class="eyebrow"><i></i>DESIGN KIT · 圆润深蓝风</span>
        <h1>捣乱的工具箱 · SVG UI 库</h1>
        <p>一套自绘的圆角线性图标、徽章、插画与组件规范，参考 DeepSeek 那种柔和、圆润、蓝白的界面气质。24 栅格、2px 圆头描边、端点与拐角全部打磨成圆弧。</p>
      </div>
    </div>
    <div class="hero-stats">
      <div class="stat"><b>${ICONS.length}</b><span>手绘线性图标</span></div>
      <div class="stat"><b>4</b><span>成就徽章</span></div>
      <div class="stat"><b>6</b><span>插画与标志</span></div>
      <div class="stat"><b>24 / 2</b><span>栅格 / 圆头描边</span></div>
    </div>
  </header>

  <section class="section">
    <div class="section-head">
      <div>
        <h2>设计规范</h2>
        <p>品牌蓝配蓝白底，圆角统一走 12 / 16 / 20 / 24 / 28 与全圆角胶囊。</p>
      </div>
      <span class="tag">Tokens</span>
    </div>
    <div class="swatches">
      <div class="swatch"><div class="chip" style="background:#4D6BFE"></div><div class="meta"><b>品牌蓝</b>#4D6BFE</div></div>
      <div class="swatch"><div class="chip" style="background:#6E86FF"></div><div class="meta"><b>浅一档蓝</b>#6E86FF</div></div>
      <div class="swatch"><div class="chip" style="background:#EEF2FF"></div><div class="meta"><b>蓝色容器</b>#EEF2FF</div></div>
      <div class="swatch"><div class="chip" style="background:#1B1F2A"></div><div class="meta"><b>墨蓝文字</b>#1B1F2A</div></div>
      <div class="swatch"><div class="chip" style="background:#5C6577"></div><div class="meta"><b>次要文字</b>#5C6577</div></div>
      <div class="swatch"><div class="chip" style="background:#F4F6FC"></div><div class="meta"><b>页面底色</b>#F4F6FC</div></div>
      <div class="swatch"><div class="chip" style="background:#2CC5A8"></div><div class="meta"><b>辅助青</b>#2CC5A8</div></div>
      <div class="swatch"><div class="chip" style="background:#F6B24A"></div><div class="meta"><b>成就金</b>#F6B24A</div></div>
    </div>
    <div class="token-row">
      <span class="token"><b>图标栅格</b>24 × 24</span>
      <span class="token"><b>描边</b>2px · 圆头 / 圆角</span>
      <span class="token"><b>填充</b>仅实心状态 / 指示点</span>
      <span class="token"><b>卡片圆角</b>R16–R28</span>
      <span class="token"><b>胶囊</b>999px</span>
      <span class="token"><b>描边色</b>currentColor（可随主题变色）</span>
    </div>
  </section>

  <section class="section">
    <div class="section-head">
      <div>
        <h2>组件预览</h2>
        <p>用这套图标搭出来的 DeepSeek 风组件：大圆角、蓝白层次、柔和投影。</p>
      </div>
      <span class="tag">Components</span>
    </div>
    <div class="comp-grid">
      <div class="comp">
        <div class="comp-title">按钮 BUTTONS</div>
        <div class="btn-row">
          <span class="btn btn-primary">${inlineIcon('wave', 18)} 开始听写</span>
          <span class="btn btn-soft">${inlineIcon('quiz', 18)} AI 检验</span>
        </div>
        <div class="btn-row" style="margin-top:10px">
          <span class="btn btn-ghost">稍后再说</span>
          <span class="btn btn-primary" style="opacity:.42;box-shadow:none">${inlineIcon('play', 18)} 开始专注</span>
        </div>
      </div>
      <div class="comp">
        <div class="comp-title">筛选芯片 CHIPS</div>
        <div class="btn-row">
          <span class="pill on">英语</span><span class="pill">语文</span><span class="pill">数学</span><span class="pill">其他</span>
        </div>
        <div class="btn-row" style="margin-top:10px">
          <span class="pill on">${inlineIcon('moon', 15)} 黑夜</span>
          <span class="pill">${inlineIcon('sun', 15)} 白天</span>
          <span class="pill">跟随系统</span>
        </div>
      </div>
      <div class="comp">
        <div class="comp-title">输入框 INPUT</div>
        <div class="input">${inlineIcon('search', 18)} <span>搜索词库或词条…</span></div>
        <div class="input off" style="margin-top:10px">${inlineIcon('note', 18)} <span style="color:#949CAE">给 AI 的补充说明（可选）</span></div>
      </div>
      <div class="comp">
        <div class="comp-title">快捷卡片 ACTION CARD</div>
        <div class="action-card">
          <div class="icon-tile">${inlineIcon('camera', 21)}</div>
          <div><b>拍照建词库</b><span>拍张照片，AI 自动整理</span></div>
          <span style="margin-left:auto;color:#949CAE">${inlineIcon('chevron-right', 18)}</span>
        </div>
        <div class="action-card" style="margin-top:10px">
          <div class="icon-tile soft">${inlineIcon('leaf', 21)}</div>
          <div><b>放松小站</b><span>呼吸 · 泡泡 · 小纸条</span></div>
          <span style="margin-left:auto;color:#949CAE">${inlineIcon('chevron-right', 18)}</span>
        </div>
      </div>
      <div class="comp">
        <div class="comp-title">成长横幅 + 圆环 GROWTH</div>
        <div class="hero-banner">
          <div class="lv">
            <div class="lv-badge"><small>LV</small><b>3</b></div>
            <div>
              <h4>小有所成</h4>
              <p>累计 280 经验 · 已解锁 6 / 14 枚徽章</p>
              <div class="bar"><i></i></div>
            </div>
          </div>
        </div>
        <div class="action-card" style="margin-top:10px">
          <div class="ring"><i>68%</i></div>
          <div><b>今日进度</b><span>已完成 3 项学习任务</span></div>
        </div>
      </div>
      <div class="comp">
        <div class="comp-title">提示条 BANNER</div>
        <div class="notice">${inlineIcon('sparkles', 16)} <span>点「自动获取模型」拉取当前账号可用的模型列表，再挑选文本模型和视觉模型。</span></div>
        <div class="notice" style="margin-top:10px;background:#E9F9F5;color:#0E8F86">${inlineIcon('check-circle', 16)} <span>SenseVoice 离线模型已就绪，断网也能语音作答。</span></div>
      </div>
      <div class="comp" style="grid-column:span 2">
        <div class="comp-title">底部导航 TAB BAR（6 个标签）</div>
        <div class="nav-mock">
          <div class="nav-item"><span class="ico">${inlineIcon('home', 20)}</span>今日</div>
          <div class="nav-item"><span class="ico">${inlineIcon('books', 20)}</span>词库</div>
          <div class="nav-item"><span class="ico">${inlineIcon('quiz', 20)}</span>检验</div>
          <div class="nav-item on"><span class="ico">${inlineIcon('sprout', 20)}</span>成长</div>
          <div class="nav-item"><span class="ico">${inlineIcon('timer', 20)}</span>自律</div>
          <div class="nav-item"><span class="ico">${inlineIcon('sliders', 20)}</span>设置</div>
        </div>
      </div>
      <div class="comp">
        <div class="comp-title">成就徽章 BADGES</div>
        <div class="badge-row">
          <div class="badge-item"><img src="badges/badge-medal.svg" alt=""><span>全对时刻</span></div>
          <div class="badge-item"><img src="badges/badge-flame.svg" alt=""><span>三日之约</span></div>
          <div class="badge-item"><img src="badges/badge-crown.svg" alt=""><span>七日坚持</span></div>
          <div class="badge-item"><img src="badges/badge-locked.svg" alt=""><span>未解锁</span></div>
        </div>
      </div>
    </div>
  </section>

  <section class="section">
    <div class="section-head">
      <div>
        <h2>手绘图标库（${ICONS.length}）</h2>
        <p>全部用圆弧与圆头端点重新绘制，悬停可以看到蓝色激活态。</p>
      </div>
      <span class="tag">icons/ · 24 × 24</span>
    </div>
    ${iconSections}
  </section>

  <section class="section">
    <div class="section-head">
      <div>
        <h2>成就徽章</h2>
        <p>渐变圆盘 + 内圈高光 + 白色线性图形，未解锁态自动降饱和。</p>
      </div>
      <span class="tag">badges/ · 96 × 96</span>
    </div>
    <div class="badge-grid">
      ${BADGES.map(
        (b) => `<div class="badge-card"><img src="badges/${b.file}" alt=""><div><b>${b.label.split(' · ')[0]}</b><span>${b.label.split(' · ')[1]}色调 · ${b.file}</span></div></div>`
      ).join('\n      ')}
    </div>
  </section>

  <section class="section">
    <div class="section-head">
      <div>
        <h2>标志与插画</h2>
        <p>Logo 是原创的「星光方印」，插画用于空状态与放松小站，全部保持大圆角软几何。</p>
      </div>
      <span class="tag">illustrations/</span>
    </div>
    <div class="illus-grid">
      <div class="logo-card">
        <img src="illustrations/logo-mark.svg" alt="logo">
        <div class="wordmark">${inlineIcon('sparkles', 16)} 捣乱的工具箱</div>
        <small>logo-mark.svg · 原创品牌标</small>
      </div>
      <div class="illus-card"><img src="illustrations/empty-books.svg" alt=""><span>空状态 · 还没有词库</span></div>
      <div class="illus-card"><img src="illustrations/empty-memory.svg" alt=""><span>空状态 · 还没有分析报告</span></div>
      <div class="illus-card"><img src="illustrations/relax-breath.svg" alt=""><span>放松小站 · 舒缓呼吸</span></div>
      <div class="illus-card"><img src="illustrations/relax-bubbles.svg" alt=""><span>放松小站 · 解压捏泡泡</span></div>
      <div class="illus-card wide" style="grid-column:span 1"><img src="illustrations/banner-waves.svg" alt="" style="height:auto"><span>装饰横幅 · banner-waves</span></div>
    </div>
  </section>

  <div class="footer">
    <div><b>文件结构</b>　<code>icons/*.svg</code>　<code>badges/*.svg</code>　<code>illustrations/*.svg</code>　<code>showcase.html</code></div>
    <div><b>用法</b>　直接 <code>&lt;img src="icons/home.svg"&gt;</code>，或内联 SVG 让描边跟随 <code>currentColor</code> 变色；移植进 Compose 时把 path 原样搬进 ImageVector 即可。</div>
  </div>
</div>
</body>
</html>
`;

writeFileSync(join(ROOT, 'showcase.html'), html, 'utf8');
console.log(`Generated ${ICONS.length} icons, ${BADGES.length} badges, ${Object.keys(ILLUSTRATIONS).length} illustrations, showcase.html`);
