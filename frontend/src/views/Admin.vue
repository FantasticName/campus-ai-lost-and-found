<template>
  <div class="admin-container">
    <el-row :gutter="20" class="statistics-row">
      <el-col :span="6" v-for="(val, key) in statistics" :key="key">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>{{ translateStatKey(key) }}</span>
            </div>
          </template>
          <div class="stat-value">{{ val }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-tabs v-model="activeTab" class="mt-40">
      <el-tab-pane label="用户管理" name="users">
        <el-table :data="userPage.records" border stripe v-loading="loading">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="username" label="用户名" />
          <el-table-column prop="email" label="邮箱" />
          <el-table-column prop="nickname" label="昵称" />
          <el-table-column prop="role" label="角色" />
          <el-table-column prop="status" label="状态">
            <template #default="{ row }">
              <el-tag :type="row.status === 0 ? 'success' : 'danger'">
                {{ row.status === 0 ? '正常' : '已封禁' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作">
            <template #default="{ row }">
              <el-button 
                v-if="row.status === 0" 
                type="danger" 
                size="small" 
                @click="handleBanUser(row.id, 1)"
              >封禁</el-button>
              <el-button 
                v-else 
                type="success" 
                size="small" 
                @click="handleBanUser(row.id, 0)"
              >解封</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          class="mt-20"
          background
          layout="prev, pager, next"
          :total="userPage.total"
          :page-size="userPage.size"
          @current-change="handleUserPageChange"
        />
      </el-tab-pane>

      <el-tab-pane label="失物招领管理" name="items">
        <el-table :data="itemPage.records" border stripe v-loading="loading">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="itemName" label="物品名称" />
          <el-table-column prop="type" label="类型">
            <template #default="{ row }">
              <el-tag :type="row.type === 0 ? 'danger' : 'success'">
                {{ row.type === 0 ? '丢失' : '拾取' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="location" label="地点" />
          <el-table-column prop="time" label="发生时间" />
          <el-table-column label="操作">
            <template #default="{ row }">
              <el-button type="primary" size="small" @click="$router.push('/item/' + row.id)">详情</el-button>
              <el-button type="danger" size="small" @click="handleDeleteItem(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          class="mt-20"
          background
          layout="prev, pager, next"
          :total="itemPage.total"
          :page-size="itemPage.size"
          @current-change="handleItemPageChange"
        />
      </el-tab-pane>

      <el-tab-pane label="举报审核" name="reports">
        <el-table :data="reportPage.records" border stripe v-loading="loading">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="itemId" label="物品ID" />
          <el-table-column prop="reason" label="举报理由" />
          <el-table-column prop="status" label="状态">
            <template #default="{ row }">
              <el-tag :type="row.status === 0 ? 'info' : (row.status === 1 ? 'success' : 'danger')">
                {{ row.status === 0 ? '待审核' : (row.status === 1 ? '已通过' : '已驳回') }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作">
            <template #default="{ row }">
              <template v-if="row.status === 0">
                <el-button type="success" size="small" @click="handleAuditReport(row.id, 1)">通过</el-button>
                <el-button type="danger" size="small" @click="handleAuditReport(row.id, 2)">驳回</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          class="mt-20"
          background
          layout="prev, pager, next"
          :total="reportPage.total"
          :page-size="reportPage.size"
          @current-change="handleReportPageChange"
        />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import { getStatistics, getUserPage, banUser, getItemPage, deleteAdminItem, getReportPage, auditReport } from '../api/admin'
import { ElMessage, ElMessageBox } from 'element-plus'

const activeTab = ref('users')
const statistics = ref({})
const loading = ref(false)

const userPage = reactive({ records: [], total: 0, current: 1, size: 10 })
const itemPage = reactive({ records: [], total: 0, current: 1, size: 10 })
const reportPage = reactive({ records: [], total: 0, current: 1, size: 10 })

const translateStatKey = (key) => {
  const map = {
    totalItems: '发布总数',
    recoveredItems: '找回总数',
    todayActiveUsers: '今日活跃用户'
  }
  return map[key] || key
}

const loadStatistics = async () => {
  const res = await getStatistics()
  statistics.value = res
}

const loadUsers = async () => {
  loading.value = true
  try {
    const res = await getUserPage({ current: userPage.current, size: userPage.size })
    userPage.records = res.records
    userPage.total = res.total
  } finally {
    loading.value = false
  }
}

const loadItems = async () => {
  loading.value = true
  try {
    const res = await getItemPage({ current: itemPage.current, size: itemPage.size })
    itemPage.records = res.records
    itemPage.total = res.total
  } finally {
    loading.value = false
  }
}

const loadReports = async () => {
  loading.value = true
  try {
    const res = await getReportPage({ current: reportPage.current, size: reportPage.size })
    reportPage.records = res.records
    reportPage.total = res.total
  } finally {
    loading.value = false
  }
}

const handleUserPageChange = (val) => {
  userPage.current = val
  loadUsers()
}

const handleItemPageChange = (val) => {
  itemPage.current = val
  loadItems()
}

const handleReportPageChange = (val) => {
  reportPage.current = val
  loadReports()
}

const handleBanUser = async (userId, status) => {
  await banUser(userId, status)
  ElMessage.success(status === 1 ? '已封禁' : '已解封')
  loadUsers()
}

const handleDeleteItem = (id) => {
  ElMessageBox.confirm('确定删除该信息吗？', '提示', { type: 'warning' }).then(async () => {
    await deleteAdminItem(id)
    ElMessage.success('已删除')
    loadItems()
  })
}

const handleAuditReport = async (reportId, status) => {
  await auditReport(reportId, status)
  ElMessage.success('审核完成')
  loadReports()
}

onMounted(() => {
  loadStatistics()
  loadUsers()
  loadItems()
  loadReports()
})
</script>

<style scoped>
.admin-container {
  max-width: 1200px;
  margin: 0 auto;
}
.stat-value {
  font-size: 24px;
  font-weight: bold;
  text-align: center;
  color: #409eff;
}
.mt-20 { margin-top: 20px; }
.mt-40 { margin-top: 40px; }
</style>
