<template>
  <div>
    <div class="page-head">
      <div>
        <h1>人事复审</h1>
        <p>学院初审通过的材料进入人事处复审，可勾选批量通过；异常件需抽查原件</p>
      </div>
      <div class="right">
        <el-button :disabled="!selection.length" @click="batch(false)">批量退回</el-button>
        <el-button type="primary" :disabled="!selection.length" @click="batch(true)">批量通过</el-button>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="query.noticeId" placeholder="全部批次" clearable>
          <el-option v-for="n in notices" :key="n.id" :label="`${n.level} · ${n.title}`" :value="n.id" />
        </el-select>
        <el-select v-model="query.hrStatus" placeholder="全部状态" clearable>
          <el-option v-for="(v, k) in AUDIT_STATUS" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <el-input v-model="query.kw" placeholder="申报人姓名 / 申报编号" clearable style="width: 220px" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" @selection-change="(v) => (selection = v)">
        <el-table-column type="selection" width="44" />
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
        <el-table-column label="提交时间" width="170" prop="submitTime" />
        <el-table-column label="学院结论" width="120">
          <template #default="{ row }">
            <span class="pill" :class="AUDIT_STATUS[row.collegeStatus]?.type">{{ AUDIT_STATUS[row.collegeStatus]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="学院意见" min-width="220" show-overflow-tooltip prop="collegeOpinion" />
        <el-table-column label="复审状态" width="100">
          <template #default="{ row }">
            <span class="pill" :class="AUDIT_STATUS[row.hrStatus]?.type">{{ AUDIT_STATUS[row.hrStatus]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="156">
          <template #default="{ row }">
            <el-button v-if="row.collegeStatus === 1 && row.hrStatus === 0" link type="primary" @click="openAudit(row)">复审</el-button>
            <el-button link type="primary" @click="openDetail(row)">评分明细</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dlg" title="人事复审" width="520px">
      <el-form label-width="80px">
        <el-form-item label="申报人"><span>{{ current.teacherName }} · {{ current.collegeName }} · {{ current.title }}</span></el-form-item>
        <el-form-item label="复审结论" required>
          <el-radio-group v-model="audit.pass">
            <el-radio :value="true">原件抽查一致，同意进入专家评审</el-radio>
            <el-radio :value="false">材料存疑，退回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="复审意见">
          <el-input v-model="audit.opinion" type="textarea" :rows="4" placeholder="退回时必须说明原因（至少 5 字）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">提交</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawer" title="评分明细" size="640px">
      <template v-if="reviewData">
        <div class="row-flex" style="margin-bottom: 14px">
          <div>
            <b style="color: var(--t1)">{{ reviewData.application.teacherName }}</b>
            <div class="sub">{{ reviewData.application.collegeName }} · {{ reviewData.application.title }} · {{ reviewData.application.appNo }}</div>
          </div>
          <div style="margin-left: auto; text-align: right">
            <div class="sub">最终得分（去极值）</div>
            <div style="font-size: 24px; font-weight: 600; color: var(--accent)">{{ formatScore(reviewData.application.totalScore) }}</div>
          </div>
        </div>
        <el-table :data="reviewData.tasks" size="small">
          <el-table-column label="专家" width="100" prop="expertName" />
          <el-table-column label="领域" min-width="140" prop="fields" />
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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'
import { AUDIT_STATUS, TASK_STATUS, formatScore } from '../utils/format'

const rows = ref([])
const total = ref(0)
const notices = ref([])
const selection = ref([])
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const drawer = ref(false)
const current = ref({})
const reviewData = ref(null)
const audit = reactive({ pass: true, opinion: '' })
const query = reactive({ page: 1, size: 10, noticeId: null, hrStatus: null, kw: '' })

async function load() {
  loading.value = true
  try {
    const data = await api.appPage({
      page: query.page, size: query.size, noticeId: query.noticeId ?? undefined,
      hrStatus: query.hrStatus ?? undefined, kw: query.kw || undefined,
      // 人事复审只处理学院已通过的申报：学院退回的不进入本环节，
      // 不选状态时看到的是本院通过后的全部复审台账（待审 + 已复审）
      collegeStatus: 1
    })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function reset() {
  query.noticeId = null
  query.hrStatus = null
  query.kw = ''
  search()
}

function openAudit(row) {
  current.value = row
  audit.pass = true
  audit.opinion = ''
  dlg.value = true
}

async function submit() {
  saving.value = true
  try {
    await api.auditHr(current.value.id, { pass: audit.pass, opinion: audit.opinion })
    ElMessage.success('复审已提交')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function batch(pass) {
  if (!pass) {
    const { value } = await ElMessageBox.prompt('请填写退回原因（至少 5 字）', '批量退回', {
      inputPlaceholder: '如：项目结题材料缺失',
      inputValidator: (v) => (v && v.length >= 5) || '至少 5 个字'
    })
    await api.auditHrBatch({ ids: selection.value.map((r) => r.id), pass: false, opinion: value })
  } else {
    await ElMessageBox.confirm(`确认批量通过选中的 ${selection.value.length} 份申报？`, '批量复审', { type: 'warning' })
    await api.auditHrBatch({ ids: selection.value.map((r) => r.id), pass: true, opinion: '原件抽查一致，批量通过。' })
  }
  ElMessage.success('已处理')
  load()
}

async function openDetail(row) {
  reviewData.value = await api.reviewDetail(row.id)
  drawer.value = true
}

onMounted(async () => {
  notices.value = await api.reviewNoticeList()
  load()
})
</script>
