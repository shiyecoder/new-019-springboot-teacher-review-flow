<template>
  <div class="shell">
    <aside class="side" :class="sideClass">
      <div class="logo">
        <span class="mark">评</span>
        <span>职称评审<small>REVIEW &amp; SCORE</small></span>
      </div>
      <nav class="nav">
        <template v-for="(m, i) in menus" :key="m.id || i">
          <div v-if="!m.children || !m.children.length" class="item" :class="{ on: isActive(m.path) }">
            <router-link :to="m.path || '/'">
              <el-icon class="ic"><component :is="iconOf(m.icon)" /></el-icon>
              <span>{{ m.name }}</span>
            </router-link>
          </div>
          <template v-else>
            <div class="group">{{ m.name }}</div>
            <div v-for="c in m.children" :key="c.id" class="item" :class="{ on: isActive(c.path) }">
              <router-link :to="c.path">
                <el-icon class="ic"><component :is="iconOf(c.icon)" /></el-icon>
                <span>{{ c.name }}</span>
              </router-link>
            </div>
          </template>
        </template>
      </nav>
    </aside>

    <div class="main">
      <header class="top">
        <div class="crumb">职称评审 / <b>{{ title }}</b></div>
        <div class="chip">{{ chip }}</div>
        <div class="spacer"></div>
        <el-dropdown trigger="click" @command="onCommand">
          <div class="who">
            <el-avatar :size="30" :src="avatar" class="ava">{{ initial }}</el-avatar>
            <span>{{ user.realName || user.username }} · {{ roleLabel }}</span>
            <el-icon style="font-size: 12px; color: #aab4c5"><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人信息</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>
      <div class="content">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown, Bell, Document, Key, List, Odometer, Reading, ScaleToOriginal,
  School, Tickets, TrendCharts, User, UserFilled
} from '@element-plus/icons-vue'
import api from '../api'
import { clearAuth, setMenus, setUser, state } from '../store/user'

const route = useRoute()
const router = useRouter()
const user = computed(() => state.user || {})
const menus = computed(() => state.menus || [])
const title = computed(() => route.meta.title || '评审工作台')
const roleLabel = computed(() => user.value.roleName || '用户')
const avatar = computed(() => user.value.avatar || '')
const initial = computed(() => (user.value.realName || 'U').slice(0, 1))

// 角色换色：管理员/人事处靛蓝、学院墨绿、专家紫灰
const sideClass = computed(() => {
  const r = user.value.roleCode
  if (r === 'college') return 'green'
  if (r === 'expert') return 'violet'
  return ''
})

const chip = computed(() => {
  const r = user.value.roleCode
  if (r === 'college') return `${user.value.collegeName || '学院'} · 初审员`
  if (r === 'expert') return '评审专家 · 盲审'
  return '2026 年度职称评审 · 第一批'
})

const ICONS = {
  dashboard: Odometer, notice: Bell, apply: Tickets, audit: ScaleToOriginal,
  expert: UserFilled, score: TrendCharts, rank: TrendCharts, college: School,
  user: User, role: Key, menu: List, log: Document
}
function iconOf(key) {
  return ICONS[key] || List
}

function isActive(path) {
  return path && (route.path === path || route.path.startsWith(path + '/'))
}

async function loadMenus() {
  if (!state.menus.length) {
    setMenus(await api.menus())
  }
}

async function refreshProfile() {
  const data = await api.profile()
  setUser({ ...data })
}

function onCommand(cmd) {
  if (cmd === 'profile') {
    router.push(user.value.roleCode === 'teacher' ? '/portal/profile' : '/profile')
  } else if (cmd === 'logout') {
    logout()
  }
}

async function logout() {
  try {
    await api.logout()
  } catch (e) {
    // 退出接口失败也要清本地登录态
  }
  clearAuth()
  router.replace('/login')
}

onMounted(async () => {
  try {
    await loadMenus()
    await refreshProfile()
  } catch (e) {
    // 401 已由拦截器跳登录
  }
})
</script>

<style scoped>
.shell { display: flex; height: 100vh; overflow: hidden; }
.side { width: 220px; flex: 0 0 220px; background: var(--brand-700); color: #fff; padding: 18px 0; overflow-y: auto; }
.side.green { background: #24544a; }
.side.violet { background: #443a5c; }
.logo { display: flex; align-items: center; gap: 10px; padding: 0 20px 18px; font-size: 15px; font-weight: 600; letter-spacing: 0.5px; }
.logo .mark { width: 30px; height: 30px; border-radius: 8px; background: linear-gradient(135deg, #e8eef8, #c7d6ec); color: var(--brand-700); display: grid; place-items: center; font-weight: 700; }
.logo small { display: block; font-size: 10px; font-weight: 400; opacity: 0.55; letter-spacing: 1.2px; }
.nav .group { font-size: 11px; opacity: 0.45; padding: 15px 20px 6px; letter-spacing: 1px; }
.nav .item a { display: flex; align-items: center; gap: 9px; height: 40px; padding: 0 20px; font-size: 14px; opacity: 0.82; position: relative; }
.nav .item a:hover { opacity: 1; background: rgba(255, 255, 255, 0.06); }
.nav .item.on a { opacity: 1; background: rgba(255, 255, 255, 0.12); font-weight: 500; }
.nav .item.on a::before { content: ''; position: absolute; left: 0; top: 9px; bottom: 9px; width: 3px; border-radius: 0 3px 3px 0; background: #d8b06a; }
.nav .ic { font-size: 16px; opacity: 0.9; }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.top { height: 56px; flex: 0 0 56px; background: #fff; border-bottom: 1px solid var(--line); display: flex; align-items: center; padding: 0 22px; gap: 16px; }
.crumb { font-size: 13px; color: var(--t3); }
.crumb b { color: var(--t1); font-weight: 500; }
.chip { height: 28px; padding: 0 12px; border-radius: 14px; background: var(--brand-100); color: var(--brand); font-size: 12px; display: flex; align-items: center; }
.spacer { flex: 1; }
.who { display: flex; align-items: center; gap: 8px; font-size: 13px; color: var(--t2); cursor: pointer; outline: none; }
.ava { background: var(--brand); color: #fff; font-size: 12px; }
.content { flex: 1; padding: 20px; overflow-y: auto; }
</style>
