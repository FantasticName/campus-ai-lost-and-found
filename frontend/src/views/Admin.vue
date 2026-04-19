<template>
  <div class="admin-container">
    <el-row :gutter="20" class="statistics-row">
      <el-col :span="6" v-for="(val, key) in stats" :key="key">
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
              <el-button type="primary" size="small" @click="showUserDetail(row)">查看详情</el-button>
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
        <template #label>
          <span>举报审核</span>
          <el-badge v-if="todoCount.pendingReports > 0" :value="todoCount.pendingReports" class="ml-5" />
        </template>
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
              <el-button type="primary" size="small" @click="showReportDetail(row)">查看详情</el-button>
              <el-button v-if="row.status === 0" type="success" size="small" @click="handleAuditReport(row.id, 1)">通过</el-button>
              <el-button v-if="row.status === 0" type="danger" size="small" @click="handleAuditReport(row.id, 2)">驳回</el-button>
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

      <el-tab-pane name="topRequests">
        <template #label>
          <span>置顶申请</span>
          <el-badge v-if="todoCount.pendingTops > 0" :value="todoCount.pendingTops" class="ml-5" />
        </template>
        <el-table :data="topRequestPage.records" border stripe v-loading="loading">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="itemName" label="物品名称" />
          <el-table-column prop="topApplyReason" label="申请理由" />
          <el-table-column prop="createTime" label="申请时间" />
          <el-table-column label="操作">
            <template #default="{ row }">
              <el-button type="success" size="small" @click="handleAuditTop(row.id, 2)">通过</el-button>
              <el-button type="danger" size="small" @click="handleAuditTop(row.id, 3)">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          class="mt-20"
          background
          layout="prev, pager, next"
          :total="topRequestPage.total"
          :page-size="topRequestPage.size"
          @current-change="handleTopPageChange"
        />
      </el-tab-pane>

      <el-tab-pane label="已封禁用户" name="banned">
        <el-table :data="bannedPage.records" border stripe v-loading="loading">
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="username" label="用户名" />
          <el-table-column prop="nickname" label="昵称" />
          <el-table-column prop="updateTime" label="封禁时间" />
          <el-table-column label="操作">
            <template #default="{ row }">
              <el-button type="success" size="small" @click="handleBanUser(row.id, 0)">解封</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          class="mt-20"
          background
          layout="prev, pager, next"
          :total="bannedPage.total"
          :page-size="bannedPage.size"
          @current-change="handleBannedPageChange"
        />
      </el-tab-pane>
    </el-tabs>

    <!-- 举报详情对话框 -->
    <el-dialog v-model="reportDetailVisible" title="举报详情" width="500px">
      <div v-if="currentReport">
        <p><strong>举报ID:</strong> {{ currentReport.id }}</p>
        <p><strong>举报原因:</strong> {{ currentReport.reason }}</p>
        <p><strong>举报时间:</strong> {{ currentReport.createTime }}</p>
        <el-divider />
        <div class="mt-20">
          <el-link type="primary" :href="'/item/' + currentReport.itemId" target="_blank">
            点击跳转到关联物品详情页
          </el-link>
        </div>
      </div>
    </el-dialog>

    <!-- 用户详情对话框 -->
    <el-dialog v-model="userDetailVisible" title="用户详情" width="500px">
      <div v-if="currentUser">
        <div class="user-detail-header">
          <el-avatar :size="64" :src="currentUser.avatar || 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'" />
          <div class="ml-20">
            <h3>{{ currentUser.nickname }}</h3>
            <p>用户名: {{ currentUser.username }}</p>
          </div>
        </div>
        <div class="mt-20">
          <p><strong>邮箱:</strong> {{ currentUser.email || '未绑定' }}</p>
          <p><strong>手机:</strong> {{ currentUser.phone || '未绑定' }}</p>
          <p><strong>注册时间:</strong> {{ currentUser.createTime }}</p>
          <p><strong>账号状态:</strong> 
            <el-tag :type="currentUser.status === 0 ? 'success' : 'danger'">
              {{ currentUser.status === 0 ? '正常' : '已封禁' }}
            </el-tag>
          </p>
        </div>
        <div class="mt-20 text-center">
          <el-button 
            v-if="currentUser.status === 0" 
            type="danger" 
            @click="handleBanUser(currentUser.id, 1)"
          >
            封禁该用户
          </el-button>
          <el-button 
            v-else 
            type="success" 
            @click="handleBanUser(currentUser.id, 0)"
          >
            解封该用户
          </el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive, watch } from 'vue'
