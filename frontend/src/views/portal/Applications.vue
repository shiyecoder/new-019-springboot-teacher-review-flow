<template>
  <div class="portal-body">
    <div class="page-head">
      <div>
        <h1>我的申报</h1>
        <p>按提交时间倒序排列；被退回的申报可修改后重新提交，其余状态下材料已锁定</p>
      </div>
      <div class="right">
        <el-button @click="load">刷新</el-button>
        <el-button type="primary" @click="$router.push('/portal/apply')">新建申报</el-button>
      </div>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading">
        <el-table-column label="申报编号" width="146">
          <template #default="{ row }"><span class="nums" style="color: var(--t1)">{{ row.appNo }}</span></template>
        </el-table-column>
        <el-table-column label="申报职称" width="120" prop="title" />
        <el-table-column label="所属批次" min-width="196">
          <template #default="{ row }">
            <b style="color: var(--t1); font-weight: 500">{{ row.noticeLevel || row.title }}</b>
            <div class="sub">{{ row.noticeTitle }}</div>
          </template>
        </el-table-column>
        <el-table-column label="材料" width="80" align="center">
          <template #default="{ row }"><span class="nums">{{ row.materialCount }}</span></template>
        </el-table-column>
        <el-table-column label="提交时间" width="152">
          <template #default="{ row }"><span class="sub nums">{{ formatDateTime(row.submitTime) }}</span></template>
        </el-table-column>
        <el-table-column label="当前状态" width="132">
          <template #default="{ row }">
            <span class="pill" :class="pillOf(row)">{{ progressText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="得分" width="82" align="right">
          <template #default="{ row }"><span class="nums">{{ formatScore(row.totalScore) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="112" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看进度</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
          :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
      </div>
    </div>

    <el-drawer v-model="drawer" title="申报进度详情" size="620px">
      <template v-if="detail.id">
        <div class="dhead">
          <div>
            <div class="dno nums">{{ detail.appNo }}</div>
            <div class="dtitle">{{ detail.noticeTitle }}</div>
          </div>
          <span class="pill" :class="pillOf(detail)">{{ progressText(detail) }}</span>
        </div>

        <div class="steps" style="margin: 22px 0 8px">
          <template v-for="(s, i) in steps" :key="s.name">
            <div class="st" :class="{ done: s.state === 1, now: s.state === 2 }">
              <span class="dot-s">{{ s.state === 1 ? '✓' : i + 1 }}</span>
              <span>{{ s.name }}</span>
            </div>
            <span v-if="i < steps.length - 1" class="line" :class="{ done: s.state === 1 }"></span>
          </template>
        </div>
        <div class="timeline">
          <div v-for="s in steps" :key="'t' + s.name" class="tl">
            <span class="tl-dot" :class="{ on: s.state > 0 }"></span>
            <span class="tl-name">{{ s.name }}</span>
            <span class="sub nums">{{ s.time || '—' }}</span>
          </div>
        </div>

        <el-alert v-if="detail.collegeStatus === 2" type="warning" :closable="false" style="margin: 16px 0"
          :title="'学院退回：' + (detail.collegeOpinion || '请补充材料')" />
        <el-alert v-if="detail.hrStatus === 2" type="warning" :closable="false" style="margin: 16px 0"
          :title="'人事处退回：' + (detail.hrOpinion || '请补充材料')" />

        <div class="card" style="margin-top: 16px; box-shadow: none; border: 1px solid #eae4d8">
          <div class="card-head">
            <h2>递交材料</h2>
            <div class="right">{{ items.length }} 项 · {{ catCount }} 个类别</div>
          </div>
          <div v-for="it in items" :key="it.id" class="mitem">
            <img v-if="it.cover" :src="it.cover" alt="" />
            <div v-else class="mph">{{ (it.category || '材').slice(0, 1) }}</div>
            <div class="mmain">
              <div class="mt">{{ it.title }}</div>
              <div class="sub">{{ it.detail }}</div>
            </div>
            <span class="pill default">{{ it.category }}</span>
          </div>
          <el-empty v-if="!items.length" description="没有材料条目" :image-size="60" />
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import api from '../../api'
import { formatDateTime, formatScore, progressText } from '../../utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const drawer = ref(false)
const detail = reactive({})
const steps = ref([])
const items = ref([])
const query = reactive({ page: 1, size: 10 })

const catCount = computed(() => new Set(items.value.map((i) => i.category)).size)

function pillOf(row) {
  const t = progressText(row)
  if (t === '已通过') return 'success'
  if (t === '未通过') return 'danger'
  if (t.includes('退回')) return 'warning'
  return 'brand'
}

async function load() {
  loading.value = true
  try {
    const data = await api.appPage({ page: query.page, size: query.size })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function openDetail(row) {
  Object.assign(detail, row)
  const p = await api.appProgress(row.id)
  Object.assign(detail, p)
  steps.value = p.steps || []
  items.value = p.items || []
  drawer.value = true
}

onMounted(load)
</script>

<style scoped>
.dhead { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; }
.dno { font-size: 12px; color: var(--t3); letter-spacing: 0.5px; }
.dtitle { font-size: 17px; font-weight: 600; color: var(--t1); margin-top: 4px; font-family: 'Songti SC', 'SimSun', serif; }
.timeline { border-left: 1px solid #e6e0d2; margin: 10px 0 0 10px; padding-left: 18px; }
.tl { display: flex; align-items: center; gap: 10px; padding: 6px 0; position: relative; }
.tl-dot { position: absolute; left: -23px; width: 7px; height: 7px; border-radius: 50%; background: #ddd6c6; }
.tl-dot.on { background: var(--brand); box-shadow: 0 0 0 3px rgba(43, 76, 126, 0.12); }
.tl-name { font-size: 13px; color: var(--t2); width: 76px; }
.mitem { display: flex; gap: 12px; align-items: center; padding: 10px 0; border-bottom: 1px dashed #eae4d8; }
.mitem:last-child { border-bottom: none; }
.mitem img { width: 56px; height: 40px; border-radius: 5px; object-fit: cover; flex: 0 0 56px; }
.mph {
  width: 56px; height: 40px; border-radius: 5px; flex: 0 0 56px; background: #f0ece1;
  color: #b6ad97; font-size: 12px; display: grid; place-items: center; font-family: 'Songti SC', serif;
}
.mmain { flex: 1; min-width: 0; }
.mt { font-size: 13px; color: var(--t1); font-weight: 500; }
</style>
