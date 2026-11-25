<template>
  <div>
    <div class="page-head">
      <div>
        <h1>评审通知管理</h1>
        <p>一个通知对应一批评审，名额与申报条件在此维护</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openEdit()">新建评审通知</el-button>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="query.level" placeholder="全部级别" clearable>
          <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option v-for="(v, k) in NOTICE_STATUS" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <el-input v-model="query.kw" placeholder="通知标题关键字" clearable style="width: 220px" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="封面" width="84">
          <template #default="{ row }">
            <img class="thumb" :src="row.cover" alt="" />
          </template>
        </el-table-column>
        <el-table-column label="通知标题" min-width="300">
          <template #default="{ row }">
            <div class="title-cell">
              <b>{{ row.title }}</b>
              <div class="sub">{{ row.noticeNo }} · 面向全校教师</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="级别" width="100">
          <template #default="{ row }"><span class="pill brand">{{ row.level }}</span></template>
        </el-table-column>
        <el-table-column label="名额" width="76" align="center" prop="quota" />
        <el-table-column label="申报周期" width="150">
          <template #default="{ row }">
            <div class="nums">{{ row.startDate }}</div>
            <div class="sub">至 {{ row.endDate }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <span class="pill" :class="NOTICE_STATUS[row.status]?.type">{{ NOTICE_STATUS[row.status]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="申报 / 名额" width="150">
          <template #default="{ row }">
            <span class="bar"><i :class="pctCls(row)" :style="{ width: pct(row) + '%' }"></i></span>
            <span class="nums sub">{{ row.applied || 0 }}/{{ row.quota }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="196">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="changeStatus(row)">改状态</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @change="load"
        />
      </div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑评审通知' : '新建评审通知'" width="560px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="通知标题" required>
          <el-input v-model="form.title" placeholder="如：2026 年度教师职称评审工作通知（第一批）" />
        </el-form-item>
        <el-form-item label="职称级别" required>
          <el-select v-model="form.level" style="width: 100%">
            <el-option v-for="l in levels" :key="l" :label="l" :value="l" />
          </el-select>
        </el-form-item>
        <el-form-item label="名额" required>
          <el-input-number v-model="form.quota" :min="1" :max="500" style="width: 180px" />
        </el-form-item>
        <el-form-item label="申报周期" required>
          <el-date-picker
            v-model="range"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="截止日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="申报条件" required>
          <el-input v-model="form.conditions" type="textarea" :rows="4" placeholder="逐条列出资格条件，提交时系统按此校验" />
        </el-form-item>
        <el-form-item label="封面图">
          <ImageUpload v-model="form.cover" biz-type="notice" tip="用于列表缩略图，建议 1536×1024" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="(v, k) in NOTICE_STATUS" :key="k" :label="v.text" :value="Number(k)" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'
import ImageUpload from '../components/ImageUpload.vue'
import { NOTICE_STATUS } from '../utils/format'

const levels = ['正高级', '副高级', '中级']
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const range = ref([])
const query = reactive({ page: 1, size: 10, level: '', status: null, kw: '' })
const form = reactive({ id: null, title: '', level: '正高级', quota: 20, startDate: '', endDate: '', conditions: '', cover: '', status: 1 })

function pct(row) {
  if (!row.quota) return 0
  return Math.min(100, Math.round(((row.applied || 0) / row.quota) * 100))
}
function pctCls(row) {
  const p = pct(row)
  if (p >= 100) return 'full'
  if (p >= 85) return 'warn'
  return ''
}

async function load() {
  loading.value = true
  try {
    const data = await api.reviewNoticePage({
      page: query.page,
      size: query.size,
      level: query.level || undefined,
      status: query.status ?? undefined,
      kw: query.kw || undefined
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
  query.level = ''
  query.status = null
  query.kw = ''
  search()
}

function openEdit(row) {
  Object.assign(form, {
    id: row?.id ?? null,
    title: row?.title ?? '',
    level: row?.level ?? '正高级',
    quota: row?.quota ?? 20,
    startDate: row?.startDate ?? '',
    endDate: row?.endDate ?? '',
    conditions: row?.conditions ?? '',
    cover: row?.cover ?? '',
    status: row?.status ?? 1
  })
  range.value = row?.startDate ? [row.startDate, row.endDate] : []
  dlg.value = true
}

watch(range, (v) => {
  form.startDate = v?.[0] || ''
  form.endDate = v?.[1] || ''
})

async function save() {
  if (!form.title || !form.startDate || !form.endDate) {
    ElMessage.warning('请填写标题与申报周期')
    return
  }
  saving.value = true
  try {
    await api.reviewNoticeSave({ ...form }, form.id)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function changeStatus(row) {
  const next = row.status === 3 ? 1 : 3
  await ElMessageBox.confirm(
    next === 3 ? '结束后该通知不再接受新申报，确认结束？' : '确认重新开放该通知的申报？',
    '变更状态',
    { type: 'warning' }
  )
  await api.reviewNoticeStatus(row.id, next)
  ElMessage.success('状态已更新')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除通知「${row.title}」？`, '删除确认', { type: 'warning' })
  await api.reviewNoticeDelete(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