import { 
  getUserPage, 
  banUser, 
  getItemPage, 
  deleteAdminItem, 
  getReportPage, 
  auditReport, 
  getStatistics,
  getTodoCount,
  getTopRequestPage,
  auditTopRequest,
  getBannedUserPage
} from '../api/admin'
import { ElMessage, ElMessageBox } from 'element-plus'

const activeTab = ref('users')
const loading = ref(false)
const todoCount = reactive({ pendingReports: 0, pendingTops: 0 })
const stats = ref({})

const userPage = reactive({ records: [], total: 0, current: 1, size: 10 })
const itemPage = reactive({ records: [], total: 0, current: 1, size: 10 })
const reportPage = reactive({ records: [], total: 0, current: 1, size: 10 })
const topRequestPage = reactive({ records: [], total: 0, current: 1, size: 10 })
const bannedPage = reactive({ records: [], total: 0, current: 1, size: 10 })

const reportDetailVisible = ref(false)
const currentReport = ref(null)
const userDetailVisible = ref(false)
const currentUser = ref(null)

const translateStatKey = (key) => {
  const map = {
    totalItems: '发布总数',
    recoveredItems: '找回总数',
    todayActiveUsers: '今日活跃用户'
  }
  return map[key] || key
}

const fetchData = async () => {
  loading.value = true
  try {
    fetchTodoCount()
    stats.value = await getStatistics() // 顶部统计数据始终更新
    
    if (activeTab.value === 'users') {
      const res = await getUserPage({ current: userPage.current, size: userPage.size })
      Object.assign(userPage, res)
    } else if (activeTab.value === 'items') {
      const res = await getItemPage({ current: itemPage.current, size: itemPage.size })
      Object.assign(itemPage, res)
    } else if (activeTab.value === 'reports') {
      const res = await getReportPage({ current: reportPage.current, size: reportPage.size })
      Object.assign(reportPage, res)
    } else if (activeTab.value === 'topRequests') {
      const res = await getTopRequestPage({ current: topRequestPage.current, size: topRequestPage.size })
      Object.assign(topRequestPage, res)
    } else if (activeTab.value === 'banned') {
      const res = await getBannedUserPage({ current: bannedPage.current, size: bannedPage.size })
      Object.assign(bannedPage, res)
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const fetchTodoCount = async () => {
  try {
    const res = await getTodoCount()
    Object.assign(todoCount, res)
  } catch (e) {
    console.error(e)
  }
}

const handleUserPageChange = (val) => {
  userPage.current = val
  fetchData()
}

const handleItemPageChange = (val) => {
  itemPage.current = val
  fetchData()
}

const handleReportPageChange = (val) => {
  reportPage.current = val
  fetchData()
}

const handleAuditTop = async (id, status) => {
  try {
    await auditTopRequest(id, status)
    ElMessage.success('审核完成')
    fetchData()
  } catch (e) {
    console.error(e)
  }
}

const handleTopPageChange = (val) => {
  topRequestPage.current = val
  fetchData()
}

const handleBannedPageChange = (val) => {
  bannedPage.current = val
  fetchData()
}

const showReportDetail = (report) => {
  currentReport.value = report
  reportDetailVisible.value = true
}

const showUserDetail = (user) => {
  currentUser.value = user
  userDetailVisible.value = true
}

const handleBanUser = async (userId, status) => {
  await banUser(userId, status)
  ElMessage.success(status === 1 ? '已封禁' : '已解封')
  fetchData()
}

const handleDeleteItem = (id) => {
  ElMessageBox.confirm('确定删除该信息吗？', '提示', { type: 'warning' }).then(async () => {
    await deleteAdminItem(id)
    ElMessage.success('已删除')
    fetchData()
  })
}

const handleAuditReport = async (reportId, status) => {
  await auditReport(reportId, status)
  ElMessage.success('审核完成')
  fetchData()
}

watch(activeTab, () => {
  fetchData()
})

onMounted(() => {
  fetchData()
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
