<template>
  <div class="dash">
    <div class="page-head">
      <div>
        <h1>评审工作台</h1>
        <p>2026 年度教师职称评审 · 第一批 · 数据截至 {{ today }}</p>
      </div>
      <div class="right">
        <el-button v-if="canPublish" type="primary" @click="publish">发布评审通知</el-button>
      </div>
    </div>

    <div class="metrics">
      <div class="metric"><div class="icon">报</div><div><div class="value nums">{{ ov.total || 0 }}</div><div class="label">本批申报总数</div></div></div>
      <div class="metric"><div class="icon blue">审</div><div><div class="value nums">{{ ov.collegePassed || 0 }}</div><div class="label">学院初审通过</div></div></div>
      <div class="metric"><div class="icon acc">专</div><div><div class="value nums">{{ ov.expertAvailable || 0 }}</div><div class="label">可抽评审专家</div></div></div>
      <div class="metric"><div class="icon green">评</div><div><div class="value nums">{{ ov.taskDone || 0 }}</div><div class="label">已完成打分</div></div></div>
    </div>

    <div class="grid g3">
      <div class="chart-card">
        <h3>各月申报量</h3>
        <div class="hint">按提交时间统计</div>
        <div ref="c1" class="chart"></div>
      </div>
      <div class="chart-card">
        <h3>审核阶段分布</h3>
        <div class="hint">当前材料所处节点</div>
        <div ref="c2" class="chart"></div>
      </div>
      <div class="chart-card">
        <h3>申报职称级别</h3>
        <div class="hint">正高 / 副高 / 中级</div>
        <div ref="c3" class="chart"></div>
      </div>
    </div>

    <div class="grid g3">
      <div class="chart-card">
        <h3>各学院初审通过率</h3>
        <div class="hint">低于 60% 需重点跟进</div>
        <div ref="c4" class="chart"></div>
      </div>
      <div class="chart-card">
        <h3>专家评分分布</h3>
        <div class="hint">去极值后得分区间</div>
        <div ref="c5" class="chart"></div>
      </div>
      <div class="chart-card">
        <h3>专家工作量</h3>
        <div class="hint">承担任务数 Top 6</div>
        <div ref="c6" class="chart"></div>
      </div>
    </div>

    <div class="chart-card wide">
      <h3>评审进度</h3>
      <div class="hint">专家打分完成情况 · 已完成 {{ ov.taskDone || 0 }} / {{ ov.taskTotal || 0 }} 份任务</div>
      <div ref="c7" class="chart short"></div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import api from '../api'
import { role } from '../store/user'

const ov = reactive({})
const charts = []
const c1 = ref(null); const c2 = ref(null); const c3 = ref(null)
const c4 = ref(null); const c5 = ref(null); const c6 = ref(null); const c7 = ref(null)
const canPublish = computed(() => ['admin', 'hr'].includes(role()))
const today = new Date().toISOString().slice(0, 10)

const AXIS = {
  axisLine: { lineStyle: { color: '#e3e8f0' } },
  axisLabel: { color: '#77839a', fontSize: 11 },
  splitLine: { lineStyle: { color: '#f0f3f8' } }
}

function mount(el, option) {
  if (!el) return
  const c = echarts.init(el)
  c.setOption(option)
  charts.push(c)
}

