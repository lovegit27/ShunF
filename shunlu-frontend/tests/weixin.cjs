// Run with node --test tests/weixin.cjs after building mp-weixin and H5.
const test = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')
const ts = require('typescript')
const vue = require('vue')
const read = path => fs.readFileSync(path, 'utf8')
const wxDir = 'dist/build/mp-weixin/'

function execute(source, imports = {}, uni = {}) {
  const exports = {}
  const js = ts.transpileModule(source, {
    compilerOptions: { target: ts.ScriptTarget.ES2020, module: ts.ModuleKind.CommonJS },
  }).outputText
  vm.runInNewContext(js, { exports, uni, require: name => imports[name], setTimeout, clearTimeout })
  return exports
}
const campus = execute(read('src/weixin/campus.ts'))

test('送达时间补零，跨日不生成错误的今天时间', () => {
  const time = (h,m) => new Date(2026, 0, 1, h, m)
  assert.equal(campus.deliveryTime(20, time(8,45)), '09:05')
  assert.equal(campus.deliveryTime(30, time(23,29)), '23:59')
  assert.equal(campus.deliveryTime(30, time(23,30)), '')
  assert.equal(campus.mealName(18), '晚饭')
})

test('列表仅显示楼层，分享不包含个人信息', () => {
  assert.equal(campus.dormFloor('1203'), '12楼')
  assert.equal(campus.dormFloor('5楼'), '5楼')
  assert.equal(campus.dormFloor('宿舍 508'), '')
  const card = campus.campusShare()
  assert.equal(card.path, '/pages/login/login')
  assert.equal(card.imageUrl, '/static/mp-weixin/invite.png')
  assert.ok(fs.existsSync(wxDir + card.imageUrl))
})

test('微信产物含分享、下拉刷新和快捷发单，H5 不含这些改动', () => {
  const page = name => wxDir + 'pages/' + name + '/' + name
  assert.ok(JSON.parse(read(page('index') + '.json')).enablePullDownRefresh)
  for (const name of ['profile', 'index']) {
    assert.match(read(page(name) + '.wxml'), /open-type="share"/)
    assert.match(read(page(name) + '.js'), /onShareAppMessage/)
  }
  assert.match(read(page('post') + '.wxml'), /再吃一次/)
  assert.equal(fs.existsSync('dist/build/h5/static/mp-weixin'), false)
  const assets = 'dist/build/h5/assets/'
  for (const name of fs.readdirSync(assets).filter(n => n.endsWith('.js'))) {
    assert.doesNotMatch(read(assets + name), /再吃一次|邀请室友|mp-weixin\/invite|带饭广场/)
  }
})

// Exercise the actual Vue setup functions with controlled lifecycle and API responses.
function setup(name, exposed, api) {
  const hooks = {}
  const userStore = { user: { id: 1, building: '4栋', room: '512' }, token: 'test', isLogin: () => true }
  const source = read('src/pages/' + name + '/' + name + '.vue').split('<script setup lang="ts">')[1]
    .split('</script>')[0].replace(/\/\/ #ifndef MP-WEIXIN[\s\S]*?\/\/ #endif/g, '')
  const state = { confirm: false }
  const result = execute(source + '\nexport { ' + exposed + ' }', {
    vue, '../../api/index': api, '../../stores/user': { userStore },
    '../../weixin/campus': { ...campus, deliveryTime: m => m ? '12:30' : '12:00', confirmStep: async () => state.confirm },
    '@dcloudio/uni-app': new Proxy({}, { get: (_, k) => fn => { hooks[k] = fn } }),
  }, { showToast() {}, navigateTo() {}, $on() {}, stopPullDownRefresh() {} })
  return { ...result, hooks, state }
}

test('发单取消保留输入，连点只发布一次，再吃一次不带宿舍和备注', async () => {
  const posted = []
  const p = setup('post', 'form, submit, repeatMeal, tipIndex', {
    getStalls: async () => [{ id: 5, name: '面馆', canteen: '一食堂' }],
    createOrder: async data => { posted.push(data); return { id: 7 } },
  })
  await p.hooks.onLoad()
  p.hooks.onShow()
  Object.assign(p.form.value, { items: '小面', room: '605', remark: '少盐' })
  p.tipIndex.value = 2
  await p.submit()
  assert.equal(posted.length, 0)
  assert.equal(p.form.value.items, '小面')
  p.state.confirm = true
  await Promise.all([p.submit(), p.submit()])
  assert.equal(posted.length, 1)
  assert.equal(posted[0].tip, 2)
  p.repeatMeal()
  assert.equal(p.form.value.items, '小面')
  assert.equal(p.form.value.room + p.form.value.remark, '')
  assert.equal(p.tipIndex.value, 0)
})

test('食堂筛选和搜索可叠加，按送达时间排序', () => {
  const p = setup('index', 'list, board, query, canteen, viewMode, resetFilters', {})
  p.list.value = [
    { canteen: '一食堂', items: '面', expectTime: '12:10' },
    { canteen: '二食堂', items: '面', expectTime: '12:05' },
    { canteen: '一食堂', items: '饭', expectTime: '12:00' },
  ]
  p.canteen.value = '一食堂'
  p.query.value = '面'
  assert.equal(p.board.value.length, 1)
  p.resetFilters()
  p.viewMode.value = 'run'
  assert.equal(p.board.value[0].items, '饭')
})

test('接单时取消或状态变化不发请求，重复点击仅接单一次', async () => {
  let calls = 0
  const p = setup('order', 'order, acceptMeal', {
    acceptOrder: async () => { calls++; return { status: '已接单' } },
  })
  p.order.value = { status: '待接单', room: '5楼' }
  await p.acceptMeal()
  p.state.confirm = true
  const pending = p.acceptMeal()
  p.order.value.status = '已取消'
  await pending
  assert.equal(calls, 0)
  p.order.value.status = '待接单'
  await Promise.all([p.acceptMeal(), p.acceptMeal()])
  assert.equal(calls, 1)
})

test('注册楼栋与服务端支持范围一致，必须主动选择', () => {
  const p = setup('register', 'dorms, chooseDorm, gender, building, expanded', {})
  assert.equal(p.building.value, '')
  assert.equal(p.expanded.value, false)
  assert.equal(p.dorms.map(d => d.name).join(','), '3栋,4栋,7栋,8栋')
  for (const dorm of p.dorms) {
    p.chooseDorm(dorm)
    assert.equal(p.building.value, dorm.name)
    assert.equal(p.gender.value, ['3栋','4栋'].includes(dorm.name) ? '男' : '女')
  }
})
