<template>
  <div>
    <div class="page-head">
      <div>
        <h1>评审结果汇总</h1>
        <p>分数汇总规则：去掉一个最高分与一个最低分后取平均，按平均分降序排名；公示后按名额确定通过名单</p>
      </div>
      <div class="right">
        <el-select v-model="noticeId" placeholder="选择批次" style="width: 300px" @change="load">
          <el-option v-for="n in notices" :key="n.id" :label="`${n.level} · ${n.title}`" :value="n.id" />
        </el-select>
        <el-button type="danger" :disabled="!noticeId" @click="publish">发起公示</el-button>
      </div>
    </div>

    <div class="metrics" style="margin-bottom: 16px">
      <div class="metric"><div class="icon">参</div><div><div class="value nums">{{ rows.length }}</div><div class="label">进入专家评审</div></div></div>
      <div class="metric"><div class="icon green">评</div><div><div class="value nums">{{ scoredCount }}</div><div class="label">已出评审结论</div></div></div>
      <div class="metric"><div class="icon acc">均</div><div><div class="value nums">{{ avgScore }}</div><div class="label">全体平均分</div></div></div>
      <div class="metric"><div class="icon blue">名</div><div><div class="value nums">{{ quota }}</div><div class="label">本批名额</div></div></div>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading">
        <el-table-column label="排名" width="70" align="center">
          <template #default="{ $index }">
            <span class="rank" :class="{ top: $index < 3 }">{{ $index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="申报人" min-width="180">
          <template #default="{ row }">
            <div class="avatar-cell">
              <img :src="row.teacherAvatar" alt="" />
              <div>
                <b style="color: var(--t1); font-weight: 500">{{ row.teacherName }}</b>
                <div class="sub">{{ row.collegeName }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="申报职称" width="100">
          <template #default="{ row }"><span class="pill brand">{{ row.title }}</span></template>
        </el-table-column>
        <el-table-column label="最终得分" width="110" align="right">
          <template #default="{ row }">
            <span style="color: var(--accent); font-weight: 600" class="nums">{{ formatScore(row.totalScore) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="评审进度" width="120">
          <template #default="{ row }">
            <span class="pill" :class="FINAL_STATUS[row.finalStatus]?.type">{{ FINAL_STATUS[row.finalStatus]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="学院" min-width="150" prop="collegeName" />
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">评分明细</el-button>
            <el-button link type="primary" @click="openProgress(row)">轨迹</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager"><span class="sub">共 {{ rows.length }} 条 · 按最终得分降序</span></div>
    </div>

    <el-drawer v-model="drawer" title="评分明细" size="640px">
      <template v-if="detail">
        <div class="row-flex" style="margin-bottom: 14px">
          <div>
            <b style="color: var(--t1)">{{ detail.application.teacherName }}</b>
            <div class="sub">{{ detail.application.collegeName }} · {{ detail.application.title }} · {{ detail.application.appNo }}</div>
          </div>
          <div style="margin-left: auto; text-align: right">
            <div class="sub">最终得分（去极值）</div>
            <div style="font-size: 24px; font-weight: 600; color: var(--accent)">{{ formatScore(detail.application.totalScore) }}</div>
          </div>
        </div>
        <el-table :data="detail.tasks" size="small">
          <el-table-column label="专家" width="100" prop="expertName" />
          <el-table-column label="领域" min-width="150" prop="fields" />
          <el-table-column label="分数" width="80" align="right">
            <template #default="{ row }">{{ formatScore(row.score) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="80">
            <template #default="{ row }">
              <span class="pill" :class="TASK_STATUS[row.status]?.type">{{ TASK_STATUS[row.status]?.text }}</span>
            </template>
          </el-table-column>
          <el-table-column label="意见" min-width="240" show-overflow-tooltip prop="comment" />
        </el-table>
      </template>
    </el-drawer>

    <el-dialog v-model="progressDlg" title="评审轨迹" width="560px">
      <div class="steps" style="margin-bottom: 14px">
        <div v-for="(s, i) in steps" :key="i" class="step-wrap">
          <div class="st" :class="{ done: s.state === 1, now: s.state === 2 }">
            <span class="dot-s">{{ s.state === 1 ? '✓' : i + 1 }}</span>{{ s.name }}
          </div>
          <div class="sub" style="margin: 4px 0 10px 30px">{{ s.time || '—' }}</div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'
import { FINAL_STATUS, TASK_STATUS, formatScore } from '../utils/format'

const notices = ref([])
const rows = ref([])
const noticeId = ref(null)
const loading = ref(false)
const drawer = ref(false)
const progressDlg = ref(false)
const detail = ref(null)
const steps = ref([])

const avgScore = computed(() => {
  const list = rows.value.filter((r) => r.totalScore !== null && r.totalScore !== undefined)
  if (!list.length) return '0.00'
  return (list.reduce((s, r) => s + Number(r.totalScore), 0) / list.length).toFixed(2)
})
const quota = computed(() => notices.value.find((n) => n.id === noticeId.value)?.quota || 0)
// 有 total_score 才算出结论：专家任务未全部完成时这条只是「评审中」
const scoredCount = computed(() => rows.value.filter((r) => r.totalScore !== null && r.totalScore !== undefined).length)

async function load() {
  if (!noticeId.value) return
  loading.value = true
  try {
    const data = await api.reviewResult({ noticeId: noticeId.value })
    rows.value = data.records
  } finally {
    loading.value = false
  }
}

async function openDetail(row) {
  detail.value = await api.reviewDetail(row.id)
  drawer.value = true
}

async function openProgress(row) {
  const data = await api.appProgress(row.id)
  steps.value = data.steps
  progressDlg.value = true
}

async function publish() {
  await ElMessageBox.confirm('公示后系统按名额将排名靠前的申报置为「通过」，本批次将结束，确认发起？', '发起公示', { type: 'warning' })
  const data = await api.reviewPublish({ noticeId: noticeId.value })
  ElMessage.success(`已公示：${data.total} 人参与排名，${data.passed} 人通过`)
  load()
}

onMounted(async () => {
  notices.value = await api.reviewNoticeList()
  const running = notices.value.find((n) => n.status === 2) || notices.value[0]
  noticeId.value = running?.id ?? null
  load()
})
</script>

<style scoped>
.step-wrap { border-left: 2px dashed #e3e8f0; padding-left: 16px; margin-left: 6px; position: relative; }
.step-wrap .st { border-left: none; }
</style>
