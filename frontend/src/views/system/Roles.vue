<template>
  <div>
    <div class="page-head">
      <div>
        <h1>角色管理</h1>
        <p>系统固定 5 个角色，可调整每个角色可见的菜单；「菜单管理」自身不可分配给任何角色</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="openAdd">新增角色</el-button>
      </div>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading">
        <el-table-column label="角色" min-width="180">
          <template #default="{ row }">
            <div class="row-flex">
              <span class="rank" :class="{ top: row.code === 'admin' }">{{ (row.name || '?').slice(0, 1) }}</span>
              <div>
                <b style="color: var(--t1); font-weight: 500">{{ row.name }}</b>
                <div class="sub">{{ row.code }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="可见菜单" width="120" align="center">
          <template #default="{ row }"><span class="nums">{{ row.menuCount }}</span> 项</template>
        </el-table-column>
        <el-table-column label="说明" min-width="260" prop="remark" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openAssign(row)">分配菜单</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑角色' : '新增角色'" width="480px">
      <el-form :model="form" label-width="82px">
        <el-form-item label="角色编码" required>
          <el-input v-model="form.code" :disabled="!!form.id" placeholder="英文小写，如 teacher" />
        </el-form-item>
        <el-form-item label="角色名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.remark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assignDlg" :title="`为「${current.name}」分配菜单`" width="560px">
      <div class="sub" style="margin-bottom: 10px">
        勾选后该角色的侧边栏立即按新菜单渲染。灰掉的「菜单管理」是分配入口本身，不允许分配。
      </div>
      <el-tree ref="treeRef" :data="menuTree" node-key="id" show-checkbox default-expand-all
        :props="{ label: 'name', children: 'children' }" style="max-height: 420px; overflow: auto" />
      <template #footer>
        <el-button @click="assignDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveAssign">保存分配</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../../api'

const rows = ref([])
const menuTree = ref([])
const loading = ref(false)
const saving = ref(false)
const dlg = ref(false)
const assignDlg = ref(false)
const current = ref({})
const treeRef = ref(null)
const form = reactive({ id: null, code: '', name: '', remark: '' })

async function load() {
  loading.value = true
  try {
    rows.value = await api.roleList()
  } finally {
    loading.value = false
  }
}

function openAdd() {
  Object.assign(form, { id: null, code: '', name: '', remark: '' })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, { id: row.id, code: row.code, name: row.name, remark: row.remark || '' })
  dlg.value = true
}

async function save() {
  if (!form.code || !form.name) {
    ElMessage.warning('角色编码与名称必填')
    return
  }
  saving.value = true
  try {
    await api.roleSave({ ...form })
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function openAssign(row) {
  current.value = row
  if (!menuTree.value.length) {
    menuTree.value = await api.menuAssignable()
  }
  assignDlg.value = true
  const checked = await api.roleMenus(row.id)
  await nextTick()
  // 只勾叶子节点，父节点交给 el-tree 自动推导半选状态
  const leafIds = []
  const walk = (nodes) => {
    for (const n of nodes) {
      if (n.children && n.children.length) walk(n.children)
      else if (checked.includes(n.id)) leafIds.push(n.id)
    }
  }
  walk(menuTree.value)
  treeRef.value?.setCheckedKeys(leafIds)
}

async function saveAssign() {
  const ids = [
    ...(treeRef.value?.getCheckedKeys() || []),
    ...(treeRef.value?.getHalfCheckedKeys() || [])
  ]
  saving.value = true
  try {
    await api.roleAssign(current.value.id, ids)
    ElMessage.success('菜单权限已更新')
    assignDlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
