<template>
  <div class="portal-body">
    <div class="page-head">
      <div>
        <h1>通知公告</h1>
        <p>人事处发布的评审通知、政策解读与结果公示都在这里</p>
      </div>
    </div>

    <div class="card">
      <div class="card-head">
        <h2>评审批次</h2>
        <div class="right">{{ notices.length }} 个批次</div>
      </div>
      <div v-for="n in notices" :key="n.id" class="nrow" @click="open(n)">
        <div class="nd">
          <div class="nd-d">{{ (n.startDate || '').slice(5) }}</div>
          <div class="nd-y">{{ (n.startDate || '').slice(0, 4) }}</div>
        </div>
        <div class="nmain">
          <div class="nt">
            {{ n.title }}
            <span class="pill" :class="NOTICE_STATUS[n.status]?.type" style="margin-left: 8px">
              {{ NOTICE_STATUS[n.status]?.text }}
            </span>
          </div>
          <div class="sub">{{ n.noticeNo }} · {{ n.level }} · 名额 {{ n.quota }} 人 · {{ n.startDate }} 至 {{ n.endDate }}</div>
        </div>
        <el-button link type="primary">查看</el-button>
      </div>
      <el-empty v-if="!notices.length" description="暂无评审批次" :image-size="80" />
    </div>

    <div class="card">
      <div class="card-head">
        <h2>站内公告</h2>
        <div class="right">{{ list.length }} 条</div>
      </div>
      <div v-for="n in list" :key="n.id" class="ann" @click="openAnn(n)">
        <img v-if="n.cover" :src="n.cover" alt="" />
        <div v-else class="ann-ph">公告</div>
        <div class="ann-main">
          <div class="ann-t">{{ n.title }}</div>
          <div class="ann-s">{{ brief(n.content) }}</div>
          <div class="sub nums" style="margin-top: 5px">{{ formatDateTime(n.publishAt) }}</div>
        </div>
      </div>
      <el-empty v-if="!list.length" description="暂无公告" :image-size="80" />
    </div>

    <el-dialog v-model="dlg" :title="cur.title" width="640px">
      <div class="kv">
        <span>批次编号</span><b class="nums">{{ cur.noticeNo }}</b>
        <span>申报职称</span><b>{{ cur.level }}</b>
        <span>名额</span><b class="nums">{{ cur.quota }} 人</b>
        <span>申报期</span><b class="nums">{{ cur.startDate }} 至 {{ cur.endDate }}</b>
      </div>
      <el-divider style="margin: 14px 0" />
      <div class="body-text">{{ cur.conditions || '申报条件见人事处通知。' }}</div>
      <template #footer>
        <el-button @click="dlg = false">关闭</el-button>
        <el-button v-if="cur.status === 1" type="primary" @click="$router.push('/portal/apply')">去填报</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="adlg" :title="ann.title" width="620px">
      <img v-if="ann.cover" :src="ann.cover" style="width: 100%; border-radius: 8px; margin-bottom: 14px" alt="" />
      <div class="body-text">{{ ann.content }}</div>
      <div class="sub" style="margin-top: 14px">发布于 {{ formatDateTime(ann.publishAt) }}</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import api from '../../api'
import { formatDateTime, NOTICE_STATUS } from '../../utils/format'

const notices = ref([])
const list = ref([])
const dlg = ref(false)
const adlg = ref(false)
const cur = reactive({})
const ann = reactive({})

function brief(text) {
  const s = String(text || '').replace(/\s+/g, ' ')
  return s.length > 80 ? s.slice(0, 80) + '…' : s
}

function open(n) {
  Object.assign(cur, n)
  dlg.value = true
}

function openAnn(n) {
  Object.assign(ann, n)
  adlg.value = true
}

onMounted(async () => {
  notices.value = await api.reviewNoticeList()
  list.value = await api.noticeList()
})
</script>

<style scoped>
.nrow { display: flex; gap: 14px; align-items: center; padding: 13px 0; border-bottom: 1px dashed #e6e0d2; cursor: pointer; }
.nrow:last-child { border-bottom: none; }
.nd { width: 52px; flex: 0 0 52px; text-align: center; }
.nd-d { font-size: 17px; font-weight: 600; color: var(--brand); font-family: 'Songti SC', serif; }
.nd-y { font-size: 11px; color: var(--t3); }
.nmain { flex: 1; min-width: 0; }
.nt { font-size: 14px; color: var(--t1); font-weight: 500; font-family: 'Songti SC', 'SimSun', serif; }

.ann { display: flex; gap: 14px; padding: 13px 0; border-bottom: 1px dashed #e6e0d2; cursor: pointer; }
.ann:last-child { border-bottom: none; }
.ann img { width: 132px; height: 84px; border-radius: 7px; object-fit: cover; flex: 0 0 132px; }
.ann-ph {
  width: 132px; height: 84px; border-radius: 7px; flex: 0 0 132px; background: #f0ece1;
  color: #b6ad97; font-size: 13px; display: grid; place-items: center; font-family: 'Songti SC', serif;
}
.ann-main { flex: 1; min-width: 0; }
.ann-t { font-size: 15px; color: var(--t1); font-weight: 500; font-family: 'Songti SC', 'SimSun', serif; }
.ann-s { font-size: 12px; color: var(--t3); line-height: 1.8; margin-top: 4px; }

.kv { display: grid; grid-template-columns: 84px 1fr 84px 1fr; gap: 10px; font-size: 13px; }
.kv span { color: var(--t3); }
.kv b { color: var(--t1); font-weight: 500; }
.body-text { font-size: 14px; line-height: 1.95; color: var(--t2); white-space: pre-wrap; }
</style>
