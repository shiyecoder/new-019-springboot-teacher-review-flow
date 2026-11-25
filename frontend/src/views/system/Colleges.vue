<template>
  <div>
    <div class="page-head">
      <div>
        <h1>学院管理</h1>
        <p>学院是申报数据的隔离维度：学院初审员只能看到本院申报，专家抽取时自动回避同单位</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openEdit()">新增学院</el-button>
      </div>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading">
        <el-table-column label="学院编码" width="130">
          <template #default="{ row }"><span class="nums">{{ row.code }}</span></template>
        </el-table-column>
        <el-table-column label="学院名称" min-width="220">
          <template #default="{ row }">
            <b style="color: var(--t1); font-weight: 500">{{ row.name }}</b>
          </template>
        </el-table-column>
        <el-table-column label="负责人" width="130" prop="dean" />
        <el-table-column label="排序" width="90" align="center">
          <template #default="{ row }"><span class="nums">{{ row.sort }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑学院' : '新增学院'" width="460px">
      <el-form :model="form" label-width="82px">
        <el-form-item label="学院编码" required>
          <el-input v-model="form.code" placeholder="如 CS" />
        </el-form-item>
        <el-form-item label="学院名称" required>
          <el-input v-model="form.name" placeholder="如 计算机科学与技术学院" />
        </el-form-item>
        <el-form-item label="负责人">
          <el-input v-model="form.dean" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="1" :max="99" />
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

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const form = reactive({ id: null, code: '', name: '', dean: '', sort: 99 })

async function load() {
  loading.value = true
  try {
    rows.value = await api.collegeList()
  } finally {
    loading.value = false
  }
}

function openEdit(row) {
  Object.assign(form, {
    id: row?.id ?? null,
    code: row?.code ?? '',
    name: row?.name ?? '',
    dean: row?.dean ?? '',
    sort: row?.sort ?? 99
  })
  dlg.value = true
}

async function save() {
  if (!form.code || !form.name) {
    ElMessage.warning('学院编码与名称必填')
    return
  }
  saving.value = true
  try {
    await api.collegeSave({ ...form })
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确定删除「${row.name}」吗？该学院下有用户时会被拒绝。`, '删除学院', { type: 'warning' })
  try {
    await api.collegeDelete(row.id)
    ElMessage.success('已删除')
    load()
  } catch (e) {
    // 后端已返回具体原因，拦截器已提示
  }
}

onMounted(load)
</script>
