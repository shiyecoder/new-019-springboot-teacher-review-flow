<template>
  <div class="portal-body">
    <div class="hero" :style="heroStyle">
      <div class="hero-in">
        <span class="tag">{{ active ? '正在进行' : '暂无批次' }}</span>
        <h1>{{ active ? active.title : '本年度职称评审尚未启动' }}</h1>
        <p v-if="active">
          <span class="lv">{{ active.level }}</span>
          名额 <b>{{ active.quota }}</b> 人 · 申报期 {{ active.startDate }} 至 {{ active.endDate }}
        </p>
        <p v-else>请留意人事处通知，可先在「我的申报」查看历史记录</p>
        <div class="hero-btns">
          <el-button type="primary" :disabled="!active" @click="$router.push('/portal/apply')">在线填报</el-button>
          <el-button @click="$router.push('/portal/notices')">查看通知</el-button>
        </div>
      </div>
    </div>

    <div class="metrics" style="margin: 18px 0">
      <div class="metric">
        <div class="icon">报</div>
        <div>
          <div class="value">{{ mine.total || 0 }}</div>
          <div class="label">我的申报</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon green">通</div>
        <div>
          <div class="value">{{ mine.approved || 0 }}</div>
          <div class="label">已通过</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon blue">进</div>
        <div>
          <div class="value">{{ mine.running || 0 }}</div>
          <div class="label">评审进行中</div>
        </div>
      </div>
      <div class="metric">
        <div class="icon acc">材</div>
        <div>
          <div class="value">{{ items.length }}</div>
          <div class="label">当前申报材料</div>
        </div>
      </div>
    </div>

    <div class="grid2">
      <div class="card">
        <div class="card-head">
          <h2>申报进度</h2>
          <div class="right" v-if="last">
            {{ last.appNo }}
            <span class="pill" :class="statusPill">{{ statusText }}</span>
          </div>
        </div>
        <template v-if="last">
          <div class="steps">
            <template v-for="(s, i) in last.steps" :key="s.name">
              <div class="st" :class="{ done: s.state === 1, now: s.state === 2 }">
                <span class="dot-s">{{ s.state === 1 ? '✓' : i + 1 }}</span>
                <span>{{ s.name }}</span>
              </div>
              <span v-if="i < last.steps.length - 1" class="line" :class="{ done: s.state === 1 }"></span>
            </template>
          </div>
          <div class="sumbox">
            <div><span class="k">申报职称</span><b>{{ last.title }}</b></div>
            <div><span class="k">提交时间</span><b class="nums">{{ formatDateTime(last.submitTime) }}</b></div>
            <div><span class="k">递交材料</span><b class="nums">{{ items.length }} 项</b></div>
            <div><span class="k">当前得分</span><b class="nums">{{ formatScore(last.totalScore) }}</b></div>
          </div>
          <div class="cat-row">
            <span v-for="c in catStat" :key="c.name" class="catchip">
              {{ c.name }} <b>{{ c.count }}</b>
            </span>
          </div>
        </template>
        <el-empty v-else description="还没有提交过申报" :image-size="80" />
      </div>

      <div class="card">
        <div class="card-head">
          <h2>通知公告</h2>
          <div class="right"><a style="color: var(--brand); cursor: pointer" @click="$router.push('/portal/notices')">全部 →</a></div>
        </div>
        <div v-for="n in notices" :key="n.id" class="nl" @click="openNotice(n)">
          <img v-if="n.cover" :src="n.cover" alt="" />
          <div v-else class="nl-ph">公告</div>
          <div class="nl-main">
            <div class="nl-t">{{ n.title }}</div>
            <div class="nl-s">{{ brief(n.content) }}</div>
          </div>
          <span class="sub nums">{{ formatDate(n.publishAt) }}</span>
        </div>
        <el-empty v-if="!notices.length" description="暂无公告" :image-size="70" />
      </div>
    </div>

    <div class="card" style="margin-top: 16px">
      <div class="card-head">
        <h2>资格自查</h2>
        <div class="right">提交前系统会按同样规则再校验一次</div>
      </div>
      <div class="quote">
        <div v-for="r in rules" :key="r.name" class="qrow">
          <span class="qdot">✓</span>
          <div>
            <b>{{ r.name }}</b>
            <span class="sub" style="margin-left: 8px">{{ r.desc }}</span>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="ndlg" :title="notice.title" width="620px">
      <div v-if="notice.cover" style="margin-bottom: 14px">
        <img :src="notice.cover" style="width: 100%; border-radius: 8px" alt="" />
      </div>
      <div class="notice-body">{{ notice.content }}</div>
      <div class="sub" style="margin-top: 14px">发布于 {{ formatDateTime(notice.publishAt) }}</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import api from '../../api'
import { formatDate, formatDateTime, formatScore, progressText } from '../../utils/format'

