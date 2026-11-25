<template>
  <div v-loading="loading">
    <div class="page-head">
      <div>
        <h1>盲审打分</h1>
        <p>匿名材料 {{ data.appNo || '' }} · 申报职称：{{ data.title || '' }}</p>
      </div>
      <div class="right">
        <el-button @click="back">返回任务列表</el-button>
        <el-button type="danger" :disabled="data.status === 1" @click="submit">提交评分</el-button>
      </div>
    </div>

    <div class="card" style="margin-bottom: 16px">
      <div class="blind">
        <div><span class="mini">申报编号</span><b>{{ data.appNo }}</b></div>
        <div><span class="mini">申报职称</span><b>{{ data.title }}</b></div>
        <div><span class="mini">材料数量</span><b>{{ (data.items || []).length }} 项</b></div>
        <div><span class="mini">任务状态</span><b>{{ data.status === 1 ? '已提交' : '待评' }}</b></div>
        <div class="blind-note">为保障公平，申报人姓名、单位与导师信息已隐去</div>
      </div>
    </div>

    <div style="display: grid; grid-template-columns: 1.25fr 1fr; gap: 16px">
      <div class="card">
        <div class="card-head"><h2>材料清单</h2><div class="right">按类别归集</div></div>
        <el-table :data="data.items || []" size="small">
          <el-table-column label="类别" width="76">
            <template #default="{ row }"><span class="pill default">{{ row.category }}</span></template>
          </el-table-column>
          <el-table-column label="名称" min-width="220">
            <template #default="{ row }">
              <div class="title-cell">{{ row.title }}<div class="sub">{{ row.detail }}</div></div>
            </template>
          </el-table-column>
          <el-table-column label="封面" width="80">
            <template #default="{ row }"><img class="thumb" :src="row.cover" alt="" /></template>
          </el-table-column>
        </el-table>
      </div>

      <div class="card">
        <div class="card-head"><h2>分项评分</h2><div class="right">权重合计 100 分</div></div>
        <el-table :data="dims" size="small">
          <el-table-column label="评分维度" min-width="160">
            <template #default="{ row }">
              <div>{{ row.name }}<div class="sub">{{ row.desc }}</div></div>
            </template>
          </el-table-column>
          <el-table-column label="权重" width="70" align="center">
            <template #default="{ row }">{{ row.weight }}</template>
          </el-table-column>
          <el-table-column label="得分" width="92" align="center">
            <template #default="{ row }">
              <el-input-number v-model="row.score" :min="0" :max="row.weight" :step="0.5" size="small" controls-position="right" :disabled="data.status === 1" />
            </template>
          </el-table-column>
        </el-table>

        <div style="margin-top: 14px">
          <div class="mini" style="margin-bottom: 6px">评审意见（不少于 10 字）</div>
          <el-input v-model="comment" type="textarea" :rows="4" :disabled="data.status === 1"
            placeholder="请说明对申报人学术水平、教学与科研工作的整体评价" />
        </div>

        <div class="total">
          <span>总分</span>
          <b class="nums">{{ totalScore }}</b>
          <span class="mini">（按权重自动汇总，提交后不可修改）</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const data = reactive({})
const comment = ref('')
const dims = reactive([
  { name: '学术水平与影响力', weight: 30, score: 24, desc: '论文层次、引用与学术兼职' },
  { name: '教学工作量与质量', weight: 25, score: 21, desc: '年均课时、教学评价排名' },
  { name: '科研项目与经费', weight: 25, score: 20, desc: '主持项目级别、到账经费' },
  { name: '获奖与社会服务', weight: 20, score: 16, desc: '省部级奖项、行业服务' }
])

const totalScore = computed(() => dims.reduce((s, d) => s + Number(d.score || 0), 0).toFixed(1))

async function load() {
  loading.value = true
  try {
    const d = await api.taskDetail(route.params.id)
    Object.assign(data, d)
    comment.value = d.comment || ''
    if (d.dimensionScores) {
      try {
        const arr = JSON.parse(d.dimensionScores)
        const list = Array.isArray(arr) ? arr : arr.dims || []
        list.forEach((it, i) => {
          if (dims[i]) dims[i].score = Number(it.score)
        })
      } catch (e) {
        // 分项分解析失败时保留默认值
      }
    }
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!comment.value || comment.value.trim().length < 10) {
    ElMessage.warning('评审意见不少于 10 个字')
    return
  }
  await ElMessageBox.confirm('提交后评分不可修改，确认提交？', '提交评分', { type: 'warning' })
  await api.reviewSubmit({
    taskId: route.params.id,
    score: totalScore.value,
    dimensionScores: JSON.stringify(dims.map((d) => ({ name: d.name, weight: d.weight, score: d.score }))),
    comment: comment.value
  })
  ElMessage.success('评分已提交')
  router.push('/my-tasks')
}

function back() {
  router.push('/my-tasks')
}

onMounted(load)
</script>

<style scoped>
.blind { display: flex; gap: 36px; align-items: center; }
.blind .mini { display: block; font-size: 12px; color: var(--t3); margin-bottom: 2px; }
.blind b { font-size: 15px; color: var(--t1); font-weight: 600; }
.blind-note { margin-left: auto; font-size: 12px; color: var(--accent); background: var(--accent-100); padding: 6px 12px; border-radius: 14px; }
.total { display: flex; align-items: center; gap: 10px; margin-top: 14px; border-top: 1px solid #eff3f8; padding-top: 14px; }
.total b { font-size: 26px; color: var(--accent); }
.mini { font-size: 12px; color: var(--t3); }
</style>
