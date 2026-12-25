<template>
  <div class="announcement-list-container">
    <div class="header-bar">
      <h2 class="page-title">通知公告</h2>
      <el-button type="primary" @click="$router.push('/community/announcements/edit')">
        <el-icon><Plus /></el-icon> 发布公告
      </el-button>
    </div>

    <!-- Filters -->
    <el-card shadow="never" class="filter-card">
      <el-form :model="filter" inline>
        <el-form-item label="状态">
          <el-select v-model="filter.status" placeholder="全部" clearable style="width: 140px">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已发布" value="PUBLISHED" />
            <el-option label="已下架" value="OFFLINE" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期">
          <el-date-picker
            v-model="filter.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始"
            end-placeholder="结束"
            value-format="YYYY-MM-DD"
            style="width: 220px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column label="推送范围" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.pushType === 'ALL'" size="small">全部</el-tag>
            <el-tag v-else-if="row.pushType === 'ELDER'" size="small" type="success">仅长者</el-tag>
            <el-tag v-else-if="row.pushType === 'FAMILY'" size="small" type="warning">仅家属</el-tag>
            <el-tag v-else-if="row.pushType === 'VOLUNTEER'" size="small" type="info">仅志愿者</el-tag>
            <el-tag v-else size="small">{{ row.pushType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="publishedAt" label="发布日期" width="170">
          <template #default="{ row }">{{ formatTime(row.publishedAt || row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="290" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="viewDetail(row)">详情</el-button>
            <el-button type="primary" link size="small" @click="showReadDetail(row)">阅读记录</el-button>
            <el-button v-if="row.status !== 'OFFLINE'" type="primary" link size="small" @click="editAnnouncement(row)">编辑</el-button>
            <el-button
              v-if="row.status !== 'OFFLINE'"
              :type="row.status === 'PUBLISHED' ? 'warning' : 'success'"
              link
              size="small"
              @click="toggleStatus(row)"
            >
              {{ row.status === 'PUBLISHED' ? '下架' : '发布' }}
            </el-button>
            <el-button v-if="row.status === 'OFFLINE'" type="info" link size="small" disabled>已下架</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="page"
          :page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="fetchList"
          @size-change="fetchList"
        />
      </div>
    </el-card>

    <!-- 公告详情弹窗 -->
    <el-dialog v-model="detailVisible" title="公告详情" width="620px" align-center>
      <div v-if="detailRow">
        <h3 style="margin:0 0 8px">{{ detailRow.title }}</h3>
        <div style="font-size:12px;color:#909399;margin-bottom:12px;display:flex;align-items:center;gap:8px;flex-wrap:wrap">
          <StatusTag :status="detailRow.status" />
          <el-tag v-if="detailRow.pushType === 'ALL'" size="small">全部</el-tag>
          <el-tag v-else-if="detailRow.pushType === 'ELDER'" size="small">仅长者</el-tag>
          <el-tag v-else-if="detailRow.pushType === 'FAMILY'" size="small">仅家属</el-tag>
          <el-tag v-else-if="detailRow.pushType === 'VOLUNTEER'" size="small">仅志愿者</el-tag>
          <el-tag v-else size="small">{{ detailRow.pushType }}</el-tag>
          <span>{{ formatTime(detailRow.publishedAt || detailRow.createdAt) }}</span>
        </div>
        <img v-if="detailRow.coverImage" :src="detailRow.coverImage" style="width:100%;max-height:300px;object-fit:cover;border-radius:8px;margin-bottom:12px" />
        <el-divider style="margin:8px 0" />
        <div class="announcement-content" v-html="formatContent(detailRow.content)"></div>
      </div>
    </el-dialog>

    <!-- Read Detail Dialog -->
    <el-dialog v-model="readDialogVisible" title="已读详情" width="500px">
      <el-table :data="readRecords" v-loading="readLoading" stripe style="width: 100%">
        <el-table-column prop="readerName" label="姓名" width="120" />
        <el-table-column prop="readerPhone" label="电话" width="140" />
        <el-table-column prop="readTime" label="阅读时间" width="170">
          <template #default="{ row }">{{ formatTime(row.readTime) }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!readRecords.length && !readLoading" description="暂无阅读记录" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import StatusTag from '@/components/StatusTag.vue'
import request from '@/utils/request'

const router = useRouter()

const list = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const filter = reactive({
  status: '',
  dateRange: null,
})

const detailVisible = ref(false)
const detailRow = ref(null)
const readDialogVisible = ref(false)
const readRecords = ref([])
const readLoading = ref(false)

function viewDetail(row) {
  detailRow.value = row
  detailVisible.value = true
}

function formatContent(html) {
  if (!html) return '暂无内容'
  // 没有HTML标签，换行转为<br>
  if (!/<[a-z][\s\S]*>/i.test(html)) {
    return html.replace(/\n/g, '<br>').replace(/ {2}/g, '&nbsp;&nbsp;')
  }
  return html
}

function formatTime(t) {
  if (!t) return '-'
  return new Date(t).toLocaleString('zh-CN', { hour12: false })
}

async function fetchList() {
  loading.value = true
  try {
    const params = { page: page.value, pageSize: pageSize.value }
    if (filter.status) params.status = filter.status
    if (filter.dateRange) {
      params.startDate = filter.dateRange[0]
      params.endDate = filter.dateRange[1]
    }
    const res = await request.get('/api/community/announcements/list', { params })
    const d = res.data ?? res
    list.value = d.records ?? d.list ?? d.items ?? d ?? []
    total.value = d.total ?? list.value.length
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

function handleSearch() { page.value = 1; fetchList() }
function resetFilter() {
  filter.status = ''
  filter.dateRange = null
  page.value = 1
  fetchList()
}

function editAnnouncement(row) {
  router.push(`/community/announcements/edit/${row.id}`)
}

async function toggleStatus(row) {
  const isPublished = row.status === 'PUBLISHED'
  const action = isPublished ? '下架' : '发布'
  try {
    await ElMessageBox.confirm(`确定${action}该公告吗？`, '确认')
    const newStatus = isPublished ? 'OFFLINE' : 'PUBLISHED'
    await request.put(`/api/community/announcements/${row.id}`, { status: newStatus })
    ElMessage.success(`${action}成功`)
    fetchList()
  } catch {}
}

function deleteAnnouncement(row) {
  ElMessageBox.confirm('确定删除该公告吗？', '确认', { type: 'warning' }).then(async () => {
    try {
      await request.delete(`/api/community/announcements/${row.id}`)
      ElMessage.success('已删除')
      fetchList()
    } catch {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

async function showReadDetail(row) {
  readDialogVisible.value = true
  readLoading.value = true
  try {
    const res = await request.get(`/api/community/announcements/${row.id}/read-records`)
    readRecords.value = res.data ?? res ?? []
  } catch (error) {
    readRecords.value = []
    ElMessage.error(error?.message || '获取阅读记录失败')
  } finally {
    readLoading.value = false
  }
}

onMounted(fetchList)
</script>

<style scoped>
.announcement-list-container {
  padding: 20px;
}
.header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.page-title {
  font-size: 22px;
  font-weight: 600;
  margin: 0;
}
.filter-card {
  margin-bottom: 16px;
  border-radius: 8px;
}
.announcement-content { line-height:1.8; font-size:14px; color:#303133; max-height:400px; overflow-y:auto; }
.announcement-content img { max-width:100%; }
.pagination-wrap {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
