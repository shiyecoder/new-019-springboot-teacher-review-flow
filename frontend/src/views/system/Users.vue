<template>
  <div>
    <div class="page-head">
      <div>
        <h1>用户管理</h1>
        <p>系统全部账号在此维护；教师账号需绑定学院，专家账号需在专家库登记后才能被抽取</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openEdit()">新增用户</el-button>
      </div>
    </div>

    <div class="metrics" style="margin-bottom: 16px">
      <div class="metric">
        <div class="icon">总</div>
        <div>
          <div class="value">{{ total }}</div>
          <div class="label">账号总数</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon blue">师</div>
        <div>
          <div class="value">{{ roleCount.teacher || 0 }}</div>
          <div class="label">申报教师</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon acc">专</div>
        <div>
          <div class="value">{{ roleCount.expert || 0 }}</div>
          <div class="label">评审专家</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon green">停</div>
        <div>
          <div class="value">{{ disabledCount }}</div>
          <div class="label">已停用</div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="query.kw" placeholder="姓名 / 账号 / 手机号" clearable @keyup.enter="search" />
        <el-select v-model="query.roleCode" placeholder="全部角色" clearable>
          <el-option v-for="(label, code) in ROLE_LABEL" :key="code" :label="label" :value="code" />
        </el-select>
        <el-select v-model="query.collegeId" placeholder="全部学院" clearable filterable>
          <el-option v-for="c in colleges" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="账号" min-width="200">
          <template #default="{ row }">
            <div class="avatar-cell">
              <img :src="row.avatar" alt="" />
              <div>
                <b style="color: var(--t1); font-weight: 500">{{ row.realName }}</b>
                <div class="sub">{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="120">
          <template #default="{ row }">
            <span class="pill" :class="rolePill(row.roleCode)">{{ row.roleName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="所属学院" min-width="150" prop="collegeName" />
        <el-table-column label="职称" width="100" prop="titleLevel" />
        <el-table-column label="手机号" width="130">
          <template #default="{ row }"><span class="nums">{{ row.phone || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="最近登录" width="165">
          <template #default="{ row }"><span class="sub nums">{{ formatDateTime(row.lastLoginAt) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'success' : 'default'">{{ row.status === 1 ? '正常' : '已停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openPwd(row)">重置密码</el-button>
            <el-button link :type="row.status === 1 ? 'danger' : 'primary'" @click="toggle(row)">
              {{ row.status === 1 ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑用户' : '新增用户'" width="540px">
      <el-form :model="form" label-width="92px">
        <el-form-item label="登录账号" required>
          <el-input v-model="form.username" placeholder="字母或数字，登录用" />
        </el-form-item>
        <el-form-item label="姓名" required>
          <el-input v-model="form.realName" />
        </el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="form.roleCode" style="width: 100%">
            <el-option v-for="(label, code) in ROLE_LABEL" :key="code" :label="label" :value="code" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属学院">
          <el-select v-model="form.collegeId" clearable filterable style="width: 100%" placeholder="人事处 / 管理员可不选">
            <el-option v-for="c in colleges" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="职称级别">
          <el-select v-model="form.titleLevel" clearable style="width: 100%">
            <el-option label="正高级" value="正高级" />
            <el-option label="副高级" value="副高级" />
            <el-option label="中级" value="中级" />
          </el-select>
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" maxlength="11" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码">
          <el-input v-model="form.password" placeholder="留空则为 123456" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="pwdDlg" title="重置密码" width="420px">
      <el-form label-width="92px">
        <el-form-item label="账号">
          <span>{{ pwdRow.realName }}（{{ pwdRow.username }}）</span>
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="newPwd" placeholder="留空则为 123456" />
        </el-form-item>
      </el-form>
      <div class="sub" style="padding-left: 92px">重置后该账号原密码立即失效，需用新密码重新登录</div>
      <template #footer>
        <el-button @click="pwdDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="savePwd">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../../api'
import { formatDateTime, ROLE_LABEL } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const colleges = ref([])
const allRows = ref([])
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const pwdDlg = ref(false)
const pwdRow = ref({})
const newPwd = ref('')
const query = reactive({ page: 1, size: 10, kw: '', roleCode: '', collegeId: null })
const form = reactive({
  id: null, username: '', realName: '', roleCode: 'teacher',
  collegeId: null, titleLevel: '中级', phone: '', password: ''
})

const roleCount = computed(() => {
  const m = {}
  for (const r of allRows.value) m[r.roleCode] = (m[r.roleCode] || 0) + 1
  return m
})
const disabledCount = computed(() => allRows.value.filter((r) => r.status !== 1).length)

function rolePill(code) {
  return { admin: 'brand', hr: 'info', college: 'success', expert: 'accent', teacher: 'default' }[code] || 'default'
}

async function load() {
  loading.value = true
  try {
    const data = await api.userPage({
      page: query.page, size: query.size,
      kw: query.kw || undefined,
      roleCode: query.roleCode || undefined,
      collegeId: query.collegeId ?? undefined
    })
    rows.value = data.records
    total.value = data.total
    const all = await api.userPage({ page: 1, size: 100 })
    allRows.value = all.records
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function reset() {
  query.kw = ''
  query.roleCode = ''
  query.collegeId = null
  search()
}

function openEdit(row) {
  Object.assign(form, {
    id: row?.id ?? null,
    username: row?.username ?? '',
    realName: row?.realName ?? '',
    roleCode: row?.roleCode ?? 'teacher',
    collegeId: row?.collegeId ?? null,
    titleLevel: row?.titleLevel ?? '中级',
    phone: row?.phone ?? '',
    password: ''
  })
  dlg.value = true
}

async function save() {
  if (!form.username || !form.realName || !form.roleCode) {
    ElMessage.warning('登录账号、姓名、角色为必填项')
    return
  }
  saving.value = true
  try {
    await api.userSave({ ...form }, form.id)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

function openPwd(row) {
  pwdRow.value = row
  newPwd.value = ''
  pwdDlg.value = true
}

async function savePwd() {
  saving.value = true
  try {
    await api.userResetPwd(pwdRow.value.id, newPwd.value || '123456')
    ElMessage.success('密码已重置')
    pwdDlg.value = false
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await ElMessageBox.confirm(
    `确定要${row.status === 1 ? '停用' : '启用'}「${row.realName}」吗？`,
    '状态变更',
    { type: 'warning' }
  )
  await api.userToggle(row.id)
  ElMessage.success('状态已更新')
  load()
}

onMounted(async () => {
  colleges.value = await api.collegeList()
  load()
})
</script>
