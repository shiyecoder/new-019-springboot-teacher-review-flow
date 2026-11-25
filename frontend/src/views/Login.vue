<template>
  <div class="login">
    <div class="visual">
      <img :src="bg" alt="" />
      <div class="veil"></div>
      <div class="vtext">
        <div class="seal">评</div>
        <h1>教师职称评审<br />材料流转与打分系统</h1>
        <p>材料线上流转 · 两级审核留痕 · 专家盲审回避 · 分数自动汇总</p>
        <div class="vfoot">Academic Title Review Platform · 2026</div>
      </div>
    </div>

    <div class="panel">
      <div class="inner">
        <h2>账号登录</h2>
        <p class="sub">请使用学校统一分配的评审账号登录，不同角色进入各自工作台</p>

        <div class="tabs">
          <div v-for="(t, i) in tabs" :key="t.key" class="tab" :class="{ on: active === i }" @click="pickRole(i)">
            {{ t.label }}
          </div>
        </div>

        <div class="form">
          <label>登录账号</label>
          <el-input v-model="form.username" size="large" placeholder="请输入账号" @keyup.enter="submit" />
          <label style="margin-top: 14px">登录密码</label>
          <el-input v-model="form.password" type="password" size="large" show-password placeholder="请输入密码" @keyup.enter="submit" />
          <div class="row">
            <span class="mini">忘记密码请联系人事处师资科</span>
            <span class="mini link" @click="tip">找回</span>
          </div>
          <el-button class="submit" type="danger" :loading="loading" @click="submit">登 录</el-button>
        </div>

        <div class="divider"><span>演示账号（点击填入）</span></div>
        <div class="accs">
          <div v-for="a in accounts" :key="a.username" class="acc" @click="fill(a)">
            <img :src="a.avatar" alt="" />
            <b>{{ a.username }}</b>
            <span class="txt">{{ a.desc }}</span>
            <span class="pw">{{ a.password }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api'
import { roleHome, setLogin } from '../store/user'
import bg from '../assets/login-bg.jpg'

const router = useRouter()
const loading = ref(false)
const active = ref(0)
const form = reactive({ username: 'teacher01', password: '123456' })

const tabs = [
  { key: 'teacher', label: '申报教师' },
  { key: 'college', label: '学院初审员' },
  { key: 'hr', label: '人事处' },
  { key: 'expert', label: '评审专家' }
]

const accounts = [
  { username: 'teacher01', password: '123456', desc: '申报教师 · 王慧敏', avatar: '/uploads/seed/avatar/01.jpg', role: 0 },
  { username: 'college01', password: '123456', desc: '学院初审员 · 李文博', avatar: '/uploads/seed/avatar/04.jpg', role: 1 },
  { username: 'hr01', password: '123456', desc: '人事处 · 张启明', avatar: '/uploads/seed/avatar/02.jpg', role: 2 },
  { username: 'expert01', password: '123456', desc: '评审专家 · 陈立群', avatar: '/uploads/seed/avatar/05.jpg', role: 3 },
  { username: 'admin', password: 'admin123', desc: '系统管理员', avatar: '/uploads/seed/avatar/08.jpg', role: 2 }
]

function pickRole(i) {
  active.value = i
  const a = accounts.find((x) => x.role === i)
  if (a) {
    form.username = a.username
    form.password = a.password
  }
}

function fill(a) {
  form.username = a.username
  form.password = a.password
  active.value = a.role
}

function tip() {
  ElMessage.info('演示环境请使用下方演示账号登录')
}

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号与密码')
    return
  }
  loading.value = true
  try {
    const data = await api.login({ username: form.username, password: form.password })
    setLogin(data)
    ElMessage.success(`欢迎回来，${data.userInfo.realName || data.userInfo.username}`)
    router.replace(roleHome(data.userInfo.roleCode))
  } catch (e) {
    // 错误提示由拦截器统一弹出
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login { display: flex; height: 100vh; }
.visual { flex: 1; position: relative; overflow: hidden; }
.visual img { width: 100%; height: 100%; object-fit: cover; }
.veil { position: absolute; inset: 0; background: linear-gradient(120deg, rgba(29, 53, 87, 0.9), rgba(29, 53, 87, 0.45) 62%, rgba(178, 58, 72, 0.35)); }
.vtext { position: absolute; left: 64px; bottom: 80px; color: #fff; max-width: 520px; }
.seal { width: 52px; height: 52px; border: 2px solid rgba(255, 255, 255, 0.7); border-radius: 10px; display: grid; place-items: center; font-family: 'Songti SC', serif; font-size: 26px; margin-bottom: 20px; }
.vtext h1 { font-family: 'Songti SC', 'SimSun', serif; font-size: 34px; line-height: 1.42; margin: 0 0 14px; letter-spacing: 1px; }
.vtext p { margin: 0; font-size: 13px; opacity: 0.8; line-height: 24px; }
.vfoot { margin-top: 34px; font-size: 11px; letter-spacing: 2px; opacity: 0.55; }
.panel { width: 520px; flex: 0 0 520px; background: #fff; display: flex; align-items: center; justify-content: center; padding: 40px; }
.inner { width: 344px; }
.inner h2 { font-family: 'Songti SC', serif; font-size: 24px; margin: 0 0 6px; color: var(--t1); }
.sub { margin: 0 0 22px; font-size: 12px; color: var(--t3); line-height: 20px; }
.tabs { display: flex; gap: 4px; background: #f2f5fa; padding: 4px; border-radius: 8px; margin-bottom: 22px; }
.tab { flex: 1; text-align: center; height: 30px; line-height: 30px; font-size: 12px; color: var(--t3); border-radius: 6px; cursor: pointer; }
.tab.on { background: #fff; color: var(--brand); font-weight: 600; box-shadow: 0 1px 2px rgba(23, 32, 46, 0.08); }
label { display: block; font-size: 12px; color: var(--t3); margin-bottom: 6px; }
.row { display: flex; justify-content: space-between; margin: 6px 0 18px; }
.mini { font-size: 12px; color: var(--t3); }
.link { color: var(--brand); cursor: pointer; }
.submit { width: 100%; height: 42px; font-size: 15px; letter-spacing: 4px; background: var(--accent); border-color: var(--accent); }
.divider { display: flex; align-items: center; gap: 10px; margin: 24px 0 14px; color: var(--t4); font-size: 11px; }
.divider::before, .divider::after { content: ''; flex: 1; height: 1px; background: var(--line); }
.accs { display: grid; grid-template-columns: 1fr; gap: 7px; }
.acc { display: flex; align-items: center; gap: 9px; border: 1px solid var(--line); border-radius: 8px; padding: 6px 10px; cursor: pointer; background: #fbfcfe; }
.acc:hover { border-color: var(--brand); background: #f5f8fd; }
.acc img { width: 24px; height: 24px; border-radius: 50%; object-fit: cover; flex: 0 0 24px; }
.acc b { font-size: 12px; color: var(--t1); font-weight: 500; white-space: nowrap; flex: 0 0 74px; }
.acc .txt { font-size: 11px; color: var(--t3); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.acc .pw { margin-left: auto; font-size: 11px; color: var(--t4); font-variant-numeric: tabular-nums; white-space: nowrap; }
</style>
