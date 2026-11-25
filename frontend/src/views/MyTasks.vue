<template>
  <div>
    <div class="page-head">
      <div>
        <h1>我的评审任务</h1>
        <p>系统已隐去申报人姓名与单位，仅展示材料内容；评分提交后不可修改</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div class="metrics" style="margin-bottom: 16px">
      <div class="metric"><div class="icon acc">待</div><div><div class="value nums">{{ stat.pending }}</div><div class="label">待评任务</div></div></div>
      <div class="metric"><div class="icon green">已</div><div><div class="value nums">{{ stat.done }}</div><div class="label">已完成</div></div></div>
      <div class="metric"><div class="icon blue">均</div><div><div class="value nums">{{ stat.avg }}</div><div class="label">我给分的均值</div></div></div>
      <div class="metric"><div class="icon">限</div><div><div class="value nums">{{ stat.deadline }}</div><div class="label">最近截止（天）</div></div></div>
    </div>

    <div class="tasks">
      <div v-for="t in rows" :key="t.taskId" class="task">
        <div class="tk-h">
          <span class="code">{{ t.appNo }}</span>
          <span class="pill" :class="TASK_STATUS[t.status]?.type">{{ TASK_STATUS[t.status]?.text }}</span>
        </div>
        <div class="tk-t">匿名申报材料 · {{ t.level }}</div>
        <div class="sub">{{ t.materialCount }} 项材料 · 申报职称 {{ t.title }}</div>
        <div class="tk-f">
          <span class="mini">{{ t.status === 1 ? '已提交评分' : `截止 ${t.endDate || '—'}` }}</span>
          <el-button :type="t.status === 0 ? 'primary' : 'default'" size="small" @click="go(t)">
            {{ t.status === 0 ? '开始评审' : '查看评分' }}
          </el-button>
        </div>
      </div>
    </div>
    <el-empty v-if="!rows.length" description="暂无评审任务" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import api from '../api'
import { TASK_STATUS } from '../utils/format'

const router = useRouter()
const rows = ref([])

const stat = computed(() => {
  const list = rows.value
  const pending = list.filter((t) => t.status === 0).length
  const done = list.filter((t) => t.status === 1)
  const avg = done.length ? (done.reduce((s, t) => s + Number(t.score || 0), 0) / done.length).toFixed(1) : '—'
  const dates = list.filter((t) => t.status === 0 && t.endDate).map((t) => new Date(t.endDate).getTime())
  const deadline = dates.length ? Math.max(0, Math.ceil((Math.min(...dates) - Date.now()) / 86400000)) : '—'
  return { pending, done: done.length, avg, deadline }
})

async function load() {
  rows.value = await api.myTasks({})
}

function go(t) {
  router.push(`/my-tasks/${t.taskId}`)
}

onMounted(load)
</script>

<style scoped>
.tasks { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
.task { background: #fff; border-radius: 10px; box-shadow: var(--shadow); padding: 16px; }
.tk-h { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.code { font-family: ui-monospace, monospace; font-size: 12px; color: var(--t3); letter-spacing: 0.5px; }
.tk-t { font-size: 15px; font-weight: 600; color: var(--t1); margin-bottom: 4px; }
.tk-f { display: flex; align-items: center; justify-content: space-between; margin-top: 14px; border-top: 1px solid #eff3f8; padding-top: 12px; }
.mini { font-size: 12px; color: var(--t3); }
</style>
