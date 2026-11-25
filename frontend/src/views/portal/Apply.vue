<template>
  <div class="portal-body">
    <div class="page-head">
      <div>
        <h1>在线填报</h1>
        <p>先做资格预检，通过后再提交；材料提交后即锁定，只有被退回才能修改</p>
      </div>
      <div class="right">
        <el-button @click="$router.push('/portal/applications')">我的申报</el-button>
      </div>
    </div>

    <div class="grid2">
      <div>
        <div class="card">
          <div class="card-head">
            <h2>1. 选择申报批次</h2>
            <div class="right">{{ open1.length }} 个批次正在申报</div>
          </div>
          <el-empty v-if="!open1.length" description="当前没有开放申报的批次" :image-size="70" />
          <div v-for="n in open1" :key="n.id" class="batch" :class="{ on: form.noticeId === n.id }" @click="pick(n)">
            <div class="bmain">
              <div class="bt">{{ n.title }}</div>
              <div class="sub">{{ n.noticeNo }} · 申报期 {{ n.startDate }} 至 {{ n.endDate }}</div>
            </div>
            <div class="bright">
              <span class="pill brand">{{ n.level }}</span>
              <div class="sub" style="margin-top: 4px">名额 {{ n.quota }} 人</div>
            </div>
          </div>
          <div v-if="form.noticeId" class="cond">
            <span class="k">申报条件</span>
            <p>{{ currentNotice?.conditions || '见人事处通知' }}</p>
          </div>
        </div>

        <div class="card">
          <div class="card-head">
            <h2>2. 填写材料条目</h2>
            <div class="right">{{ form.items.length }} 项 / 建议 3 项以上</div>
          </div>
          <div v-for="(it, i) in form.items" :key="i" class="rowitem">
            <div class="rhead">
              <span class="idx">{{ i + 1 }}</span>
              <span class="sub">材料条目</span>
              <el-button link type="danger" style="margin-left: auto" @click="form.items.splice(i, 1)">移除</el-button>
            </div>
            <el-form label-width="76px" label-position="left">
              <el-form-item label="类别">
                <el-select v-model="it.category" style="width: 180px">
                  <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
                </el-select>
              </el-form-item>
              <el-form-item label="名称">
                <el-input v-model="it.title" maxlength="60" placeholder="如：基于深度学习的图像识别研究（论文）" />
              </el-form-item>
              <el-form-item label="说明">
                <el-input v-model="it.detail" type="textarea" :rows="2" maxlength="200" show-word-limit
                  placeholder="发表刊物、时间、本人排名等" />
              </el-form-item>
              <el-form-item label="佐证图">
                <ImageUpload v-model="it.cover" biz-type="material" tip="材料封面或首页扫描件，可选" />
              </el-form-item>
            </el-form>
          </div>
          <el-button style="width: 100%" @click="addItem()">+ 添加材料条目</el-button>
        </div>

        <div class="card">
          <div class="card-head">
            <h2>3. 补充说明</h2>
          </div>
          <el-input v-model="form.materials" type="textarea" :rows="4" maxlength="500" show-word-limit
            placeholder="材料清单总述、需要说明的特殊情况（可选）" />
        </div>
      </div>

      <div>
        <div class="card" style="position: sticky; top: 0">
          <div class="card-head">
            <h2>资格预检</h2>
            <div class="right">
              <span class="pill" :class="check.passed ? 'success' : 'warning'">
                {{ check.passed ? '全部通过' : '待核验' }}
              </span>
            </div>
          </div>
          <div v-if="!check.items" class="sub" style="padding: 8px 0 14px">
            点击下方按钮，系统按「从教年限 / 年均课时 / 材料完整性」三项逐一核对。
          </div>
          <div v-for="it in check.items || []" :key="it.name" class="chk">
            <span class="cd" :class="it.passed ? 'ok' : 'no'">{{ it.passed ? '✓' : '!' }}</span>
            <div>
              <div class="cn">{{ it.name }}</div>
              <div class="sub">要求 {{ it.standard }} · 实际 {{ it.actual }}</div>
            </div>
          </div>

          <el-divider style="margin: 14px 0" />

          <div class="sumline"><span>申报批次</span><b>{{ currentNotice?.noticeNo || '未选择' }}</b></div>
          <div class="sumline"><span>申报职称</span><b>{{ form.title || '—' }}</b></div>
          <div class="sumline"><span>材料条目</span><b>{{ form.items.length }} 项 / {{ catCount }} 类</b></div>

          <el-button style="width: 100%; margin-top: 16px" @click="runCheck">开始资格预检</el-button>
          <el-button type="primary" style="width: 100%; margin: 10px 0 0" :loading="saving" @click="submit">
            提交申报
          </el-button>
          <div class="sub" style="margin-top: 10px; line-height: 1.7">
            提交后材料锁定，进入学院初审。若被退回，可在「我的申报」中修改后重新提交。
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import api from '../../api'
import ImageUpload from '../../components/ImageUpload.vue'

