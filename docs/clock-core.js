/* YXT 时钟核心：农历算法 + 版式渲染 + 本地配置
 * 首页（屏保）与设置页共用，保证两处显示完全一致。 */
(function (global) {
  'use strict';

  var WEEK = ['日', '一', '二', '三', '四', '五', '六'];
  var INFO = [
    0x04bd8,0x04ae0,0x0a570,0x054d5,0x0d260,0x0d950,0x16554,0x056a0,0x09ad0,0x055d2,
    0x04ae0,0x0a5b6,0x0a4d0,0x0d250,0x1d255,0x0b540,0x0d6a0,0x0ada2,0x095b0,0x14977,
    0x04970,0x0a4b0,0x0b4b5,0x06a50,0x06d40,0x1ab54,0x02b60,0x09570,0x052f2,0x04970,
    0x06566,0x0d4a0,0x0ea50,0x06e95,0x05ad0,0x02b60,0x186e3,0x092e0,0x1c8d7,0x0c950,
    0x0d4a0,0x1d8a6,0x0b550,0x056a0,0x1a5b4,0x025d0,0x092d0,0x0d2b2,0x0a950,0x0b557,
    0x06ca0,0x0b550,0x15355,0x04da0,0x0a5b0,0x14573,0x052b0,0x0a9a8,0x0e950,0x06aa0,
    0x0aea6,0x0ab50,0x04b60,0x0aae4,0x0a570,0x05260,0x0f263,0x0d950,0x05b57,0x056a0,
    0x096d0,0x04dd5,0x04ad0,0x0a4d0,0x0d4d4,0x0d250,0x0d558,0x0b540,0x0b6a0,0x195a6,
    0x095b0,0x049b0,0x0a974,0x0a4b0,0x0b27a,0x06a50,0x06d40,0x0af46,0x0ab60,0x09570,
    0x04af5,0x04970,0x064b0,0x074a3,0x0ea50,0x06b58,0x055c0,0x0ab60,0x096d5,0x092e0,
    0x0c960,0x0d954,0x0d4a0,0x0da50,0x07552,0x056a0,0x0abb7,0x025d0,0x092d0,0x0cab5,
    0x0a950,0x0b4a0,0x0baa4,0x0ad50,0x055d9,0x04ba0,0x0a5b0,0x15176,0x052b0,0x0a930,
    0x07954,0x06aa0,0x0ad50,0x05b52,0x04b60,0x0a6e6,0x0a4e0,0x0d260,0x0ea65,0x0d530,
    0x05aa0,0x076a3,0x096d0,0x04afb,0x04ad0,0x0a4d0,0x1d0b6,0x0d250,0x0d520,0x0dd45,
    0x0b5a0,0x056d0,0x055b2,0x049b0,0x0a577,0x0a4b0,0x0aa50,0x1b255,0x06d20,0x0ada0,
    0x14b63,0x09370,0x049f8,0x04970,0x064b0,0x168a6,0x0ea50,0x06b20,0x1a6c4,0x0aae0,
    0x0a2e0,0x0d2e3,0x0c960,0x0d557,0x0d4a0,0x0da50,0x05d55,0x056a0,0x0a6d0,0x055d4,
    0x052d0,0x0a9b8,0x0a950,0x0b4a0,0x0b6a6,0x0ad50,0x055a0,0x0aba4,0x0a5b0,0x052b0,
    0x0b273,0x06930,0x07337,0x06aa0,0x0ad50,0x14b55,0x04b60,0x0a570,0x054e4,0x0d160,
    0x0e968,0x0d520,0x0daa0,0x16aa6,0x056d0,0x04ae0,0x0a9d4,0x0a2d0,0x0d150,0x0f252,
    0x0d520
  ];
  var MONTHS = ['正', '二', '三', '四', '五', '六', '七', '八', '九', '十', '冬', '腊'];
  var DAYS = ['初一', '初二', '初三', '初四', '初五', '初六', '初七', '初八', '初九', '初十',
              '十一', '十二', '十三', '十四', '十五', '十六', '十七', '十八', '十九', '二十',
              '廿一', '廿二', '廿三', '廿四', '廿五', '廿六', '廿七', '廿八', '廿九', '三十'];
  var GAN = '甲乙丙丁戊己庚辛壬癸', ZHI = '子丑寅卯辰巳午未申酉戌亥';

  function leapMonth(y) { return INFO[y - 1900] & 0xf; }
  function leapDays(y) { if (!leapMonth(y)) return 0; return (INFO[y - 1900] & 0x10000) ? 30 : 29; }
  function monthDays(y, m) { return (INFO[y - 1900] & (0x10000 >> m)) ? 30 : 29; }
  function yearDays(y) { var s = 0; for (var m = 1; m <= 12; m++) { s += monthDays(y, m); } return s + leapDays(y); }

  function jdn(y, m, d) {
    var a = Math.floor((14 - m) / 12), yy = y + 4800 - a, mm = m + 12 * a - 3;
    return d + Math.floor((153 * mm + 2) / 5) + 365 * yy + Math.floor(yy / 4)
      - Math.floor(yy / 100) + Math.floor(yy / 400) - 32045;
  }

  function pad(n) { return n < 10 ? '0' + n : '' + n; }

  function lunarOf(y, m, d) {
    var off = jdn(y, m, d) - jdn(1900, 1, 31), ly = 1900;
    while (ly < 2101 && off >= yearDays(ly)) { off -= yearDays(ly); ly++; }
    var lm = 1, leap = false;
    while (lm <= 12) {
      var dim = leap ? leapDays(ly) : monthDays(ly, lm);
      if (off < dim) break;
      off -= dim;
      if (leap) { leap = false; lm++; }
      else if (leapMonth(ly) === lm) { leap = true; }
      else { lm++; }
    }
    if (lm > 12) lm = 12;
    var c = ((ly - 4) % 60 + 60) % 60, yearGan = c % 10, yearZhi = c % 12;
    var mGan = (yearGan * 2 + lm + 1) % 10, mZhi = (lm + 1) % 12;
    var dc = (jdn(y, m, d) + 49) % 60, dGan = dc % 10, dZhi = dc % 12;
    var monthName = (leap ? '闰' : '') + MONTHS[lm - 1] + '月';
    return {
      l1: '农历' + GAN[yearGan] + ZHI[yearZhi] + '年' + monthName + DAYS[Math.min(29, Math.max(0, off))],
      l2: '' + GAN[yearGan] + ZHI[yearZhi] + '年' + GAN[mGan] + ZHI[mZhi] + '月' + GAN[dGan] + ZHI[dZhi] + '日'
    };
  }

  // ---------------- 配置 ----------------
  var KEY = 'yxt.clock.config';
  var DEFAULTS = { layout: 'stack', align: 'center', veil: 8, bg: '', dx: 0, dy: 0 };
  var OFFSET_LIMIT = 120;

  function load() {
    var raw = null;
    try { raw = JSON.parse(localStorage.getItem(KEY) || 'null'); } catch (e) { raw = null; }
    if (!raw || typeof raw !== 'object') raw = {};
    var o = {};
    for (var k in DEFAULTS) {
      o[k] = (raw[k] === undefined || raw[k] === null) ? DEFAULTS[k] : raw[k];
    }
    o.layout = (o.layout === 'compact') ? 'compact' : 'stack';
    o.align = (o.align === 'top' || o.align === 'bottom') ? o.align : 'center';
    o.veil = Math.max(0, Math.min(100, Number(o.veil) || 0));
    o.dx = Math.max(-OFFSET_LIMIT, Math.min(OFFSET_LIMIT, Number(o.dx) || 0));
    o.dy = Math.max(-OFFSET_LIMIT, Math.min(OFFSET_LIMIT, Number(o.dy) || 0));
    o.bg = typeof o.bg === 'string' ? o.bg : '';
    return o;
  }

  function save(cfg) {
    try { localStorage.setItem(KEY, JSON.stringify(cfg)); return true; }
    catch (e) { return false; }
  }

  // ---------------- 渲染 ----------------
  /** 时间字号自动收缩，保证「23:59」或紧凑版式下不溢出 */
  function fitTime(screen) {
    var clock = screen.querySelector('.clock');
    var time = screen.querySelector('.time');
    if (!clock || !time) return;
    time.style.fontSize = '';
    var limit = clock.clientWidth;
    var fs = parseFloat(global.getComputedStyle(time).fontSize) || 40;
    var guard = 0;
    while (guard++ < 400) {
      if (clock.scrollWidth <= limit + 1 && time.getBoundingClientRect().width <= limit + 1) break;
      if (fs <= 8) break;
      fs *= 0.97;
      time.style.fontSize = fs + 'px';
    }
  }

  function apply(screen, cfg) {
    var compact = cfg.layout === 'compact';
    screen.classList.toggle('layout-compact', compact);
    screen.classList.toggle('layout-stack', !compact);
    screen.setAttribute('data-align', cfg.align);

    if (cfg.bg) {
      screen.style.backgroundImage = 'url("' + cfg.bg + '")';
      screen.classList.add('has-bg');
    } else {
      screen.style.backgroundImage = 'none';
      screen.classList.remove('has-bg');
    }

    var veil = screen.querySelector('.veil');
    if (veil) veil.style.opacity = String(Math.max(0, Math.min(1, cfg.veil / 100)));

    var clock = screen.querySelector('.clock');
    if (clock) {
      var k = (screen.clientWidth || 480) / 480;
      clock.style.transform = 'translate(' + (cfg.dx * k).toFixed(2) + 'px,' + (cfg.dy * k).toFixed(2) + 'px)';
    }
    fitTime(screen);
  }

  function render(screen, cfg) {
    if (!screen) return;
    var now = new Date();
    var y = now.getFullYear(), m = now.getMonth() + 1, d = now.getDate();
    var set = function (sel, txt) {
      var el = screen.querySelector(sel);
      if (el) el.textContent = txt;
    };
    set('.time', pad(now.getHours()) + ':' + pad(now.getMinutes()));
    set('.ym', y + '年' + m + '月');
    set('.wk', '星期' + WEEK[now.getDay()]);
    set('.day', String(d));
    try {
      var r = lunarOf(y, m, d);
      set('.l1', r.l1);
      set('.l2', r.l2);
    } catch (e) {
      set('.l1', '');
      set('.l2', '');
    }
    if (cfg) fitTime(screen);
  }

  global.YXT = {
    lunarOf: lunarOf,
    load: load,
    save: save,
    apply: apply,
    render: render,
    fit: fitTime,
    DEFAULTS: DEFAULTS,
    OFFSET_LIMIT: OFFSET_LIMIT,
    WEEK: WEEK
  };
})(window);
