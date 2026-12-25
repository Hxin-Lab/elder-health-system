<template>
  <div class="community-manage">
    <div class="page-header">
      <h2>社区管理</h2>
      <el-button type="primary" @click="openAdd()"><el-icon><Plus /></el-icon> 新增社区</el-button>
    </div>

    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" stripe style="width:100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="communityName" label="社区名称" min-width="160" />
        <el-table-column label="所属区域" min-width="200">
          <template #default="{ row }">
            {{ getRegionPath(row.regionId) }}
          </template>
        </el-table-column>
        <el-table-column prop="address" label="地址" min-width="200" show-overflow-tooltip />
        <el-table-column prop="contactPhone" label="联系电话" width="140" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="openEdit(row)">编辑</el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑社区' : '新增社区'" width="500px" align-center :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="社区名称" prop="communityName">
          <el-input v-model="form.communityName" placeholder="请输入社区名称" />
        </el-form-item>
        <el-form-item label="所在区域" prop="regionId">
          <el-cascader v-model="form.regionPath" :options="regionTree" placeholder="请选择省/市/区" style="width:100%" clearable @change="onCascaderChange" />
        </el-form-item>
        <el-form-item label="详细地址" prop="address">
          <el-input v-model="form.address" placeholder="请输入详细地址" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="form.contactPhone" placeholder="请输入联系电话" maxlength="20" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible=false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const list = ref([])
const dialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const formRef = ref(null)
const editId = ref(null)
const regionMap = ref({})
const regionById = ref({})
const regionTree = ref([])

const form = reactive({
  communityName: '',
  regionId: null,
  regionPath: [],
  address: '',
  contactPhone: ''
})

const rules = {
  communityName: [{ required: true, message: '请输入社区名称', trigger: 'blur' }],
  regionId: [{ required: true, message: '请选择所在区域', trigger: 'change' }],
}

async function loadRegions() {
  try {
    const res = await request.get('/api/common/region/all')
    if (res.code !== 200) return
    const all = res.data || []
    all.forEach(r => { regionById.value[r.id] = r })

    // 构建三级树结构：省 → 市 → 区
    const provinces = all.filter(r => r.level === 1)
    const cities = all.filter(r => r.level === 2)
    const districts = all.filter(r => r.level === 3)
    regionTree.value = provinces.map(p => ({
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

    // 构建区域名称映射（省/市/区三级）
    all.forEach(r => {
      if (r.level === 1) {
        regionMap.value[r.id] = r.regionName
      } else if (r.level === 2 && regionById.value[r.parentId]) {
        const province = regionById.value[r.parentId]
        regionMap.value[r.id] = `${province.regionName} / ${r.regionName}`
      } else if (r.level === 3 && regionById.value[r.parentId]) {
        const city = regionById.value[r.parentId]
        const province = city ? regionById.value[city.parentId] : null
        regionMap.value[r.id] = [province?.regionName || '', city?.regionName || '', r.regionName].filter(Boolean).join(' / ')
      }
    })
  } catch (e) {
    console.error('加载区域数据失败:', e)
  }
}

function onCascaderChange(val) {
  form.regionId = val ? val[val.length - 1] : null
}

function getRegionPath(regionId) {
  return regionMap.value[regionId] || `区域#${regionId}`
}

async function fetchList() {
  loading.value = true
  try {
    // 一次性获取所有社区
    const commRes = await request.get('/api/common/region/community/all')
    if (commRes.code === 200) {
      list.value = commRes.data || []
    }
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function openAdd() {
  isEdit.value = false
  editId.value = null
  Object.assign(form, { communityName: '', regionId: null, regionPath: [], address: '', contactPhone: '' })
  dialogVisible.value = true
}

function openEdit(row) {
  isEdit.value = true
  editId.value = row.id
  form.communityName = row.communityName
  form.address = row.address || ''
  form.contactPhone = row.contactPhone || ''

  // 回显省市区
  const dist = regionById.value[row.regionId]
  if (dist) {
    const city = regionById.value[dist.parentId]
    const province = city ? regionById.value[city.parentId] : null
    form.regionPath = [province?.id, city?.id, dist.id].filter(Boolean)
    form.regionId = dist.id
  } else {
    form.regionPath = []
    form.regionId = null
  }
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const data = {
      communityName: form.communityName,
      regionId: form.regionId,
      address: form.address,
      contactPhone: form.contactPhone
    }
    if (isEdit.value) {
      await request.put(`/api/common/region/community/${editId.value}`, data)
      ElMessage.success('更新成功')
    } else {
      await request.post('/api/common/region/community', data)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchList()
  } catch (e) {
    ElMessage.error(e?.msg || e?.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

function handleDelete(row) {
  ElMessageBox.confirm(`确定删除社区「${row.communityName}」吗？`, '确认', { type: 'warning' })
    .then(async () => {
      try {
        await request.delete(`/api/common/region/community/${row.id}`)
        ElMessage.success('已删除')
        fetchList()
      } catch (e) {
        ElMessage.error(e?.msg || e?.message || '删除失败')
      }
    })
    .catch(() => {})
}

onMounted(() => {
  loadRegions().finally(() => fetchList())
})
</script>

<style scoped>
.community-manage { padding:20px; }
.page-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:16px; }
.page-header h2 { margin:0; font-size:20px; }
</style>
