<template>
  <div>
    <div class="page-head">
      <div>
        <h1>专家抽取</h1>
        <p>按申报领域随机抽取 3–5 名专家，系统自动排除与申报人同单位的专家</p>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="noticeId" placeholder="评审批次" style="width: 260px" @change="loadApps">
          <el-option v-for="n in notices" :key="n.id" :label="`${n.level} · ${n.title}`" :value="n.id" />
        </el-select>
        <el-select v-model="appId" placeholder="选择待抽申报人" filterable style="width: 300px" @change="loadTasks">
          <el-option v-for="a in apps" :key="a.id"
            :label="`${a.teacherName} · ${a.collegeName} · ${a.title}`" :value="a.id" />
        </el-select>
        <el-input-number v-model="count" :min="3" :max="5" />
        <el-button type="danger" :loading="drawing" :disabled="!appId" @click="draw">随机抽取</el-button>
        <el-button :disabled="!appId || !tasks.length" @click="revoke">作废重抽</el-button>
      </div>

      <div class="split">
        <div>
          <div class="card-head">
            <h2>已抽中的专家</h2>
            <div class="right">{{ tasks.length ? `共 ${tasks.length} 位 · 已回避同单位` : '尚未抽取' }}</div>
          </div>
          <el-table :data="tasks" v-loading="loading" empty-text="请选择申报人后点击「随机抽取」">
            <el-table-column label="序号" width="60" align="center" prop="seq" />
            <el-table-column label="专家" min-width="160">
              <template #default="{ row }">
                <div class="avatar-cell">
                  <img :src="row.avatar" alt="" />
                  <div>
                    <b style="color: var(--t1); font-weight: 500">{{ row.expertName }}</b>
                    <div class="sub">{{ row.title }} · {{ row.fields }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="评分状态" width="100">
              <template #default="{ row }">
                <span class="pill" :class="TASK_STATUS[row.status]?.type">{{ TASK_STATUS[row.status]?.text }}</span>
              </template>
            </el-table-column>
            <el-table-column label="分数" width="90" align="right">
              <template #default="{ row }">{{ formatScore(row.score) }}</template>
            </el-table-column>
          </el-table>

          <div class="note">
            抽取规则：按「评审领域」匹配 → 排除申报人所属学院 → 排除已停用专家 → 随机取 3–5 人，并优先派给当前任务较少的专家。
            抽取结果落库后不可单条修改，如需调整请作废本次抽取后重新抽取。
          </div>
        </div>

        <div class="sidebox">
          <div class="card-head"><h2>专家库概览</h2></div>
          <div class="stat-line"><span>专家总数</span><b class="nums">{{ stat.total }}</b></div>
          <div class="stat-line"><span>可抽取</span><b class="nums">{{ stat.available }}</b></div>
          <div class="stat-line"><span>已停用</span><b class="nums">{{ stat.disabled }}</b></div>
          <div class="stat-line"><span>覆盖领域</span><b class="nums">{{ stat.fields }} 个</b></div>
          <div class="note">共 {{ stat.total }} 位专家。专家不得评审本单位申报人，抽取时系统自动回避。</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'
import { TASK_STATUS, formatScore } from '../utils/format'

const notices = ref([])
const apps = ref([])
const tasks = ref([])
const noticeId = ref(null)
const appId = ref(null)
const count = ref(5)
const drawing = ref(false)
const loading = ref(false)
const stat = reactive({ total: 0, available: 0, disabled: 0, fields: 0 })

async function loadApps() {
  appId.value = null
  tasks.value = []
  if (!noticeId.value) return
  const data = await api.appPage({ page: 1, size: 100, noticeId: noticeId.value, hrStatus: 1 })
  apps.value = data.records
}

async function loadTasks() {
  if (!appId.value) return
  loading.value = true
  try {
    tasks.value = await api.expertTasks(appId.value)
  } finally {
    loading.value = false
  }
}

async function draw() {
  drawing.value = true
  try {
    const picked = await api.expertDraw({ applicationId: appId.value, count: count.value })
    ElMessage.success(`已抽取 ${picked.length} 位专家`)
    await loadTasks()
  } finally {
    drawing.value = false
  }
}

async function revoke() {
  await ElMessageBox.confirm('作废后该申报的评审任务将全部删除，确认重新抽取？', '作废抽取', { type: 'warning' })
  await api.expertRevoke(appId.value)
  ElMessage.success('已作废')
  tasks.value = []
}

async function loadStat() {
  const data = await api.expertPage({ page: 1, size: 100 })
  const list = data.records
  stat.total = data.total
  stat.available = list.filter((e) => e.available === 1).length
  stat.disabled = list.filter((e) => e.available === 0).length
  stat.fields = new Set(list.map((e) => e.fields)).size
}

onMounted(async () => {
  notices.value = await api.reviewNoticeList()
  const running = notices.value.find((n) => n.status === 2) || notices.value[0]
  noticeId.value = running?.id ?? null
  await loadApps()
  await loadStat()
})
</script>

<style scoped>
.split { display: grid; grid-template-columns: 1fr 280px; gap: 22px; }
.note { font-size: 12px; color: var(--t3); line-height: 20px; background: #f7f9fc; border-radius: 8px; padding: 10px 12px; margin-top: 14px; }
.sidebox { border-left: 1px solid var(--line); padding-left: 20px; }
.stat-line { display: flex; justify-content: space-between; align-items: center; height: 34px; border-bottom: 1px dashed #eff3f8; font-size: 13px; color: var(--t3); }
.stat-line b { color: var(--t1); font-size: 15px; }
</style>
