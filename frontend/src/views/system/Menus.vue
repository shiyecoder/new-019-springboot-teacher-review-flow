<template>
  <div>
    <div class="page-head">
      <div>
        <h1>菜单管理</h1>
        <p>菜单在库中定义，登录后由后端按角色下发；标注「不可分配」的节点只做入口，不下发给业务角色</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
      </div>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" row-key="id" default-expand-all
        :tree-props="{ children: 'children' }">
        <el-table-column label="菜单名称" min-width="200">
          <template #default="{ row }">
            <b style="color: var(--t1); font-weight: 500">{{ row.name }}</b>
          </template>
        </el-table-column>
        <el-table-column label="路由地址" min-width="200">
          <template #default="{ row }"><span class="sub nums">{{ row.path || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="图标" width="120">
          <template #default="{ row }"><span class="sub">{{ row.icon || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="排序" width="90" align="center">
          <template #default="{ row }"><span class="nums">{{ row.sort }}</span></template>
        </el-table-column>
        <el-table-column label="可见" width="90">
          <template #default="{ row }">
            <span class="pill" :class="row.visible === 1 ? 'success' : 'default'">{{ row.visible === 1 ? '显示' : '隐藏' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="可分配" width="110">
          <template #default="{ row }">
            <span class="pill" :class="row.assignable === 0 ? 'warning' : 'brand'">
              {{ row.assignable === 0 ? '不可分配' : '可分配' }}
            </span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="card">
      <div class="card-head">
        <h2>菜单与角色对照</h2>
        <div class="right">共 {{ flatCount }} 个菜单节点 · {{ rows.length }} 个一级菜单</div>
      </div>
      <el-table :data="rows" size="small" row-key="id" :tree-props="{ children: 'children' }">
        <el-table-column label="菜单" min-width="180" prop="name" />
        <el-table-column v-for="r in roles" :key="r.code" :label="r.name" width="120" align="center">
          <template #default="{ row }">
            <span v-if="menuRoleMap[row.id]?.includes(r.code)" style="color: var(--ok)">●</span>
            <span v-else style="color: #d6dce6">—</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import api from '../../api'

const rows = ref([])
const roles = ref([])
const roleMenus = ref({})
const loading = ref(false)

const flatCount = computed(() => {
  let n = 0
  const walk = (list) => {
    for (const m of list) {
      n++
      if (m.children) walk(m.children)
    }
  }
  walk(rows.value)
  return n
})

// 菜单 id -> 拥有该菜单的角色编码列表
const menuRoleMap = computed(() => {
  const map = {}
  for (const [code, ids] of Object.entries(roleMenus.value)) {
    for (const id of ids) {
      if (!map[id]) map[id] = []
      map[id].push(code)
    }
  }
  return map
})

async function load() {
  loading.value = true
  try {
    rows.value = await api.menuTree()
    roles.value = await api.roleList()
    const detail = {}
    for (const r of roles.value) {
      detail[r.code] = await api.roleMenus(r.id)
    }
    roleMenus.value = detail
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
