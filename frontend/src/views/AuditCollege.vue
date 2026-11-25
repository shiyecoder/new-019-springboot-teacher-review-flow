<template>
  <div>
    <div class="page-head">
      <div>
        <h1>学院初审</h1>
        <p>仅显示本学院申报材料，逐项核验真实性后通过或退回补正</p>
      </div>
      <div class="right"><el-button @click="load">刷新</el-button></div>
    </div>

    <div class="metrics" style="margin-bottom: 16px">
      <div class="metric"><div class="icon">待</div><div><div class="value nums">{{ stat.waiting }}</div><div class="label">待我审核</div></div></div>
      <div class="metric"><div class="icon green">通</div><div><div class="value nums">{{ stat.passed }}</div><div class="label">已通过</div></div></div>
      <div class="metric"><div class="icon acc">退</div><div><div class="value nums">{{ stat.rejected }}</div><div class="label">已退回补正</div></div></div>
      <div class="metric"><div class="icon blue">率</div><div><div class="value nums">{{ stat.rate }}%</div><div class="label">学院初审通过率</div></div></div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="query.title" placeholder="全部职称" clearable>
          <el-option label="教授" value="教授" />
          <el-option label="副教授" value="副教授" />
          <el-option label="讲师" value="讲师" />
        </el-select>
        <el-select v-model="query.collegeStatus" placeholder="全部状态" clearable>
          <el-option v-for="(v, k) in AUDIT_STATUS" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <el-input v-model="query.kw" placeholder="申报人姓名 / 申报编号" clearable style="width: 220px" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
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
        <el-table-column label="材料" width="80" align="center">
          <template #default="{ row }">{{ row.materialCount }} 项</template>
        </el-table-column>
        <el-table-column label="提交时间" width="170" prop="submitTime" />
        <el-table-column label="年均课时" width="100" align="center">
          <template #default="{ row }">
            <span :style="{ color: row.teachingHours >= 320 ? 'var(--ok)' : 'var(--danger)' }">{{ row.teachingHours }} 学时</span>
          </template>
        </el-table-column>
        <el-table-column label="审核状态" width="100">
          <template #default="{ row }">
            <span class="pill" :class="AUDIT_STATUS[row.collegeStatus]?.type">{{ AUDIT_STATUS[row.collegeStatus]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看材料</el-button>
            <el-button v-if="row.collegeStatus === 0" link type="primary" @click="openAudit(row)">初审</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
      </div>
    </div>

    <!-- 材料详情 -->
    <el-drawer v-model="drawer" title="申报材料" size="620px">
      <div v-if="detail">
        <div class="row-flex" style="margin-bottom: 14px">
          <img :src="detail.teacherAvatar" class="avatar" alt="" />
          <div>
            <b style="color: var(--t1)">{{ detail.teacherName }}</b>
            <div class="sub">{{ detail.collegeName }} · 申报 {{ detail.title }} · {{ detail.appNo }}</div>
          </div>
          <span class="pill brand" style="margin-left: auto">{{ detail.noticeTitle }}</span>
        </div>
        <div class="steps" style="margin-bottom: 18px">
          <div class="st done"><span class="dot-s">✓</span>提交材料</div><div class="line done"></div>
          <div class="st" :class="detail.collegeStatus === 0 ? 'now' : 'done'"><span class="dot-s">{{ detail.collegeStatus === 0 ? 2 : '✓' }}</span>学院初审</div>
          <div class="line" :class="{ done: detail.collegeStatus === 1 }"></div>
          <div class="st"><span class="dot-s">3</span>人事复审</div><div class="line"></div>
          <div class="st"><span class="dot-s">4</span>专家评审</div>
        </div>
        <el-table :data="detail.items" size="small">
          <el-table-column label="类别" width="80">
            <template #default="{ row }"><span class="pill default">{{ row.category }}</span></template>
          </el-table-column>
          <el-table-column label="材料名称" min-width="220">
            <template #default="{ row }">
              <div class="title-cell">{{ row.title }}<div class="sub">{{ row.detail }}</div></div>
            </template>
          </el-table-column>
          <el-table-column label="核验" width="90">
            <template #default="{ row }">
              <span class="pill" :class="row.verified ? 'success' : 'warning'">{{ row.verified ? '已核验' : '待核验' }}</span>
            </template>
          </el-table-column>
        </el-table>
        <div class="sub" style="margin-top: 12px">材料清单：{{ detail.materials || '—' }}</div>
      </div>
    </el-drawer>

    <!-- 审核 -->
    <el-dialog v-model="dlg" title="学院初审" width="520px">
      <el-form label-width="80px">
        <el-form-item label="申报人">
          <span>{{ current.teacherName }} · {{ current.collegeName }} · {{ current.title }}</span>
        </el-form-item>
        <el-form-item label="审核结论" required>
          <el-radio-group v-model="audit.pass">
            <el-radio :value="true">材料真实，同意上报</el-radio>
            <el-radio :value="false">退回补正</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见">
          <el-input v-model="audit.opinion" type="textarea" :rows="4"
            :placeholder="audit.pass ? '通过时可不填' : '退回必须逐项说明问题（至少 5 字）'" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api'
import { AUDIT_STATUS } from '../utils/format'

const rows = ref([])
const total = ref(0)
const all = ref([])
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const drawer = ref(false)
const detail = ref(null)
const current = ref({})
const audit = reactive({ pass: true, opinion: '' })
const query = reactive({ page: 1, size: 10, title: '', collegeStatus: null, kw: '' })

const stat = computed(() => {
  const list = all.value
  const passed = list.filter((r) => r.collegeStatus === 1).length
  const rejected = list.filter((r) => r.collegeStatus === 2).length
  const waiting = list.filter((r) => r.collegeStatus === 0).length
  const rate = list.length ? ((passed / list.length) * 100).toFixed(1) : '0.0'
  return { passed, rejected, waiting, rate }
})

async function load() {
  loading.value = true
  try {
    const data = await api.appPage({
      page: query.page, size: query.size, title: query.title || undefined,
      collegeStatus: query.collegeStatus ?? undefined, kw: query.kw || undefined
    })
    rows.value = data.records
    total.value = data.total
    const allData = await api.appPage({ page: 1, size: 100 })
    all.value = allData.records
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function reset() {
  query.title = ''
  query.collegeStatus = null
  query.kw = ''
  search()
}

async function openDetail(row) {
  detail.value = await api.appDetail(row.id)
  drawer.value = true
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
    await api.auditCollege(current.value.id, { pass: audit.pass, opinion: audit.opinion })
    ElMessage.success('审核已提交')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.avatar { width: 44px; height: 44px; border-radius: 50%; object-fit: cover; }
</style>
