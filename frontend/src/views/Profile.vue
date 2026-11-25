<template>
  <div>
    <div class="page-head">
      <div>
        <h1>个人信息</h1>
        <p>维护联系方式与头像；密码修改后需重新登录</p>
      </div>
    </div>

    <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 16px">
      <div class="card">
        <div class="card-head"><h2>基本资料</h2></div>
        <el-form :model="form" label-width="90px">
          <el-form-item label="登录账号">
            <el-input :model-value="form.username" disabled />
          </el-form-item>
          <el-form-item label="真实姓名">
            <el-input v-model="form.realName" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" />
          </el-form-item>
          <el-form-item label="所属单位">
            <el-input :model-value="form.collegeName || '—'" disabled />
          </el-form-item>
          <el-form-item label="当前角色">
            <el-input :model-value="form.roleName || form.roleCode" disabled />
          </el-form-item>
          <el-form-item label="头像">
            <ImageUpload v-model="form.avatar" biz-type="avatar" tip="头像会在右上角同步显示，建议 1:1 正方形" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div class="card">
        <div class="card-head"><h2>修改密码</h2></div>
        <el-form :model="pwd" label-width="90px">
          <el-form-item label="原密码" required>
            <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="请输入原密码" />
          </el-form-item>
          <el-form-item label="新密码" required>
            <el-input v-model="pwd.newPassword" type="password" show-password placeholder="不少于 6 位" />
          </el-form-item>
          <el-form-item label="确认密码" required>
            <el-input v-model="pwd.confirm" type="password" show-password placeholder="再次输入新密码" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="changing" @click="changePwd">修改密码</el-button>
          </el-form-item>
        </el-form>

        <div class="card-head" style="margin-top: 8px"><h2>账号信息</h2></div>
        <div class="info-line"><span>最后登录</span><b>{{ formatDateTime(form.lastLoginAt) }}</b></div>
        <div class="info-line"><span>从教年限</span><b>{{ form.workYears ?? '—' }} 年</b></div>
        <div class="info-line"><span>年均课时</span><b>{{ form.teachingHours ?? '—' }} 学时</b></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api'
import ImageUpload from '../components/ImageUpload.vue'
import { formatDateTime } from '../utils/format'
import { clearAuth, setUser } from '../store/user'

const form = reactive({})
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const saving = ref(false)
const changing = ref(false)

async function load() {
  Object.assign(form, await api.profile())
}

async function save() {
  saving.value = true
  try {
    await api.updateProfile({ realName: form.realName, phone: form.phone, avatar: form.avatar })
    setUser({ realName: form.realName, phone: form.phone, avatar: form.avatar })
    ElMessage.success('资料已保存')
  } finally {
    saving.value = false
  }
}

async function changePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) {
    ElMessage.warning('请填写完整')
    return
  }
  if (pwd.newPassword !== pwd.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  changing.value = true
  try {
    await api.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码已修改，请重新登录')
    clearAuth()
    location.hash = '#/login'
  } finally {
    changing.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.info-line { display: flex; justify-content: space-between; align-items: center; height: 38px; border-bottom: 1px dashed #eff3f8; font-size: 13px; color: var(--t3); }
.info-line b { color: var(--t1); font-weight: 500; }
</style>
