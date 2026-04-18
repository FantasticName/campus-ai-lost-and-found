<template>
  <el-container class="layout-container">
    <el-header class="header">
      <div class="logo" @click="$router.push('/')">
        <span>校园 AI 失物招领</span>
      </div>
      <el-menu mode="horizontal" :ellipsis="false" router class="nav-menu">
        <el-menu-item index="/">首页</el-menu-item>
        <el-menu-item index="/publish">发布信息</el-menu-item>
        <div class="flex-grow" />
        <template v-if="!userStore.token">
          <el-menu-item index="/login">登录</el-menu-item>
          <el-menu-item index="/register">注册</el-menu-item>
        </template>
        <template v-else>
          <el-sub-menu index="user">
            <template #title>{{ userStore.userInfo?.nickname || '个人中心' }}</template>
            <el-menu-item index="/profile">个人资料</el-menu-item>
            <el-menu-item index="/my-items">我的发布</el-menu-item>
            <el-menu-item v-if="userStore.userInfo?.role === 'admin'" index="/admin">管理后台</el-menu-item>
            <el-menu-item @click="handleLogout">退出登录</el-menu-item>
          </el-sub-menu>
        </template>
      </el-menu>
    </el-header>
    <el-main class="main">
      <router-view />
    </el-main>
    <el-footer class="footer">
      校园 AI 失物招领平台 &copy; 2026 - By FantasticName
    </el-footer>
  </el-container>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from './stores/user'

const router = useRouter()
const userStore = useUserStore()

const handleLogout = () => {
  userStore.logout()
  router.push('/login')
}

onMounted(async () => {
  if (userStore.token) {
    await userStore.fetchUserInfo()
  }
})
</script>

<style scoped>
.layout-container {
  min-height: 100vh;
}
.header {
  display: flex;
  align-items: center;
  border-bottom: 1px solid #dcdfe6;
  padding: 0 20px;
}
.logo {
  font-size: 20px;
  font-weight: bold;
  color: #409eff;
  cursor: pointer;
  margin-right: 40px;
}
.nav-menu {
  flex-grow: 1;
  border-bottom: none;
}
.flex-grow {
  flex-grow: 1;
}
.main {
  background-color: #f5f7fa;
  padding: 20px;
}
.footer {
  text-align: center;
  color: #909399;
  line-height: 60px;
  border-top: 1px solid #dcdfe6;
}
</style>