function draw(data) {
  const months = (data.monthStat || []).map((m) => m.ym)
  mount(c1.value, {
    grid: { left: 34, right: 8, top: 16, bottom: 22 },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: months, ...AXIS },
    yAxis: { type: 'value', ...AXIS },
    series: [{ type: 'bar', data: (data.monthStat || []).map((m) => m.cnt), barWidth: 16, itemStyle: { color: '#2b4c7e', borderRadius: [3, 3, 0, 0] } }]
  })

  const stages = data.stageStat || []
  mount(c2.value, {
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { color: '#77839a', fontSize: 11 } },
    series: [{
      type: 'pie', radius: ['46%', '70%'], center: ['50%', '44%'],
      label: { show: true, position: 'center', formatter: () => `${data.total || 0}\n申报总数`, color: '#17202e', fontSize: 13, lineHeight: 20 },
      data: stages.map((s, i) => ({ name: s.stage, value: s.cnt, itemStyle: { color: ['#2b4c7e', '#b23a48', '#cbd6e6', '#c98a18', '#2f7d5f', '#5b4a7a'][i % 6] } }))
    }]
  })

  const titles = data.titleStat || []
  mount(c3.value, {
    grid: { left: 60, right: 24, top: 12, bottom: 18 },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'value', ...AXIS },
    yAxis: { type: 'category', data: titles.map((t) => t.title), ...AXIS },
    series: [{ type: 'bar', data: titles.map((t) => t.cnt), barWidth: 14, itemStyle: { color: '#b23a48', borderRadius: [0, 3, 3, 0] } }]
  })

  const colleges = (data.collegeStat || []).slice(0, 6)
  mount(c4.value, {
    grid: { left: 92, right: 40, top: 10, bottom: 18 },
    tooltip: { trigger: 'axis', valueFormatter: (v) => v + '%' },
    xAxis: { type: 'value', max: 100, ...AXIS },
    yAxis: { type: 'category', data: colleges.map((c) => c.collegeName), ...AXIS },
    series: [{
      type: 'bar', barWidth: 12, itemStyle: { color: '#2b4c7e', borderRadius: [0, 3, 3, 0] },
      label: { show: true, position: 'right', formatter: '{c}%', color: '#77839a', fontSize: 11 },
      data: colleges.map((c) => (c.total ? Math.round((c.passed / c.total) * 100) : 0))
    }]
  })

  const scores = data.scoreStat || []
  mount(c5.value, {
    grid: { left: 34, right: 10, top: 16, bottom: 22 },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: scores.map((s) => `${s.bucket}-${Number(s.bucket) + 9}`), ...AXIS },
    yAxis: { type: 'value', ...AXIS },
    series: [{ type: 'line', smooth: true, symbolSize: 6, data: scores.map((s) => s.cnt), itemStyle: { color: '#b23a48' }, areaStyle: { color: 'rgba(178,58,72,.08)' } }]
  })

  const experts = (data.expertStat || []).slice(0, 6)
  mount(c6.value, {
    grid: { left: 68, right: 30, top: 10, bottom: 18 },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'value', ...AXIS },
    yAxis: { type: 'category', data: experts.map((e) => e.expertName), ...AXIS },
    series: [{
      type: 'bar', barWidth: 12, itemStyle: { color: '#5b4a7a', borderRadius: [0, 3, 3, 0] },
      label: { show: true, position: 'right', color: '#77839a', fontSize: 11 },
      data: experts.map((e) => e.cnt)
    }]
  })

  const done = Number(data.taskDone || 0)
  const total = Number(data.taskTotal || 1)
  mount(c7.value, {
    grid: { left: 10, right: 30, top: 10, bottom: 6 },
    xAxis: { type: 'value', max: total, show: false },
    yAxis: { type: 'category', data: ['评审任务'], show: false },
    series: [{
      type: 'bar', barWidth: 18, stack: 'a',
      data: [done], itemStyle: { color: '#2b4c7e', borderRadius: [3, 0, 0, 3] },
      label: { show: true, position: 'insideRight', formatter: `${done} 份已评`, color: '#fff', fontSize: 11 }
    }, {
      type: 'bar', barWidth: 18, stack: 'a',
      data: [total - done], itemStyle: { color: '#e8eef8', borderRadius: [0, 3, 3, 0] }
    }]
  })
}

async function load() {
  const data = await api.statsOverview()
  Object.assign(ov, data)
  await nextTick()
  draw(data)
}

async function publish() {
  ElMessage.info('请在「评审通知」中新建通知，随后在「结果汇总」发起公示')
}

function resize() {
  charts.forEach((c) => c.resize())
}

onMounted(() => {
  load()
  window.addEventListener('resize', resize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  charts.forEach((c) => c.dispose())
})
</script>

<style scoped>
.dash { height: 100%; display: flex; flex-direction: column; }
.page-head { margin-bottom: 12px; }
.grid { display: grid; gap: 12px; }
.g3 { grid-template-columns: repeat(3, 1fr); margin-bottom: 12px; }
.chart-card { background: #fff; border-radius: 10px; box-shadow: var(--shadow); padding: 12px 14px; }
.chart-card h3 { margin: 0; font-size: 14px; font-weight: 600; color: var(--t1); }
.chart-card .hint { font-size: 11px; color: var(--t3); margin-bottom: 4px; }
.chart { height: 168px; width: 100%; }
.chart.short { height: 58px; }
.wide { margin-top: 0; }
</style>