const mine = reactive({ total: 0, approved: 0, running: 0, last: null })
const notices = ref([])
const active = ref(null)
const items = ref([])
const ndlg = ref(false)
const notice = reactive({})

const rules = [
  { name: '从教年限', desc: '取得现职称后从事教学工作满 5 年' },
  { name: '年均课时', desc: '近三年年均课堂教学不少于 320 学时' },
  { name: '材料完整性', desc: '至少提交 3 项、且覆盖 2 个以上材料类别' },
  { name: '单位回避', desc: '评审专家由系统随机抽取，自动回避申报人所在单位' }
]

const heroStyle = computed(() => {
  const cover = active.value?.cover
  return cover ? { backgroundImage: `linear-gradient(100deg, rgba(43,76,126,.92), rgba(43,76,126,.62)), url(${cover})` } : {}
})

const last = computed(() => mine.last || null)
const statusText = computed(() => (last.value ? progressText(last.value) : '—'))
const statusPill = computed(() => {
  const t = statusText.value
  if (t === '已通过') return 'success'
  if (t === '未通过') return 'danger'
  if (t.includes('退回')) return 'warning'
  return 'brand'
})

// 材料按类别归并，首页只展示前 5 类
const catStat = computed(() => {
  const m = {}
  for (const it of items.value) m[it.category] = (m[it.category] || 0) + 1
  return Object.entries(m).map(([name, count]) => ({ name, count })).slice(0, 5)
})

function brief(text) {
  const s = String(text || '').replace(/\s+/g, ' ')
  return s.length > 34 ? s.slice(0, 34) + '…' : s
}

function openNotice(n) {
  Object.assign(notice, n)
  ndlg.value = true
}

onMounted(async () => {
  const list = await api.reviewNoticeList()
  active.value = list.find((n) => n.status === 1) || null
  const noticesAll = await api.noticeList()
  notices.value = noticesAll.slice(0, 4)

  const data = await api.appMine()
  Object.assign(mine, {
    total: data.total || 0,
    approved: data.approved || 0,
    running: data.running || 0,
    last: data.last || null
  })
  if (data.last?.id) {
    items.value = await api.appMaterials(data.last.id)
  }
})
</script>

<style scoped>
.hero {
  border-radius: 14px;
  background: linear-gradient(100deg, #2b4c7e, #3a5e93);
  color: #fff;
  background-size: cover;
  background-position: center;
  overflow: hidden;
}
.hero-in { padding: 30px 34px 28px; }
.hero .tag {
  display: inline-block;
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.18);
  margin-bottom: 12px;
}
.hero h1 { font-size: 25px; line-height: 36px; margin: 0 0 10px; color: #fff; font-weight: 600; }
.hero p { margin: 0; font-size: 13px; opacity: 0.88; }
.hero .lv { background: rgba(255, 255, 255, 0.16); padding: 2px 8px; border-radius: 4px; margin-right: 8px; }
.hero-btns { margin-top: 20px; display: flex; gap: 10px; }

.grid2 { display: grid; grid-template-columns: 1.32fr 1fr; gap: 16px; align-items: start; }

.sumbox { display: grid; grid-template-columns: 1fr 1fr; gap: 12px 20px; margin: 18px 0 14px; }
.sumbox .k { display: block; font-size: 12px; color: var(--t3); margin-bottom: 3px; }
.sumbox b { font-size: 14px; color: var(--t1); font-weight: 500; }

.cat-row { display: flex; gap: 8px; flex-wrap: wrap; }
.catchip { font-size: 12px; color: var(--t2); background: #f5f2ea; border-radius: 12px; padding: 4px 11px; }
.catchip b { color: var(--brand); }

.nl { display: flex; gap: 12px; align-items: center; padding: 11px 0; border-bottom: 1px dashed #e6e0d2; cursor: pointer; }
.nl:last-child { border-bottom: none; }
.nl img { width: 62px; height: 44px; border-radius: 6px; object-fit: cover; flex: 0 0 62px; }
.nl-ph {
  width: 62px; height: 44px; border-radius: 6px; flex: 0 0 62px;
  background: #f0ece1; color: #b6ad97; font-size: 12px;
  display: grid; place-items: center; font-family: 'Songti SC', serif;
}
.nl-main { min-width: 0; flex: 1; }
.nl-t { font-size: 14px; color: var(--t1); font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.nl-s { font-size: 12px; color: var(--t3); margin-top: 3px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.quote { border-left: 3px solid #d8cfb8; padding-left: 16px; }
.qrow { display: flex; gap: 10px; padding: 7px 0; align-items: baseline; }
.qdot { color: var(--ok); font-size: 12px; }
.qrow b { font-weight: 500; color: var(--t1); font-size: 14px; }
.notice-body { font-size: 14px; line-height: 1.9; color: var(--t2); white-space: pre-wrap; }
</style>
