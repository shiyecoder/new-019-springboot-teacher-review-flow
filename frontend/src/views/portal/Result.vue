<template>
  <div class="portal-body">
    <div class="page-head">
      <div>
        <h1>评审结果</h1>
        <p>评审结果由人事处按名额公示后生效；得分取去掉一个最高分与一个最低分后的平均分</p>
      </div>
      <div class="right">
        <el-select v-model="pick" placeholder="选择申报批次" style="width: 260px" @change="onPick">
          <el-option v-for="r in records" :key="r.id" :label="`${r.title} · ${r.appNo}`" :value="r.id" />
        </el-select>
      </div>
    </div>

    <el-empty v-if="!records.length" description="还没有可查看的评审结果" />

    <template v-else-if="current">
      <div class="card banner" :class="current.finalStatus === 1 ? 'pass' : 'fail'">
        <div class="bl">
          <div class="bl-t">{{ current.finalStatus === 1 ? '评审通过' : '未通过' }}</div>
          <div class="bl-s">
            {{ current.noticeTitle }} · {{ current.title }}
            <span v-if="current.rankNo"> · 排名第 {{ current.rankNo }} 名</span>
          </div>
        </div>
        <div class="br">
          <div class="score">{{ formatScore(current.totalScore) }}</div>
          <div class="score-l">专家评审得分</div>
        </div>
      </div>

      <div class="metrics" style="margin: 16px 0">
        <div class="metric">
          <div class="icon">编</div>
          <div>
            <div class="value" style="font-size: 15px">{{ current.appNo }}</div>
            <div class="label">申报编号</div>
          </div>
        </div>
        <div class="metric">
          <div class="icon blue">名</div>
          <div>
            <div class="value">{{ current.rankNo || '—' }}</div>
            <div class="label">本批次排名</div>
          </div>
        </div>
        <div class="metric">
          <div class="icon acc">额</div>
          <div>
            <div class="value">{{ current.quota || '—' }}</div>
            <div class="label">本批次名额</div>
          </div>
        </div>
        <div class="metric">
          <div class="icon green">材</div>
          <div>
            <div class="value">{{ items.length }}</div>
            <div class="label">递交材料</div>
          </div>
        </div>
      </div>

      <div class="grid2">
        <div class="card">
          <div class="card-head">
            <h2>评审流程</h2>
            <div class="right">共 {{ steps.length }} 个节点</div>
          </div>
          <div class="timeline">
            <div v-for="s in steps" :key="s.name" class="tl">
              <span class="tl-dot" :class="{ on: s.state > 0, now: s.state === 2 }"></span>
              <span class="tl-name">{{ s.name }}</span>
              <span class="pill" :class="s.state === 1 ? 'success' : s.state === 2 ? 'warning' : 'default'">
                {{ s.state === 1 ? '已完成' : s.state === 2 ? '进行中' : '未开始' }}
              </span>
              <span class="sub nums" style="margin-left: auto">{{ s.time || '—' }}</span>
            </div>
          </div>
        </div>

        <div class="card">
          <div class="card-head">
            <h2>成绩构成</h2>
          </div>
          <div class="explain">
            <p>评审采用盲审方式：专家只能看到材料编号与内容，看不到申报人姓名与单位。</p>
            <p>同一份申报由 <b>3–5</b> 位专家独立打分，去掉一个最高分与一个最低分后取平均，得到最终得分。</p>
            <p>人事处按批次名额从高到低确定通过名单，公示期结束后结果生效。</p>
          </div>
          <el-divider style="margin: 14px 0" />
          <div class="sumline"><span>初审结论</span><b>{{ auditText(current.collegeStatus) }}</b></div>
          <div class="sumline"><span>复审结论</span><b>{{ auditText(current.hrStatus) }}</b></div>
          <div class="sumline"><span>公示结论</span><b>{{ current.finalStatus === 1 ? '通过' : '未通过' }}</b></div>
        </div>
      </div>

      <div class="card">
        <div class="card-head">
          <h2>递交材料</h2>
          <div class="right">{{ items.length }} 项</div>
        </div>
        <el-table :data="items" size="small">
          <el-table-column label="类别" width="100">
            <template #default="{ row }"><span class="pill default">{{ row.category }}</span></template>
          </el-table-column>
          <el-table-column label="材料名称" min-width="260" prop="title" />
          <el-table-column label="说明" min-width="300" prop="detail" />
        </el-table>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import api from '../../api'
import { formatScore } from '../../utils/format'

const records = ref([])
const pick = ref(null)
const current = ref(null)
const steps = ref([])
const items = ref([])

function auditText(v) {
  return v === 1 ? '通过' : v === 2 ? '退回补正' : '待审'
}

async function onPick(id) {
  const row = records.value.find((r) => r.id === id)
  if (!row) return
  const p = await api.appProgress(id)
  current.value = { ...row, ...p }
  steps.value = p.steps || []
  items.value = p.items || []
}

onMounted(async () => {
  const data = await api.appMine()
  const all = data.records || []
  // 只展示已出结果（有得分或已有结论）的申报
  records.value = all.filter((r) => r.totalScore !== null || r.finalStatus === 1 || r.finalStatus === 2)
  if (records.value.length) {
    pick.value = records.value[0].id
    await onPick(pick.value)
  }
})
</script>

<style scoped>
.banner { display: flex; align-items: center; gap: 20px; border-left: 4px solid var(--brand); }
.banner.pass { border-left-color: var(--ok); background: linear-gradient(96deg, #f3faf6, #fff 45%); }
.banner.fail { border-left-color: var(--danger); background: linear-gradient(96deg, #fdf5f4, #fff 45%); }
.bl-t { font-size: 19px; font-weight: 600; color: var(--t1); font-family: 'Songti SC', 'SimSun', serif; }
.banner.pass .bl-t { color: var(--ok); }
.banner.fail .bl-t { color: var(--danger); }
.bl-s { font-size: 13px; color: var(--t3); margin-top: 5px; }
.br { margin-left: auto; text-align: right; }
.score { font-size: 34px; line-height: 38px; font-weight: 600; color: var(--brand); font-variant-numeric: tabular-nums; }
.score-l { font-size: 12px; color: var(--t3); }

.grid2 { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; align-items: start; }
.timeline { padding-left: 4px; }
.tl { display: flex; align-items: center; gap: 10px; padding: 9px 0; border-bottom: 1px dashed #eae4d8; }
.tl:last-child { border-bottom: none; }
.tl-dot { width: 7px; height: 7px; border-radius: 50%; background: #ddd6c6; }
.tl-dot.on { background: var(--brand); }
.tl-dot.now { background: var(--warn); box-shadow: 0 0 0 3px rgba(201, 138, 24, 0.13); }
.tl-name { font-size: 13px; color: var(--t2); width: 76px; }

.explain p { margin: 0 0 10px; font-size: 13px; line-height: 1.9; color: var(--t2); }
.explain b { color: var(--brand); }
.sumline { display: flex; justify-content: space-between; padding: 6px 0; font-size: 13px; color: var(--t3); }
.sumline b { color: var(--t1); font-weight: 500; }
</style>
