/* ============================================================
 * 顺路带个饭 · 楼栋互助 —— 可交互原型
 * 纯前端演示：localStorage 持久化，模拟「对方」操作走通全流程
 * ============================================================ */
(function () {
  'use strict';

  /* ---------------- 常量 ---------------- */
  const CAT = { 游戏: 'game', 运动: 'sport', 学习: 'study', 生活: 'life' };
  const TAG_CATEGORIES = {
    游戏: ['王者荣耀', '和平精英', '原神', '英雄联盟', '云顶之弈', '蛋仔派对'],
    运动: ['健身', '篮球', '羽毛球', '跑步', '游泳', '乒乓球'],
    学习: ['考研', '四六级', '考证', '自习搭子', '编程', '读书'],
    生活: ['追剧', '动漫', '音乐', '摄影', '撸猫', '干饭'],
  };
  const ALL_TAGS = Object.values(TAG_CATEGORIES).flat();

  const GENDER_MAP = {
    男: { building: '3栋', adjacent: '4栋', label: '男生宿舍楼' },
    女: { building: '7栋', adjacent: '8栋', label: '女生宿舍楼' },
  };

  const STALLS = [
    { id: 's1', canteen: '一食堂', name: '麻辣香锅', avg: 18 },
    { id: 's2', canteen: '一食堂', name: '黄焖鸡米饭', avg: 16 },
    { id: 's3', canteen: '一食堂', name: '螺蛳粉', avg: 13 },
    { id: 's4', canteen: '一食堂', name: '兰州拉面', avg: 12 },
    { id: 's5', canteen: '一食堂', name: '自选快餐', avg: 15 },
    { id: 's6', canteen: '二食堂', name: '汉堡炸鸡', avg: 20 },
    { id: 's7', canteen: '二食堂', name: '麻辣烫', avg: 16 },
    { id: 's8', canteen: '二食堂', name: '盖浇饭', avg: 14 },
  ];

  const MOCK_BY_GENDER = {
    男: [
      { name: '阿杰', room: '512', tags: ['王者荣耀', '篮球', '健身'], vis: 'after', bio: '峡谷王者，晚上常在线' },
      { name: '小林', room: '608', tags: ['考研', '自习搭子', '读书'], vis: 'always', bio: '一起上岸呀' },
      { name: '阿豪', room: '415', tags: ['原神', '动漫', '追剧'], vis: 'after', bio: '原神老玩家' },
      { name: '老周', room: '709', tags: ['羽毛球', '跑步'], vis: 'never', bio: '' },
      { name: '阿哲', room: '611', tags: ['健身', '干饭', '音乐'], vis: 'always', bio: '撸铁人' },
    ],
    女: [
      { name: '小敏', room: '512', tags: ['追剧', '音乐', '摄影'], vis: 'after', bio: '摄影爱好者' },
      { name: '小雨', room: '608', tags: ['考研', '自习搭子', '读书'], vis: 'always', bio: '一起自习呀' },
      { name: '小妍', room: '415', tags: ['王者荣耀', '健身', '干饭'], vis: 'after', bio: '又菜又爱玩' },
      { name: '慧慧', room: '709', tags: ['羽毛球', '跑步'], vis: 'never', bio: '' },
      { name: '小柔', room: '611', tags: ['动漫', '撸猫', '音乐'], vis: 'always', bio: '猫奴一枚' },
    ],
  };

  const LS_KEY = 'shunlu_proto_v1';

  /* ---------------- 工具 ---------------- */
  const $ = (s, r) => (r || document).querySelector(s);
  const uid = () => Math.random().toString(36).slice(2, 10);
  const pad = (n) => String(n).padStart(2, '0');
  const fmt = (ts) => { const d = new Date(ts); return pad(d.getHours()) + ':' + pad(d.getMinutes()); };
  const fmtDate = (ts) => { const d = new Date(ts); return (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + fmt(ts); };
  const tagCat = (t) => { for (const c in TAG_CATEGORIES) if (TAG_CATEGORIES[c].includes(t)) return c; return '生活'; };
  const esc = (s) => String(s == null ? '' : s).replace(/[&<>"']/g, (m) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[m]));

  /* ---------------- 状态 ---------------- */
  let state = null;

  function defaultState() {
    return {
      user: null, gender: null, building: null, adjacent: null, expandAdjacent: false,
      students: [], orders: [], thanks: [], invites: [], friends: [],
      view: 'onboarding', viewMode: 'ask', backStack: [], pendingId: null,
    };
  }

  function load() { try { const s = JSON.parse(localStorage.getItem(LS_KEY)); if (s && s.user) return s; } catch (e) {} return null; }
  function save() { try { localStorage.setItem(LS_KEY, JSON.stringify(state)); } catch (e) {} }
  function resetAll() {
    localStorage.removeItem(LS_KEY);
    state = defaultState();
    render();
  }

  function getUser(id) {
    if (!id) return null;
    if (state.user && state.user.id === id) return state.user;
    return state.students.find((m) => m.id === id) || null;
  }
  function stall(id) { return STALLS.find((s) => s.id === id); }

  function visibleTags(person, order, isCompleted) {
    if (!person || !person.tags || !person.tags.length) return [];
    let v = person.tag_visibility || 'after';
    // 每单「完成后展示」覆盖仅作用于下单方本人
    if (order && order.show_tags_after !== undefined && order.buyer_id === person.id) v = order.show_tags_after ? 'after' : 'never';
    if (v === 'always') return person.tags;
    if (v === 'after') return isCompleted ? person.tags : [];
    return [];
  }

  /* ---------------- 种子数据 ---------------- */
  function seedMock(gender) {
    const g = GENDER_MAP[gender];
    const src = MOCK_BY_GENDER[gender];
    const students = src.map((m, i) => ({
      id: 'm' + (i + 1), name: m.name, gender, building: i === src.length - 1 ? g.adjacent : g.building,
      room: m.room, floor: m.room[0], tags: m.tags, tag_visibility: m.vis, bio: m.bio,
    }));
    const now = Date.now();
    const mk = (buyer, stallId, items, est, tip, expect, remark, route, bld, room) => ({
      id: 'mo' + uid(), buyer_id: buyer.id, runner_id: null, building: bld, floor: room[0], room,
      stall_id: stallId, items, est_price: est, actual_price: null, tip, expect_time: expect,
      status: '待接单', remark, route,
      created_at: now - Math.floor(Math.random() * 25 + 4) * 60000,
      accepted_at: null, delivered_at: null, finished_at: null,
    });
    const orders = [
      mk(students[0], 's1', '麻辣香锅（微辣）+ 米饭', 18, 0, '12:00', '不要香菜', true, g.building, students[0].room),
      mk(students[1], 's7', '麻辣烫（中辣，多加青菜）', 16, 2, '11:45', '', false, g.building, students[1].room),
      mk(students[4], 's3', '螺蛳粉（加炸蛋）', 15, 1, '12:10', '', true, g.adjacent, students[4].room),
    ];
    state.students = students;
    state.orders = orders;
    state.thanks = [];
    state.invites = [];
    state.friends = [];
  }

  /* ---------------- 导航 ---------------- */
  const TABS = ['home', 'post', 'messages', 'profile'];
  function nav(view, id) {
    if (TABS.includes(view)) state.backStack = [];
    else if (state.view !== view) state.backStack.push(state.view);
    state.view = view;
    state.pendingId = id || null;
    render();
    $('.app').scrollTop = 0;
  }
  function back() {
    const prev = state.backStack.pop();
    if (prev) { state.view = prev; state.pendingId = null; render(); }
  }

  /* ---------------- 渲染入口 ---------------- */
  function render() {
    save();
    renderTopbar();
    renderTabbar();
    const app = $('#app');
    switch (state.view) {
      case 'onboarding': renderOnboarding(app); break;
      case 'home': renderHome(app); break;
      case 'post': renderPost(app); break;
      case 'detail': renderDetail(app); break;
      case 'messages': renderMessages(app); break;
      case 'profile': renderProfile(app); break;
      case 'settings': renderSettings(app); break;
    }
  }

  function renderTopbar() {
    const tb = $('#topbar');
    if (state.view === 'onboarding') { tb.innerHTML = ''; tb.style.display = 'none'; return; }
    tb.style.display = 'flex';
    const titles = { home: '顺路带个饭', post: '发布带饭', messages: '消息', profile: '我的', settings: '设置', detail: '订单详情' };
    const isRoot = TABS.includes(state.view);
    const backBtn = isRoot ? '' : '<button class="back" data-action="back">‹</button>';
    const who = state.user
      ? '<span class="chip-identity">👤<b>' + esc(state.user.nickname) + '</b>·' + esc(state.building) + '</span>'
      : '';
    tb.innerHTML = backBtn + '<div class="title">' + (titles[state.view] || '') + '</div>' + who;
  }

  function renderTabbar() {
    const bar = $('#tabbar');
    if (state.view === 'onboarding') { bar.style.display = 'none'; return; }
    bar.style.display = 'flex';
    const items = [
      { k: 'home', i: '🏠', t: '首页' },
      { k: 'post', i: '➕', t: '发单' },
      { k: 'messages', i: '💬', t: '消息' },
      { k: 'profile', i: '👤', t: '我的' },
    ];
    bar.innerHTML = items.map((it) =>
      '<button class="tab ' + (state.view === it.k ? 'active' : '') + '" data-action="tab" data-arg="' + it.k + '">' +
      '<span class="ico">' + it.i + '</span><span>' + it.t + '</span></button>'
    ).join('');
  }

  function chips(tags) {
    return tags.map((t) => '<span class="chip ' + CAT[tagCat(t)] + '">' + esc(t) + '</span>').join('');
  }

  /* ---------------- 视图：身份页 ---------------- */
  function renderOnboarding(app) {
    const tagOptions = Object.entries(TAG_CATEGORIES).map(([cat, list]) =>
      '<div class="form-label">' + cat + '</div><div class="tag-picker">' +
      list.map((t) => '<label><input type="checkbox" name="tags" value="' + t + '"><span class="chip ' + CAT[cat] + '">' + t + '</span></label>').join('') +
      '</div>'
    ).join('');
    app.innerHTML = `
      <div style="padding:26px 4px 8px;text-align:center;">
        <div style="font-size:52px;">🍚</div>
        <h1 style="font-size:24px;margin:10px 0 4px;">顺路带个饭</h1>
        <div class="muted">同性 · 同栋的楼栋互助公告板<br>带饭是破冰，友谊是收获</div>
      </div>
      <div class="card">
        <div class="form-label">我是</div>
        <div class="radio-row" id="genderRow">
          <label><input type="radio" name="gender" value="男"><span class="opt">男生</span></label>
          <label><input type="radio" name="gender" value="女"><span class="opt">女生</span></label>
        </div>
        <div class="form-label">楼栋</div>
        <div class="muted" id="buildingHint" style="padding:4px 2px;">先选择性别，自动匹配同性楼栋</div>
        <div class="form-label">宿舍号（如 512）</div>
        <input class="field" id="room" placeholder="512" maxlength="4">
        <div class="form-label">昵称</div>
        <input class="field" id="nickname" placeholder="怎么称呼你">
        <div class="form-label">一句话介绍（选填）</div>
        <input class="field" id="bio" placeholder="例如：峡谷王者，晚上常在线">
        <div class="form-label">兴趣标签（最多选 5 个，用于破冰）</div>
        ${tagOptions}
        <div class="form-label">爱好的展示方式</div>
        <div class="radio-row" id="visRow">
          <label><input type="radio" name="vis" value="after" checked><span class="opt">完成后展示</span></label>
          <label><input type="radio" name="vis" value="always"><span class="opt">全程展示</span></label>
          <label><input type="radio" name="vis" value="never"><span class="opt">不展示</span></label>
        </div>
        <div class="muted small" style="margin-top:8px;">「完成后展示」= 平时隐藏，带饭完成后才向对方亮出，作为结缘惊喜。</div>
      </div>
      <button class="btn" data-action="onboard">进入楼栋 🏠</button>
      <div class="empty" style="padding:20px;">已有演示数据？<br><span class="muted small">数据保存在本机浏览器</span></div>
    `;
    const g = $('#genderRow');
    g.addEventListener('change', () => {
      const v = $('input[name="gender"]:checked').value;
      $('#buildingHint').innerHTML = v ? ('<b>' + GENDER_MAP[v].building + '</b>（' + GENDER_MAP[v].label + '），可扩展到相邻楼栋 ' + GENDER_MAP[v].adjacent) : '先选择性别，自动匹配同性楼栋';
    });
    const tp = app.querySelectorAll('input[name="tags"]');
    tp.forEach((c) => c.addEventListener('change', () => {
      const checked = app.querySelectorAll('input[name="tags"]:checked');
      if (checked.length > 5) { c.checked = false; toast('最多选 5 个标签哦'); }
    }));
  }

  /* ---------------- 视图：首页公告板 ---------------- */
  function feedOrders() {
    return state.orders.filter((o) => {
      if (o.status !== '待接单') return false;
      if (o.buyer_id === state.user.id) return false;
      const inB = o.building === state.building;
      const inAdj = state.expandAdjacent && o.building === state.adjacent;
      return inB || inAdj;
    });
  }

  function orderCard(o) {
    const s = stall(o.stall_id);
    const buyer = getUser(o.buyer_id);
    const routeBadge = o.route ? '<span class="badge route">顺路</span>' : '';
    const tipBadge = o.tip > 0 ? '<span class="badge tip">小费 ¥' + o.tip + '</span>' : '<span class="badge wait">0 元跑腿</span>';
    const btags = visibleTags(buyer, o, false);
    return `
      <button class="order-card list-row" data-action="open" data-id="${o.id}">
        <div class="l-main">
          <div class="order-head">
            <span class="stall">${esc(s.canteen)} · ${esc(s.name)}</span>
            ${routeBadge}
          </div>
          <div class="muted">${esc(o.items)}</div>
          <div class="order-meta">
            <span>📍 ${esc(o.building)} · ${esc(o.floor)}楼</span>
            <span>⏰ ${esc(o.expect_time)} 前</span>
            ${btags.length ? '<span>' + chips(btags.map(t=>t)) + '</span>' : ''}
          </div>
          <div class="order-foot">
            <span class="muted small">${esc(buyer.name)} 求带</span>
            <span>${tipBadge}</span>
          </div>
        </div>
      </button>`;
  }

  function renderHome(app) {
    const myRunning = state.orders.filter((o) => (o.buyer_id === state.user.id || o.runner_id === state.user.id) && ['待接单', '已接单', '已送达'].includes(o.status)).length;
    const list = feedOrders().slice().sort((a, b) => state.viewMode === 'run' ? (b.route - a.route) || (a.created_at - b.created_at) : (a.created_at - b.created_at));
    app.className = 'app pad-bottom';
    app.innerHTML = `
      <div class="seg">
        <button class="seg-btn ${state.viewMode === 'ask' ? 'active' : ''}" data-action="mode" data-arg="ask">我想带饭</button>
        <button class="seg-btn ${state.viewMode === 'run' ? 'active' : ''}" data-action="mode" data-arg="run">顺路带饭</button>
      </div>
      <div class="row" style="margin-bottom:12px;">
        <span class="muted small grow">${state.viewMode === 'run' ? '按「顺路」优先排序，点击卡片即可接单' : '同栋同性伙伴在等什么？'}</span>
        <span class="muted small">${esc(state.building)}</span>
        <button class="switch ${state.expandAdjacent ? 'on' : ''}" data-action="expand" aria-label="扩展到相邻楼栋"></button>
        <span class="muted small">相邻楼栋</span>
      </div>
      ${state.viewMode === 'ask' ? `
        <button class="hero-cta" data-action="tab" data-arg="post" style="width:100%;">
          <div style="text-align:left;"><div class="h-title">我要找人带饭</div><div class="h-sub">选好档口，等一位顺路的同栋伙伴</div></div>
          <div class="h-plus">＋</div>
        </button>` : ''}
      ${myRunning ? `<div class="status-banner run" style="cursor:pointer;" data-action="tab" data-arg="profile">📋 你有 ${myRunning} 笔进行中的订单，点此查看</div>` : ''}
      <div class="section-title">待接单 · ${list.length}</div>
      ${list.length ? list.map(orderCard).join('') : '<div class="empty"><div class="big">🍃</div>暂时没有待接的单<br><span class="small muted">可以去「发单」发布一条</span></div>'}
    `;
  }

  /* ---------------- 视图：发单 ---------------- */
  function renderPost(app) {
    const opts = ['一食堂', '二食堂'].map((c) =>
      '<optgroup label="' + c + '">' + STALLS.filter((s) => s.canteen === c).map((s) => '<option value="' + s.id + '">' + s.name + '（约 ¥' + s.avg + '）</option>').join('') + '</optgroup>'
    ).join('');
    app.className = 'app pad-bottom';
    app.innerHTML = `
      <div class="card">
        <div class="form-label">选档口</div>
        <select class="field" id="postStall">${opts}</select>
        <div class="form-label">菜品与口味</div>
        <input class="field" id="postItems" placeholder="如：麻辣香锅（微辣）+ 米饭">
        <div class="form-label">预估饭钱（¥）</div>
        <input class="field" id="postPrice" type="number" inputmode="decimal" placeholder="18" value="15">
        <div class="form-label">跑腿费（默认 0 元，纯顺路帮忙）</div>
        <div class="radio-row" id="tipRow">
          <label><input type="radio" name="tip" value="0" checked><span class="opt">0 元</span></label>
          <label><input type="radio" name="tip" value="1"><span class="opt">1 元</span></label>
          <label><input type="radio" name="tip" value="2"><span class="opt">2 元</span></label>
          <label><input type="radio" name="tip" value="3"><span class="opt">3 元</span></label>
          <label><input type="radio" name="tip" value="5"><span class="opt">5 元</span></label>
        </div>
        <div class="form-label">送达宿舍号（同栋）</div>
        <input class="field" id="postRoom" placeholder="512" maxlength="4" value="${esc(state.user.room)}">
        <div class="form-label">期望送达时间</div>
        <input class="field" id="postTime" placeholder="如 12:00" value="12:00">
        <div class="form-label">备注（选填）</div>
        <textarea class="field" id="postRemark" placeholder="不要香菜 / 多加辣 / 打包盒…"></textarea>
        <div class="form-label">爱好展示</div>
        <label class="row" style="gap:10px;">
          <input type="checkbox" id="postShowTags" checked style="width:18px;height:18px;">
          <span class="grow">本单完成后向对方展示我的爱好（结缘破冰）</span>
        </label>
        <div class="muted small" style="margin-top:8px;">当前全局设置为「${state.user.tag_visibility === 'always' ? '全程展示' : state.user.tag_visibility === 'never' ? '不展示' : '完成后展示'}」，此处仅覆盖本单。</div>
      </div>
      <button class="btn" data-action="submitPost">发布带饭 🍚</button>
    `;
  }

  /* ---------------- 视图：订单详情 ---------------- */
  function statusIdx(s) { return ['待接单', '已接单', '已送达', '已完成'].indexOf(s); }
  function timeline(o) {
    if (o.status === '已取消') return '';
    const idx = statusIdx(o.status);
    const steps = ['待接单', '已接单', '已送达', '已完成'];
    const times = [o.created_at, o.accepted_at, o.delivered_at, o.finished_at];
    return '<div class="timeline">' + steps.map((s, i) =>
      '<div class="tl-step ' + (i < idx ? 'done' : i === idx ? 'active' : '') + '">' +
      '<span class="tl-dot">' + (i < idx ? '✓' : i + 1) + '</span>' +
      '<div class="tl-label">' + s + (times[i] ? '<br>' + fmt(times[i]) : '') + '</div></div>'
    ).join('') + '</div>';
  }

  function renderDetail(app) {
    const o = state.orders.find((x) => x.id === state.pendingId);
    if (!o) { app.innerHTML = '<div class="empty">订单不存在</div>'; return; }
    app.className = 'app pad-bottom';
    const s = stall(o.stall_id);
    const buyer = getUser(o.buyer_id);
    const runner = getUser(o.runner_id);
    const me = state.user;
    const role = o.buyer_id === me.id ? 'buyer' : (o.runner_id === me.id ? 'runner' : 'runner'); // 列表里未接单的单均可视为接单方
    const accepted = !!o.runner_id;
    const completed = o.status === '已完成';
    const cancelled = o.status === '已取消';

    const btags = visibleTags(buyer, o, completed);
    const rtags = runner ? visibleTags(runner, o, completed) : [];

    const roomStr = (person) => (role === 'buyer' ? person.room : (accepted ? person.room : person.floor + '楼'));

    const banner = cancelled
      ? '<div class="status-banner cancel">⛔ 订单已取消</div>'
      : '<div class="status-banner ' + (completed ? 'done' : o.status === '已接单' ? 'run' : 'wait') + '">' +
        (completed ? '✅ 已完成，感谢这次相遇' : o.status === '已接单' ? '🚴 已接单，配送中' : o.status === '已送达' ? '📍 已送达，等待确认' : '⏳ 等待顺路伙伴接单') + '</div>';

    let actionHtml = '';
    let demoHtml = '';
    if (cancelled) {
      actionHtml = '<button class="btn ghost" data-action="back">返回</button>';
    } else if (role === 'buyer') {
      if (o.status === '待接单') {
        actionHtml = '<div class="btn-row"><button class="btn danger" data-action="cancel" data-id="' + o.id + '">取消订单</button></div>';
        demoHtml = demo('🧪 演示控制', '<button class="btn sm soft" data-action="simAccept" data-id="' + o.id + '">模拟：有同学接单</button>');
      } else if (o.status === '已接单') {
        actionHtml = '<div class="btn-row"><button class="btn ghost primary" data-action="urge" data-id="' + o.id + '">催一催</button><button class="btn danger" data-action="cancel" data-id="' + o.id + '">取消</button></div>';
        demoHtml = demo('🧪 演示控制', '<button class="btn sm soft" data-action="simDeliver" data-id="' + o.id + '">模拟：同学送达</button>');
      } else if (o.status === '已送达') {
        actionHtml = '<button class="btn green" data-action="confirm" data-id="' + o.id + '">确认收货并结算</button>';
      } else if (completed) {
        actionHtml = completedActions(o, buyer, runner, role);
      }
    } else { // runner 视角
      if (o.status === '待接单') {
        actionHtml = '<button class="btn" data-action="accept" data-id="' + o.id + '">顺路，我接单 🙋</button>';
      } else if (o.status === '已接单') {
        actionHtml = '<div class="btn-row"><button class="btn green" data-action="deliver" data-id="' + o.id + '">我已送达</button></div><div style="margin-top:8px;"><button class="btn ghost danger" data-action="cancelRun" data-id="' + o.id + '">取消接单</button></div>';
      } else if (o.status === '已送达') {
        demoHtml = demo('🧪 演示控制', '<button class="btn sm soft" data-action="simConfirm" data-id="' + o.id + '">模拟：下单方确认并感谢</button>');
      } else if (completed) {
        actionHtml = completedActions(o, buyer, runner, role);
      }
    }

    app.innerHTML = `
      ${banner}
      ${timeline(o)}
      <div class="card">
        <div class="order-head"><span class="stall">${esc(s.canteen)} · ${esc(s.name)}</span>
          ${o.tip > 0 ? '<span class="badge tip">小费 ¥' + o.tip + '</span>' : '<span class="badge wait">0 元跑腿</span>'}
        </div>
        <div class="muted" style="margin:6px 0 4px;">${esc(o.items)}</div>
        ${o.remark ? '<div class="muted small">📝 ' + esc(o.remark) + '</div>' : ''}
        <div class="order-foot" style="border-top:none;padding-top:4px;">
          <div class="muted small">⏰ ${esc(o.expect_time)} 前送达</div>
          <div class="price"><span class="cur">预估 ¥</span>${o.est_price}${o.actual_price != null ? '<span class="cur"> · 实付 ¥' + o.actual_price + '</span>' : ''}</div>
        </div>
      </div>

      <div class="card">
        <div class="section-title" style="margin-top:0;">下单方</div>
        <div class="person">
          <div class="avatar">${esc((buyer.name || '?')[0])}</div>
          <div class="grow"><div class="bold">${esc(buyer.name)}</div>
            <div class="muted small">📍 ${esc(o.building)} · ${roomStr(buyer)}</div>
            ${btags.length ? '<div style="margin-top:6px;">' + chips(btags) + '</div>' : '<div class="muted small" style="margin-top:4px;">爱好未展示</div>'}
          </div>
        </div>
        ${runner ? `
        <div class="section-title">顺路方</div>
        <div class="person">
          <div class="avatar runner">${esc((runner.name || '?')[0])}</div>
          <div class="grow"><div class="bold">${esc(runner.name)}</div>
            <div class="muted small">📍 ${esc(o.building)} · ${roomStr(runner)}</div>
            ${rtags.length ? '<div style="margin-top:6px;">' + chips(rtags) + '</div>' : '<div class="muted small" style="margin-top:4px;">爱好未展示</div>'}
          </div>
        </div>` : ''}
      </div>

      <div class="card" style="margin-top:0;">${actionHtml}${demoHtml}</div>
    `;
  }

  function demo(title, inner) { return '<div class="demo-box"><div class="demo-title">' + title + '</div>' + inner + '</div>'; }

  function completedActions(o, buyer, runner, role) {
    const other = role === 'buyer' ? runner : buyer;
    const me = state.user;
    const myTags = visibleTags(me, o, true);
    const otherTags = visibleTags(other, o, true);
    const common = myTags.filter((t) => otherTags.includes(t));
    const thanked = state.thanks.some((t) => t.order_id === o.id && t.from_id === me.id);

    let html = '';
    html += '<div class="section-title" style="margin-top:0;">表达感谢（无评分，只有温暖）</div>';
    if (!thanked) {
      html += '<div class="btn-row"><button class="btn soft sm" data-action="thank" data-arg="感谢" data-id="' + o.id + '">🙏 感谢</button>' +
        '<button class="btn soft sm" data-action="thank" data-arg="点赞" data-id="' + o.id + '">👍 点赞</button>' +
        '<button class="btn soft sm" data-action="thank" data-arg="请喝奶茶" data-id="' + o.id + '">🧋 请喝奶茶</button></div>';
    } else {
      html += '<div class="status-banner done" style="margin-bottom:0;">已向对方表达感谢 🎉</div>';
    }

    const alreadyFriends = state.friends.some((f) => (f.a === me.id && f.b === other.id) || (f.a === other.id && f.b === me.id));
    if (alreadyFriends) {
      html += '<div class="status-banner done" style="margin-bottom:0;">你们已经是好朋友了 🤝</div>';
    } else if (common.length || otherTags.length) {
      html += '<div class="section-title">破冰 · 结缘</div>';
      html += '<div class="muted" style="margin-bottom:8px;">' + (common.length
        ? '你们都喜欢 <b>' + common.map(esc).join('、') + '</b>，想一起做点什么吗？'
        : '对方喜欢 ' + otherTags.map(esc).join('、') + '，认识一下？') + '</div>';
      html += '<button class="btn green" data-action="openInvite" data-id="' + o.id + '">发起邀约 🤝</button>';
    } else {
      html += '<div class="muted small" style="margin-top:10px;">双方都选择不展示爱好，彼此保留一点空间也很好 🌿</div>';
    }
    return html;
  }

  /* ---------------- 视图：消息 ---------------- */
  function renderMessages(app) {
    app.className = 'app pad-bottom';
    const me = state.user.id;
    const inInvites = state.invites.filter((i) => i.to_id === me && i.status === '待回应');
    const outInvites = state.invites.filter((i) => i.from_id === me);
    const gotThanks = state.thanks.filter((t) => t.to_id === me);

    let html = '<div class="section-title">收到的邀约</div>';
    html += inInvites.length ? inInvites.map((i) => {
      const from = getUser(i.from_id);
      return '<div class="msg-item"><div class="msg-ico">🤝</div><div class="grow">' +
        '<div><b>' + esc(from.name) + '</b> 想约你 <b>' + esc(i.type) + '</b></div>' +
        '<div class="muted small">' + esc(i.message || '') + '</div>' +
        '<div class="btn-row" style="margin-top:8px;"><button class="btn sm" data-action="respInvite" data-arg="accept" data-id="' + i.id + '">接受</button>' +
        '<button class="btn sm ghost" data-action="respInvite" data-arg="decline" data-id="' + i.id + '">婉拒</button></div>' +
        '</div></div>';
    }).join('') : '<div class="empty" style="padding:20px;">暂无邀约</div>';

    html += '<div class="section-title">收到的感谢</div>';
    html += gotThanks.length ? gotThanks.map((t) => {
      const from = getUser(t.from_id);
      return '<div class="msg-item"><div class="msg-ico">💛</div><div class="grow">' +
        '<b>' + esc(from.name) + '</b> 给你送来「' + esc(t.type) + '」' +
        (t.message ? '<div class="muted small">' + esc(t.message) + '</div>' : '') +
        '<div class="muted small">' + fmtDate(t.created_at) + '</div></div></div>';
    }).join('') : '<div class="empty" style="padding:20px;">完成带饭后，对方的感谢会出现在这里</div>';

    html += '<div class="section-title">我发出的邀约</div>';
    html += outInvites.length ? outInvites.map((i) => {
      const to = getUser(i.to_id);
      const st = { 待回应: '⏳ 等待回应', 已接受: '✅ 已接受', 已婉拒: '💤 已婉拒' }[i.status];
      return '<div class="msg-item"><div class="msg-ico">🤝</div><div class="grow"><div>约 <b>' + esc(to.name) + '</b> · ' + esc(i.type) + '</div><div class="muted small">' + st + '</div></div></div>';
    }).join('') : '<div class="empty" style="padding:20px;">完成带饭后可向对方发起邀约</div>';

    app.innerHTML = html;
  }

  /* ---------------- 视图：我的 ---------------- */
  function renderProfile(app) {
    app.className = 'app pad-bottom';
    const me = state.user;
    const myPosts = state.orders.filter((o) => o.buyer_id === me.id);
    const myRuns = state.orders.filter((o) => o.runner_id === me.id);
    const friendN = state.friends.filter((f) => f.a === me.id || f.b === me.id).length;

    const orderRow = (o) => {
      const s = stall(o.stall_id);
      const st = { 待接单: 'wait', 已接单: 'run', 已送达: 'run', 已完成: 'done', 已取消: 'cancel' }[o.status];
      return '<button class="list-row" data-action="open" data-id="' + o.id + '">' +
        '<div class="l-main"><div class="l-title">' + esc(s.name) + ' · ' + esc(o.items) + '</div>' +
        '<div class="l-sub">' + (o.buyer_id === me.id ? '我求带' : '我帮带') + ' · ' + esc(o.building) + ' ' + esc(o.room) + '</div></div>' +
        '<span class="badge ' + st + '">' + esc(o.status) + '</span><span class="arrow">›</span></button>';
    };

    app.innerHTML = `
      <div class="card" style="text-align:center;">
        <div class="avatar" style="width:64px;height:64px;font-size:26px;margin:4px auto;">${esc(me.nickname[0])}</div>
        <div style="font-size:17px;font-weight:800;margin-top:8px;">${esc(me.nickname)}</div>
        <div class="muted small">${esc(me.gender)}生 · ${esc(me.building)} · ${esc(me.room)} 宿舍</div>
        ${me.bio ? '<div class="muted small" style="margin-top:4px;">“' + esc(me.bio) + '”</div>' : ''}
        ${me.tags.length ? '<div style="margin-top:10px;">' + chips(me.tags) + '</div>' : ''}
        <div class="muted small" style="margin-top:8px;">爱好：${me.tag_visibility === 'always' ? '全程展示' : me.tag_visibility === 'never' ? '不展示' : '完成后展示'}</div>
      </div>

      <div class="friend-count">
        <div class="num">${friendN}</div>
        <div class="lab">通过带饭认识的好朋友 · 私密统计，不做排行</div>
      </div>

      ${state.friends.length ? `<div class="section-title">结缘卡片</div>` + state.friends.filter((f) => f.a === me.id || f.b === me.id).map((f) => {
        const other = getUser(f.a === me.id ? f.b : f.a);
        const s = f.stall_name;
        return '<div class="yuan-card"><div class="big">🎉</div><div class="title">和 ' + esc(other.name) + ' 结缘</div><div class="sub">第一次因为「' + esc(s) + '」相遇 · ' + fmtDate(f.created_at) + '</div></div>';
      }).join('') : ''}

      <div class="section-title">我发布的带饭 · ${myPosts.length}</div>
      ${myPosts.length ? myPosts.map(orderRow).join('') : '<div class="empty" style="padding:16px;">还没发过单</div>'}

      <div class="section-title">我接的单 · ${myRuns.length}</div>
      ${myRuns.length ? myRuns.map(orderRow).join('') : '<div class="empty" style="padding:16px;">还没接过单</div>'}

      <div class="divider"></div>
      <button class="list-row" data-action="settings"><div class="l-main"><div class="l-title">⚙️ 设置</div><div class="l-sub">标签可见性 · 相邻楼栋 · 重置演示数据</div></div><span class="arrow">›</span></button>
    `;
  }

  /* ---------------- 视图：设置 ---------------- */
  function renderSettings(app) {
    app.className = 'app';
    const me = state.user;
    app.innerHTML = `
      <div class="card">
        <div class="form-label" style="margin-top:0;">爱好的展示方式</div>
        <div class="radio-row" id="setVis">
          <label><input type="radio" name="setvis" value="after" ${me.tag_visibility === 'after' ? 'checked' : ''}><span class="opt">完成后展示</span></label>
          <label><input type="radio" name="setvis" value="always" ${me.tag_visibility === 'always' ? 'checked' : ''}><span class="opt">全程展示</span></label>
          <label><input type="radio" name="setvis" value="never" ${me.tag_visibility === 'never' ? 'checked' : ''}><span class="opt">不展示</span></label>
        </div>
        <div class="muted small" style="margin-top:8px;">决定你的兴趣标签何时、对谁可见。完成后展示 = 结缘惊喜。</div>
        <div class="form-label">相邻楼栋</div>
        <div class="row">
          <span class="grow muted small">显示相邻楼栋（${esc(state.adjacent)}，仍仅同性）的带饭订单</span>
          <button class="switch ${state.expandAdjacent ? 'on' : ''}" data-action="expand"></button>
        </div>
      </div>
      <button class="btn ghost danger" data-action="reset">重置全部演示数据</button>
      <div class="muted small" style="text-align:center;margin-top:12px;">数据保存在本机浏览器 localStorage</div>
    `;
    $('#setVis').addEventListener('change', () => {
      me.tag_visibility = $('input[name="setvis"]:checked').value;
      render();
      toast('已更新爱好展示方式');
    });
  }

  /* ---------------- 动作 ---------------- */
  function toast(msg) {
    const t = $('#toast');
    t.textContent = msg;
    t.classList.add('show');
    clearTimeout(t._t);
    t._t = setTimeout(() => t.classList.remove('show'), 2000);
  }
  function modal(html) {
    const root = $('#modalRoot');
    root.innerHTML = '<div class="modal">' + html + '</div>';
    root.classList.add('show');
  }
  function closeModal() { $('#modalRoot').classList.remove('show'); $('#modalRoot').innerHTML = ''; }

  function handle(action, id, arg) {
    const o = () => state.orders.find((x) => x.id === id);
    switch (action) {
      case 'tab': nav(arg); break;
      case 'back': back(); break;
      case 'mode': state.viewMode = arg; render(); break;
      case 'expand': state.expandAdjacent = !state.expandAdjacent; render(); toast(state.expandAdjacent ? '已扩展到相邻楼栋（仍仅同性）' : '已关闭相邻楼栋'); break;
      case 'open': nav('detail', id); break;
      case 'settings': nav('settings'); break;

      case 'onboard': doOnboard(); break;
      case 'submitPost': doPost(); break;
      case 'accept': doAccept(id); break;
      case 'deliver': doDeliver(id); break;
      case 'confirm': doConfirm(id); break;
      case 'cancel': doCancel(id, 'buyer'); break;
      case 'cancelRun': doCancel(id, 'runner'); break;
      case 'urge': toast('已提醒对方，请稍等 ⏰'); break;
      case 'thank': doThank(id, arg); break;
      case 'openInvite': openInviteModal(id); break;
      case 'sendInvite': doSendInvite(id); break;
      case 'respInvite': doRespondInvite(id, arg); break;

      case 'simAccept': simAccept(id); break;
      case 'simDeliver': simDeliver(id); break;
      case 'simConfirm': simConfirm(id); break;

      case 'reset': resetAll(); toast('已重置演示数据'); break;
    }
  }

  /* ---- 身份提交 ---- */
  function doOnboard() {
    const gender = $('input[name="gender"]:checked');
    const room = $('#room').value.trim();
    const nickname = $('#nickname').value.trim();
    const bio = $('#bio').value.trim();
    const tags = [...document.querySelectorAll('input[name="tags"]:checked')].map((c) => c.value);
    const vis = $('input[name="vis"]:checked').value;
    if (!gender) return toast('请选择性别');
    if (!room) return toast('请填写宿舍号');
    if (!nickname) return toast('请填写昵称');
    const g = GENDER_MAP[gender.value];
    state.gender = gender.value;
    state.building = g.building;
    state.adjacent = g.adjacent;
    state.user = { id: 'me', name: nickname, nickname, gender: gender.value, building: g.building, room, floor: room[0], tags, tag_visibility: vis, bio, flake: 0 };
    seedMock(gender.value);
    state.view = 'home';
    state.backStack = [];
    render();
    toast('欢迎来到 ' + g.building + ' 🏠');
  }

  /* ---- 发单 ---- */
  function doPost() {
    const stallId = $('#postStall').value;
    const items = $('#postItems').value.trim();
    const price = parseFloat($('#postPrice').value) || 0;
    const tip = parseInt($('input[name="tip"]:checked').value, 10) || 0;
    const room = $('#postRoom').value.trim();
    const time = $('#postTime').value.trim() || '12:00';
    const remark = $('#postRemark').value.trim();
    const showTags = $('#postShowTags').checked;
    if (!items) return toast('请填写菜品');
    if (!room) return toast('请填写宿舍号');
    const order = {
      id: 'u' + uid(), buyer_id: state.user.id, runner_id: null, building: state.building,
      floor: room[0], room, stall_id: stallId, items, est_price: price, actual_price: null,
      tip, expect_time: time, status: '待接单', remark, route: false, show_tags_after: showTags,
      created_at: Date.now(), accepted_at: null, delivered_at: null, finished_at: null,
    };
    state.orders.unshift(order);
    nav('detail', order.id);
    toast('发布成功，等待顺路伙伴 🍚');
  }

  /* ---- 接单 / 送达 / 确认 ---- */
  function doAccept(id) {
    const o = state.orders.find((x) => x.id === id);
    o.runner_id = state.user.id; o.status = '已接单'; o.accepted_at = Date.now();
    render(); toast('接单成功，去顺路带饭吧 🙋');
  }
  function doDeliver(id) {
    const o = state.orders.find((x) => x.id === id);
    o.status = '已送达'; o.delivered_at = Date.now();
    render(); toast('已标记送达，等对方确认 📍');
  }
  function doConfirm(id) {
    const o = state.orders.find((x) => x.id === id);
    modal(`
      <div class="m-title">确认收货并结算</div>
      <div class="form-label">实付饭钱（¥）</div>
      <input class="field" id="actualPrice" type="number" inputmode="decimal" value="${o.est_price}">
      <div class="muted small" style="margin:6px 2px 14px;">${o.actual_price ? '' : '与预估不一致时按实付线下多退少补'}${o.tip > 0 ? ' · 小费 ¥' + o.tip + ' 线下转给对方' : ''}</div>
      <button class="btn green" data-action="confirmOk" data-id="${id}">确认完成 ✅</button>
      <div style="height:10px;"></div>
      <button class="btn ghost" data-action="closeModal">取消</button>
    `);
  }
  function doConfirmOk(id) {
    const v = parseFloat($('#actualPrice').value);
    const o = state.orders.find((x) => x.id === id);
    o.actual_price = v || o.est_price;
    o.status = '已完成'; o.finished_at = Date.now();
    closeModal(); render();
    toast('订单完成，去表达感谢吧 🎉');
  }

  /* ---- 取消 ---- */
  function doCancel(id, by) {
    const o = state.orders.find((x) => x.id === id);
    if (by === 'runner') {
      o.runner_id = null; o.status = '待接单'; o.accepted_at = null;
      state.user.flake = (state.user.flake || 0) + 1;
      toast('已取消接单，订单退回待接单');
    } else {
      o.status = '已取消';
      if (o.accepted_at) state.user.flake = (state.user.flake || 0) + 1;
      toast(o.accepted_at ? '已取消，接单前取消无责，接单后记为一次爽约' : '已取消，无责');
    }
    render();
  }

  /* ---- 感谢 ---- */
  function doThank(id, type) {
    const o = state.orders.find((x) => x.id === id);
    const other = o.buyer_id === state.user.id ? o.runner_id : o.buyer_id;
    state.thanks.push({ id: uid(), order_id: id, from_id: state.user.id, to_id: other, type, message: '', created_at: Date.now() });
    render();
    toast(type === '请喝奶茶' ? '已请对方喝奶茶 🧋' : '已发送「' + type + '」💛');
  }

  /* ---- 邀约 ---- */
  function openInviteModal(id) {
    const o = state.orders.find((x) => x.id === id);
    const other = getUser(o.buyer_id === state.user.id ? o.runner_id : o.buyer_id);
    const common = visibleTags(state.user, o, true).filter((t) => visibleTags(other, o, true).includes(t));
    const sug = suggestType(common);
    modal(`
      <div class="m-title">邀约 ${esc(other.name)} 🤝</div>
      <div class="muted" style="text-align:center;margin-bottom:14px;">${common.length ? '你们都喜欢 <b>' + common.map(esc).join('、') + '</b>' : '一起认识一下'}</div>
      <div class="form-label">邀约类型</div>
      <div class="radio-row" id="invType">
        ${['开黑', '健身', '约饭', '自习', '其他'].map((t) => '<label><input type="radio" name="invtype" value="' + t + '" ' + (t === sug ? 'checked' : '') + '><span class="opt">' + t + '</span></label>').join('')}
      </div>
      <div class="form-label">留言（选填）</div>
      <input class="field" id="invMsg" placeholder="例如：晚上一起开黑？">
      <div style="height:14px;"></div>
      <button class="btn green" data-action="sendInvite" data-id="${id}">发送邀约</button>
      <div style="height:10px;"></div>
      <button class="btn ghost" data-action="closeModal">取消</button>
    `);
  }
  function suggestType(common) {
    for (const t of common) { const c = tagCat(t); if (c === '游戏') return '开黑'; if (c === '运动') return '健身'; if (c === '学习') return '自习'; if (c === '生活') return '约饭'; }
    return '约饭';
  }
  function doSendInvite(id) {
    const o = state.orders.find((x) => x.id === id);
    const other = o.buyer_id === state.user.id ? o.runner_id : o.buyer_id;
    const type = $('input[name="invtype"]:checked').value;
    const message = $('#invMsg').value.trim();
    state.invites.push({ id: uid(), from_id: state.user.id, to_id: other, order_id: id, type, message, status: '待回应', created_at: Date.now() });
    closeModal();
    toast('邀约已发出 🤝');
    nav('messages');
  }
  function doRespondInvite(id, accept) {
    const i = state.invites.find((x) => x.id === id);
    i.status = accept === 'accept' ? '已接受' : '已婉拒';
    if (accept === 'accept') {
      const o = state.orders.find((x) => x.id === i.order_id);
      const s = o ? stall(o.stall_id) : null;
      state.friends.push({ id: uid(), a: i.from_id, b: i.to_id, stall_name: s ? (s.canteen + ' · ' + s.name) : '带饭', created_at: Date.now() });
      const other = getUser(i.from_id);
      closeModal();
      nav('profile');
      setTimeout(() => modal('<div class="yuan-card"><div class="big">🎉</div><div class="title">你和 ' + esc(other.name) + ' 成为好朋友</div><div class="sub">结缘来源：' + (s ? esc(s.canteen + ' · ' + s.name) : '带饭') + '<br><button class="btn green" style="margin-top:16px;" data-action="closeModal">太棒了</button></div></div>'), 50);
      toast('你们成为了好朋友 🤝');
    } else {
      render();
      toast('已婉拒（不打扰，不影响之后的带饭）');
    }
  }

  /* ---- 模拟对方操作 ---- */
  function pickRunner() {
    const inB = state.students.filter((s) => s.building === state.building);
    return inB[Math.floor(Math.random() * inB.length)] || state.students[0];
  }
  function simAccept(id) {
    const o = state.orders.find((x) => x.id === id);
    const r = pickRunner();
    o.runner_id = r.id; o.status = '已接单'; o.accepted_at = Date.now();
    render(); toast(r.name + ' 接下了你的单 🙋');
  }
  function simDeliver(id) {
    const o = state.orders.find((x) => x.id === id);
    o.status = '已送达'; o.delivered_at = Date.now();
    render(); toast('对方已送达 📍');
  }
  function simConfirm(id) {
    const o = state.orders.find((x) => x.id === id);
    o.actual_price = o.est_price;
    o.status = '已完成'; o.finished_at = Date.now();
    const from = o.buyer_id;
    state.thanks.push({ id: uid(), order_id: id, from_id: from, to_id: state.user.id, type: '感谢', message: '谢谢帮我带饭！', created_at: Date.now() });
    render(); toast('下单方确认完成，并送来了感谢 💛');
  }

  /* ---------------- 事件绑定 ---------------- */
  document.addEventListener('click', (e) => {
    if (e.target.id === 'modalRoot') { closeModal(); return; }
    const el = e.target.closest('[data-action]');
    if (!el) return;
    const action = el.dataset.action;
    if (action === 'closeModal') { closeModal(); return; }
    if (action === 'confirmOk') { doConfirmOk(el.dataset.id); return; }
    handle(action, el.dataset.id, el.dataset.arg);
  });

  /* ---------------- 启动 ---------------- */
  state = load() || defaultState();
  if (!state.user) state.view = 'onboarding';
  render();
})();
