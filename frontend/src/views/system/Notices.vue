<template>
  <div>
    <div class="page-head">
      <div>
        <h1>公告管理</h1>
        <p>面向教师门户的站内公告，可指定推送角色；封面图会显示在门户首页第一屏</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openEdit()">发布公告</el-button>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="query.publishStatus" placeholder="全部状态" clearable>
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已下线" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="封面" width="100">
          <template #default="{ row }">
            <img v-if="row.cover" :src="row.cover" class="thumb" alt="" />
            <span v-else class="sub">无封面</span>
          </template>
        </el-table-column>
        <el-table-column label="标题" min-width="300">
          <template #default="{ row }">
            <b style="color: var(--t1); font-weight: 500">{{ row.title }}</b>
            <div class="sub">{{ brief(row.content) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="推送对象" width="130">
          <template #default="{ row }">
            <span class="pill default">{{ row.targetRole ? ROLE_LABEL[row.targetRole] || row.targetRole : '全体' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="pill" :class="PUBLISH_STATUS[row.publishStatus]?.type">{{ PUBLISH_STATUS[row.publishStatus]?.text }}</span>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="165">
          <template #default="{ row }"><span class="sub nums">{{ formatDateTime(row.publishAt) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.publishStatus !== 1" link type="primary" @click="setStatus(row, 1)">发布</el-button>
            <el-button v-else link type="warning" @click="setStatus(row, 2)">下线</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑公告' : '发布公告'" width="640px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="60" show-word-limit />
        </el-form-item>
        <el-form-item label="推送对象">
          <el-select v-model="form.targetRole" clearable placeholder="全体（不限制角色）" style="width: 100%">
            <el-option v-for="(label, code) in ROLE_LABEL" :key="code" :label="label" :value="code" />
          </el-select>
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input v-model="form.content" type="textarea" :rows="6" maxlength="800" show-word-limit />
        </el-form-item>
        <el-form-item label="封面图">
          <ImageUpload v-model="form.cover" biz-type="notice" tip="建议 1024x576，用于门户首页头图" />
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import ImageUpload from '../../components/ImageUpload.vue'
import { formatDateTime, PUBLISH_STATUS, ROLE_LABEL } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const query = reactive({ page: 1, size: 10, publishStatus: null })
const form = reactive({ id: null, title: '', content: '', cover: '', targetRole: '' })

function brief(text) {
  const s = String(text || '').replace(/\s+/g, ' ')
  return s.length > 46 ? s.slice(0, 46) + '…' : s
}

async function load() {
  loading.value = true
  try {
    const data = await api.noticePage({
      page: query.page, size: query.size,
      publishStatus: query.publishStatus ?? undefined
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
  query.publishStatus = null
  search()
}

function openEdit(row) {
  Object.assign(form, {
    id: row?.id ?? null,
    title: row?.title ?? '',
    content: row?.content ?? '',
    cover: row?.cover ?? '',
    targetRole: row?.targetRole ?? ''
  })
  dlg.value = true
}

async function save() {
  if (!form.title || !form.content) {
    ElMessage.warning('标题与正文必填')
    return
  }
  saving.value = true
  try {
    await api.noticeSave({ ...form }, form.id)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function setStatus(row, status) {
  await api.noticeStatus(row.id, status)
  ElMessage.success(status === 1 ? '已发布' : '已下线')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '删除公告', { type: 'warning' })
  await api.noticeDelete(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
