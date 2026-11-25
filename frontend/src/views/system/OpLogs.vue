<template>
  <div>
    <div class="page-head">
      <div>
        <h1>操作日志</h1>
        <p>所有带 @LogOperation 注解的写操作自动落库，含操作人、模块、动作、耗时与来源 IP</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="query.module" placeholder="全部模块" clearable>
          <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="操作人" width="140">
          <template #default="{ row }">
            <b style="color: var(--t1); font-weight: 500">{{ row.operatorName }}</b>
          </template>
        </el-table-column>
        <el-table-column label="模块" width="120">
          <template #default="{ row }"><span class="pill brand">{{ row.module }}</span></template>
        </el-table-column>
        <el-table-column label="动作" min-width="180" prop="action" />
        <el-table-column label="请求" min-width="260">
          <template #default="{ row }">
            <span class="pill info" style="margin-right: 8px">{{ row.requestMethod }}</span>
            <span class="sub nums">{{ row.requestUri }}</span>
          </template>
        </el-table-column>
        <el-table-column label="IP" width="135">
          <template #default="{ row }"><span class="sub nums">{{ row.ip || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="耗时" width="95" align="right">
          <template #default="{ row }">
            <span class="nums" :style="{ color: row.costMs > 500 ? 'var(--warn)' : 'var(--t2)' }">{{ row.costMs }} ms</span>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="165">
          <template #default="{ row }"><span class="sub nums">{{ formatDateTime(row.createTime) }}</span></template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import api from '../../api'
import { formatDateTime } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 10, module: '' })
const modules = ['登录认证', '评审通知', '公告管理', '申报管理', '学院审核', '人事审核', '专家管理', '专家评审', '结果公示', '用户管理', '角色管理', '学院管理']

async function load() {
  loading.value = true
  try {
    const data = await api.logPage({
      page: query.page, size: query.size,
      module: query.module || undefined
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
  query.module = ''
  search()
}

onMounted(load)
</script>
