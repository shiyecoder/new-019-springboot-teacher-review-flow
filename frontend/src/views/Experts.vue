<template>
  <div>
    <div class="page-head">
      <div>
        <h1>专家库</h1>
        <p>专家按领域抽取，自动回避同单位；抽取时优先派给当前任务较少的专家</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openEdit()">新增专家</el-button>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="query.fields" placeholder="全部领域" clearable>
          <el-option v-for="f in fields" :key="f" :label="f" :value="f" />
        </el-select>
        <el-select v-model="query.available" placeholder="全部状态" clearable>
          <el-option label="可抽取" :value="1" />
          <el-option label="已停用" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="专家" min-width="170">
          <template #default="{ row }">
            <div class="avatar-cell">
              <img :src="row.avatar" alt="" />
              <div>
                <b style="color: var(--t1); font-weight: 500">{{ row.expertName }}</b>
                <div class="sub">{{ row.title }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="评审领域" min-width="180" prop="fields" />
        <el-table-column label="承担任务" width="130" align="center">
          <template #default="{ row }">
            <span class="bar"><i :style="{ width: Math.min(100, (row.loadCount / maxLoad) * 100) + '%' }"></i></span>
            <span class="nums sub">{{ row.loadCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="已完成" width="90" align="center" prop="doneCount" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="pill" :class="row.available ? 'success' : 'default'">{{ row.available ? '可抽取' : '已停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.available ? 'danger' : 'primary'" @click="toggle(row)">{{ row.available ? '停用' : '启用' }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑专家' : '新增专家'" width="520px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="关联账号" required>
          <el-select v-model="form.userId" filterable placeholder="选择专家账号" style="width: 100%">
            <el-option v-for="u in expertUsers" :key="u.id" :label="`${u.realName}（${u.username}）`" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属单位" required>
          <el-select v-model="form.collegeId" style="width: 100%">
            <el-option v-for="c in colleges" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="评审领域" required>
          <el-input v-model="form.fields" placeholder="如：计算机 / 软件" />
        </el-form-item>
        <el-form-item label="职称" required>
          <el-input v-model="form.title" placeholder="如：教授" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.available" :active-value="1" :inactive-value="0" active-text="可抽取" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api'

const rows = ref([])
const total = ref(0)
const colleges = ref([])
const expertUsers = ref([])
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
// 条形图按本页最大负载做比例尺，避免写死上限
const maxLoad = computed(() => Math.max(6, ...rows.value.map((r) => r.loadCount || 0)))
const fields = ['物理学 / 材料', '化学 / 化工', '计算机 / 软件', '中国语言文学', '外国语言文学', '经济学 / 管理', '数学 / 统计', '教育学 / 思政']
const query = reactive({ page: 1, size: 10, fields: '', available: null })
const form = reactive({ id: null, userId: null, collegeId: null, fields: '', title: '教授', available: 1 })

async function load() {
  loading.value = true
  try {
    const data = await api.expertPage({
      page: query.page, size: query.size,
      fields: query.fields || undefined, available: query.available ?? undefined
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
  query.fields = ''
  query.available = null
  search()
}

function openEdit(row) {
  Object.assign(form, {
    id: row?.id ?? null, userId: row?.userId ?? null, collegeId: row?.collegeId ?? null,
    fields: row?.fields ?? '', title: row?.title ?? '教授', available: row?.available ?? 1
  })
  dlg.value = true
}

async function save() {
  if (!form.userId || !form.collegeId || !form.fields) {
    ElMessage.warning('请填写完整信息')
    return
  }
  saving.value = true
  try {
    await api.expertSave({ ...form }, form.id)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await api.expertToggle(row.id)
  ElMessage.success('状态已更新')
  load()
}

onMounted(async () => {
  colleges.value = await api.collegeList()
  try {
    const data = await api.userPage({ page: 1, size: 100, roleCode: 'expert' })
    expertUsers.value = data.records
  } catch (e) {
    expertUsers.value = []
  }
  load()
})
</script>
