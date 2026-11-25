<template>
  <div class="portal">
    <header class="portal-head">
      <div class="brand"><span class="seal">评</span>职称评审服务</div>
      <div class="links">
        <router-link v-for="m in navs" :key="m.path" :to="m.path" :class="{ on: isActive(m.path) }">
          {{ m.name }}
        </router-link>
      </div>
      <el-dropdown trigger="click" style="margin-left: auto" @command="onCommand">
        <div class="row-flex" style="cursor: pointer">
          <el-avatar :size="30" :src="user.avatar">{{ initial }}</el-avatar>
          <span style="font-size: 13px">{{ user.realName }} · {{ user.collegeName || '教师' }}</span>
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
    <router-view />
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown } from '@element-plus/icons-vue'
import api from '../api'
import { clearAuth, setMenus, setUser, state } from '../store/user'

const route = useRoute()
const router = useRouter()
const user = computed(() => state.user || {})
const initial = computed(() => (user.value.realName || 'T').slice(0, 1))

// 教师端导航同样来自后端菜单（按角色下发），保证与后台一致
const FALLBACK = [
  { name: '首页', path: '/portal/home' },
  { name: '我的申报', path: '/portal/applications' },
  { name: '在线填报', path: '/portal/apply' },
  { name: '评审结果', path: '/portal/result' },
  { name: '通知公告', path: '/portal/notices' }
]

const navs = computed(() => {
  const list = (state.menus || []).filter((m) => m.path && m.path.startsWith('/portal/'))
  return list.length ? list.map((m) => ({ name: m.name, path: m.path })) : FALLBACK
})

function isActive(path) {
  return route.path === path
}

function onCommand(cmd) {
  if (cmd === 'profile') {
    router.push('/portal/profile')
  } else {
    logout()
  }
}

async function logout() {
  try {
    await api.logout()
  } catch (e) {
    // 忽略退出接口异常
  }
  clearAuth()
  router.replace('/login')
}

onMounted(async () => {
  try {
    setMenus(await api.menus())
    setUser({ ...(await api.profile()) })
  } catch (e) {
    // 401 由拦截器处理
  }
})
</script>