const router = useRouter()
const open1 = ref([])
const currentNotice = ref(null)
const categories = ['论文', '项目', '获奖', '教材', '专利']
const saving = ref(false)
const check = reactive({ passed: false, items: null })
const form = reactive({ noticeId: null, title: '', materials: '', items: [] })

const catCount = computed(() => new Set(form.items.map((i) => i.category)).size)

function pick(n) {
  form.noticeId = n.id
  form.title = n.level
  currentNotice.value = n
}

function addItem(category) {
  const preset = ['论文', '项目', '获奖', '教材', '专利']
  const used = form.items.map((i) => i.category)
  // 默认错开类别：优先选还没用过的，让 3 条材料天然覆盖多个类别
  const pick = category || preset.find((c) => !used.includes(c)) || preset[form.items.length % preset.length]
  form.items.push({ category: pick, title: '', detail: '', cover: '' })
}

async function runCheck() {
  const data = await api.appPrecheck({ materialCount: form.items.length })
  check.items = data.items
  check.passed = data.passed
}

async function submit() {
  if (!form.noticeId) {
    ElMessage.warning('请先选择申报批次')
    return
  }
  const valid = form.items.filter((i) => i.title && i.title.trim())
  if (valid.length < 3) {
    ElMessage.warning('至少需要 3 项填写完整的材料')
    return
  }
  if (!check.items) {
    await runCheck()
  }
  if (!check.passed) {
    ElMessage.warning('资格预检未通过，暂不能提交')
    return
  }
  saving.value = true
  try {
    const res = await api.appCreate({
      noticeId: form.noticeId,
      title: form.title,
      materials: form.materials,
      materialCount: valid.length,
      items: valid
    })
    ElMessage.success(`申报已提交，编号 ${res.appNo}`)
    router.push('/portal/applications')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const list = await api.reviewNoticeList()
  // 申报中的批次排在前面，默认选中它；未开始的批次只作参考
  open1.value = list
    .filter((n) => n.status === 1 || n.status === 0)
    .sort((a, b) => (a.status === 1 ? 0 : 1) - (b.status === 1 ? 0 : 1))
  if (open1.value.length) pick(open1.value[0])
  addItem()
  addItem()
  addItem()
})
</script>

<style scoped>
.grid2 { display: grid; grid-template-columns: 1.5fr 1fr; gap: 16px; align-items: start; }

.batch { display: flex; gap: 14px; align-items: center; padding: 13px 15px; border: 1px solid #eae4d8; border-radius: 9px; cursor: pointer; margin-bottom: 10px; transition: all 0.16s; }
.batch:hover { border-color: #cdc3ab; }
.batch.on { border-color: var(--brand); background: #f7f9fc; box-shadow: 0 0 0 3px rgba(43, 76, 126, 0.07); }
.bmain { flex: 1; min-width: 0; }
.bt { font-size: 14px; color: var(--t1); font-weight: 500; font-family: 'Songti SC', 'SimSun', serif; }
.bright { text-align: right; }

.cond { border-top: 1px dashed #e6e0d2; margin-top: 12px; padding-top: 12px; }
.cond .k { font-size: 12px; color: var(--t3); }
.cond p { margin: 6px 0 0; font-size: 13px; color: var(--t2); line-height: 1.8; }

.rowitem { border: 1px solid #eae4d8; border-radius: 9px; padding: 12px 15px 6px; margin-bottom: 12px; }
.rhead { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.idx { width: 20px; height: 20px; border-radius: 50%; background: #f0ece1; color: #8b8269; font-size: 11px; display: grid; place-items: center; }

.chk { display: flex; gap: 10px; padding: 9px 0; align-items: flex-start; }
.cd { width: 20px; height: 20px; border-radius: 50%; display: grid; place-items: center; font-size: 12px; flex: 0 0 20px; margin-top: 1px; }
.cd.ok { background: rgba(47, 125, 95, 0.12); color: var(--ok); }
.cd.no { background: rgba(192, 69, 63, 0.12); color: var(--danger); }
.cn { font-size: 13px; color: var(--t1); font-weight: 500; }

.sumline { display: flex; justify-content: space-between; padding: 6px 0; font-size: 13px; color: var(--t3); }
.sumline b { color: var(--t1); font-weight: 500; }
</style>
