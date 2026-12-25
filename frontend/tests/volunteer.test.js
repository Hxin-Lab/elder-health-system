import test from 'node:test'
import assert from 'node:assert/strict'
import { effectScope } from 'vue'
import { useTaskList } from '../src/composables/useTaskList.js'
import { createVolunteerService } from '../src/utils/volunteerService.js'
import { serviceTypeLabel, serviceTypeOptions } from '../src/utils/serviceType.js'
import { formatElapsedTime } from '../src/utils/date.js'

const page = (id, total = 25) => ({ data: { records: [{ id }], total } })
const deferred = () => {
  let resolve, reject
  const promise = new Promise((yes, no) => { resolve = yes; reject = no })
  return { promise, resolve, reject }
}

test('翻页保留页码，筛选重置页码', async () => {
  const pages = []
  const list = useTaskList(async params => { pages.push(params.page); return page(20) }, assert.fail)
  list.pagination.page = 2
  await list.fetchTasks()
  assert.equal(list.tasks.value[0].id, 20)
  assert.equal(list.total.value, 25)
  await list.resetTasks()
  assert.deepEqual(pages, [2, 1])
  assert.equal(list.loading.value, false)
})

test('最后一页任务移走后回到有效页码', async () => {
  const pages = []
  const list = useTaskList(async params => { pages.push(params.page); return page(1, 12) }, assert.fail)
  list.pagination.page = 2
  await list.fetchTasks()
  assert.deepEqual(pages, [2, 1])
  assert.equal(list.pagination.page, 1)
  assert.equal(list.loading.value, false)
})

test('快速切换标签，较早的响应不覆盖最新列表', async () => {
  const first = deferred(), second = deferred()
  let count = 0
  const list = useTaskList(() => (++count === 1 ? first : second).promise, assert.fail)
  const a = list.fetchTasks(), b = list.resetTasks()
  second.resolve(page(2)); await b
  first.resolve(page(1)); await a
  assert.equal(list.tasks.value[0].id, 2)
})

test('过时的请求失败不弹错误，也不提前结束当前加载', async () => {
  const first = deferred(), second = deferred()
  let count = 0
  const errors = []
  const list = useTaskList(() => (++count === 1 ? first : second).promise, e => errors.push(e.message))
  const a = list.fetchTasks(), b = list.fetchTasks()
  first.reject(new Error('过时错误')); await a
  assert.equal(list.loading.value, true)
  assert.deepEqual(errors, [])
  second.reject(new Error('当前错误')); await b
  assert.equal(list.loading.value, false)
  assert.deepEqual(errors, ['当前错误'])
})

test('离开页面后忽略在途响应', async () => {
  const response = deferred(), scope = effectScope()
  const list = scope.run(() => useTaskList(() => response.promise, assert.fail))
  const pending = list.fetchTasks()
  scope.stop(); response.resolve(page(3)); await pending
  assert.deepEqual(list.tasks.value, [])
})

test('未选照片可以签到；照片上传成功后带 URL 签退', async () => {
  const calls = []
  const service = createVolunteerService({ post: async (...args) => {
    calls.push(args)
    return { code: 200, data: { url: '/photos/test.png' } }
  } })
  await service.submitAttendance(10, 'checkin', null)
  assert.equal(calls[0][0], '/api/volunteer/service/10/checkin')
  assert.deepEqual(calls[0][2], { params: {} })
  const raw = new Blob(['photo'], { type: 'image/png' })
  await service.submitAttendance(10, 'checkout', { raw })
  assert.equal(calls[1][0], '/api/common/file/upload')
  assert.equal(calls[1][1].get('dir'), 'service')
  assert.deepEqual(calls[2][2], { params: { photo: '/photos/test.png' } })
})

test('非图片、超大图片、无效操作均不发起请求', async () => {
  const service = createVolunteerService({ post: () => assert.fail('不应发送请求') })
  await assert.rejects(service.submitAttendance(1, 'checkin', { type: 'text/plain', size: 1 }), /图片文件/)
  await assert.rejects(service.submitAttendance(1, 'checkin', { type: 'image/png', size: 10 * 1024 * 1024 + 1 }), /10MB/)
  await assert.rejects(service.submitAttendance(1, 'delete', null), /无效/)
})

test('上传失败或未返回 URL 时阻止签到', async () => {
  const photo = new Blob(['photo'], { type: 'image/png' })
  for (const result of [null, { data: {} }]) {
    const calls = []
    const service = createVolunteerService({ post: async url => {
      calls.push(url)
      if (result === null) throw new Error('网络错误')
      return result
    } })
    await assert.rejects(service.submitAttendance(1, 'checkin', photo), /网络错误|上传失败/)
    assert.deepEqual(calls, ['/api/common/file/upload'])
  }
})

test('异常描述统一去空白并限制长度', async () => {
  const calls = []
  const service = createVolunteerService({ post: async (...args) => calls.push(args) })
  assert.throws(() => service.reportAnomaly(2, '   '), /填写/)
  assert.throws(() => service.reportAnomaly(2, '字'.repeat(1001)), /1000/)
  await service.reportAnomaly(2, '  长者不在家  ')
  assert.deepEqual(calls, [['/api/volunteer/service/2/anomaly', null, { params: { desc: '长者不在家' } }]])
})

test('统一选项兼容历史服务类型的显示', () => {
  assert.equal(new Set(serviceTypeOptions.map(x => x.value)).size, serviceTypeOptions.length)
  for (const [old, current] of [['ERRAND', 'SHOPPING'], ['ACCOMPANY', 'ESCORT'], ['CLEANING', 'CLEAN']]) {
    assert.equal(serviceTypeLabel(old), serviceTypeLabel(current))
    assert.ok(serviceTypeOptions.some(option => option.value === current))
  }
})

test('服务计时处理跨小时、无记录和时间倒置', () => {
  assert.equal(formatElapsedTime('2026-12-01T08:00:00', '2026-12-01T09:02:03'), '01:02:03')
  assert.equal(formatElapsedTime(null, Date.now()), '00:00:00')
  assert.equal(formatElapsedTime('无效时间', Date.now()), '00:00:00')
  assert.equal(formatElapsedTime('2026-12-01T10:00:00', '2026-12-01T09:00:00'), '00:00:00')
})
