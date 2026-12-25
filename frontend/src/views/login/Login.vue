<template>
  <div class="login-container">
    <div class="login-card">
      <div class="login-header">
        <h1 class="login-title">养老社区健康管理系统</h1>
        <p class="login-subtitle">欢迎回来，请登录您的账户</p>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large">
        <el-form-item label="手机号" prop="phone">
          <el-input ref="phoneRef" v-model="form.phone" placeholder="请输入手机号" :prefix-icon="UserIcon" maxlength="11" @keyup.enter="focusPassword" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input ref="passwordRef" v-model="form.password" type="password" placeholder="请输入密码" :prefix-icon="LockIcon" show-password @keyup.enter="handleLogin" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" class="login-btn" @click="handleLogin">{{ loading ? '登录中...' : '登 录' }}</el-button>
        </el-form-item>
      </el-form>
      <div class="login-footer">
        <span>没有账号？</span>
        <el-button link type="primary" @click="showRegister = true">立即注册</el-button>
      </div>
    </div>

    <el-dialog v-model="showRegister" title="注册新账号" width="400px" top="5vh" :close-on-click-modal="false" destroy-on-close>
      <el-form ref="regRef" :model="reg" :rules="regRules" label-position="top" size="default">
        <el-form-item label="手机号" prop="phone"><el-input v-model="reg.phone" placeholder="请输入手机号" maxlength="11" /></el-form-item>
        <el-form-item label="密码" prop="password"><el-input v-model="reg.password" type="password" placeholder="至少6位" show-password /></el-form-item>
        <el-form-item label="真实姓名" prop="realName"><el-input v-model="reg.realName" placeholder="请输入真实姓名" /></el-form-item>
        <el-form-item label="所在区域" prop="regionId">
          <el-cascader v-model="reg.regionId" :options="regionOptions" placeholder="请选择省/市/区" style="width:100%" clearable />
        </el-form-item>
        <el-form-item label="所属社区" prop="communityId">
          <el-select v-model="reg.communityId" placeholder="请先选择区域" style="width:100%" :disabled="!reg.regionId?.length" clearable filterable>
            <el-option v-for="item in communities" :key="item.id" :label="item.communityName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="注册身份" prop="roleCode">
          <el-radio-group v-model="reg.roleCode">
            <el-radio value="ELDER">长者</el-radio>
            <el-radio value="FAMILY">家属</el-radio>
            <el-radio value="VOLUNTEER">志愿者</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showRegister=false">取消</el-button>
        <el-button type="primary" :loading="regLoading" @click="handleRegister">{{ regLoading ? '注册中...' : '注册' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { setToken, setUser } from '@/utils/auth'
import request from '@/utils/request'

const router = useRouter()
const formRef = ref(null)
const phoneRef = ref(null)
const passwordRef = ref(null)
const loading = ref(false)
const showRegister = ref(false)
const regRef = ref(null)
const regLoading = ref(false)

const form = reactive({ phone: '', password: '' })

const phoneValidator = (rule, val, cb) => {
  if (!val) return cb(new Error('请输入手机号'))
  if (!/^1[3-9]\d{9}$/.test(val)) return cb(new Error('手机号格式不正确'))
  cb()
}

const rules = {
  phone: [{ required: true, validator: phoneValidator, trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, message: '密码至少6位', trigger: 'blur' }]
}

const roleHome = { ELDER: '/elder/dashboard', FAMILY: '/family/dashboard', VOLUNTEER: '/volunteer/task-hall', COMMUNITY_ADMIN: '/community/dashboard', SUPER_ADMIN: '/community/dashboard' }
const goHome = roles => { for (const r of roles) if (roleHome[r]) return roleHome[r]; return '/login' }

function focusPassword() {
  passwordRef.value?.focus()
}

const handleLogin = async () => {
  if (!(await formRef.value?.validate().catch(() => false))) return
  loading.value = true
  try {
    const res = await request.post('/api/common/auth/login', form)
    if (res.code === 200) {
      const { token, user } = res.data
      setToken(token); setUser(user)
      ElMessage.success('登录成功')
      router.push(goHome(user?.roles || []))
    } else ElMessage.error(res.msg || '登录失败')
  } catch (e) { ElMessage.error(e.message || '网络错误') }
  finally { loading.value = false }
}

const reg = reactive({ phone: '', password: '', realName: '', regionId: [], communityId: null, roleCode: 'ELDER' })
const regionOptions = ref([])
const communities = ref([])

async function loadRegionTree() {
  const res = await request.get('/api/common/region/all')
  if (res.code !== 200) return
  const all = res.data || []
  const byId = {}
  all.forEach(r => { byId[r.id] = r })
  const provinces = all.filter(r => r.level === 1)
  const cities = all.filter(r => r.level === 2)
  const districts = all.filter(r => r.level === 3)
  regionOptions.value = provinces.map(p => ({
    value: p.id,
    label: p.regionName,
    children: cities.filter(c => c.parentId === p.id).map(c => ({
      value: c.id,
      label: c.regionName,
      children: districts.filter(d => d.parentId === c.id).map(d => ({
        value: d.id,
        label: d.regionName
      }))
    }))
  }))
}

// 选中区域后自动加载社区列表（省/市/区 哪一级选中就查哪一级）
watch(() => reg.regionId, (val) => {
  communities.value = []
  if (val?.length) {
    const regionId = val[val.length - 1]  // 取最后选中的那一级
    request.get('/api/common/region/community/list', { params: { regionId } }).then(r => r.code === 200 && (communities.value = r.data))
  }
}, { deep: true })

const regRules = {
  phone: [{ required: true, validator: phoneValidator, trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, message: '至少6位', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  regionId: [{ required: true, type: 'array', min: 1, message: '请选择所在区域', trigger: 'change' }],
  communityId: [{ required: true, message: '请选择所属社区', trigger: 'change' }],
  roleCode: [{ required: true, message: '请选择身份', trigger: 'change' }]
}

const handleRegister = async () => {
  if (!(await regRef.value?.validate().catch(() => false))) return
  regLoading.value = true
  try {
    const res = await request.post('/api/common/auth/register', {
      phone: reg.phone, password: reg.password, realName: reg.realName,
      communityId: reg.communityId, roleCode: reg.roleCode
    })
    if (res.code === 200) {
      ElMessage.success('注册成功，请登录')
      showRegister.value = false
      form.phone = reg.phone
      Object.assign(reg, { phone: '', password: '', realName: '', regionId: [], communityId: null, roleCode: 'ELDER' })
    } else ElMessage.error(res.msg || '注册失败')
  } catch (e) { ElMessage.error(e.message || '网络错误') }
  finally { regLoading.value = false }
}

onMounted(() => {
  loadRegionTree()
  // 自动聚焦手机号输入框
  setTimeout(() => phoneRef.value?.focus(), 100)
})
</script>

<style scoped>
.login-container { min-height:100vh; display:flex; align-items:center; justify-content:center; background:linear-gradient(135deg,#E9F7F7,#F1EAF7); padding:20px; }
.login-card { width:100%; max-width:400px; background:#fff; border-radius:12px; padding:28px 24px; box-shadow:0 4px 20px rgba(0,0,0,.08); }
.login-header { text-align:center; margin-bottom:20px; }
.login-title { font-size:22px; font-weight:700; color:#303133; margin:0 0 6px; }
.login-subtitle { font-size:13px; color:#909399; margin:0; }
.login-btn { width:100%; height:40px; font-size:15px; border-radius:8px; margin-top:4px; }
.login-footer { text-align:center; margin-top:16px; font-size:13px; color:#909399; }
</style>
