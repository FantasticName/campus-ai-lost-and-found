<template>
  <div class="detail-container" v-loading="loading">
    <el-row :gutter="40" v-if="item">
      <el-col :span="12">
        <el-card class="image-card">
          <el-carousel 
            v-if="item.images && item.images.filter(img => img).length > 0" 
            :key="item.id"
            height="400px"
          >
            <el-carousel-item v-for="(img, idx) in [...new Set(item.images.filter(img => img))]" :key="img + idx">
              <el-image :src="img" fit="contain" style="width: 100%; height: 100%" />
            </el-carousel-item>
          </el-carousel>
          <el-empty v-else description="暂无图片" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <div class="item-header">
          <h1 class="title">{{ item.itemName }}</h1>
          <div class="tags">
            <el-tag :type="item.type === 0 ? 'danger' : 'success'">{{ item.type === 0 ? '丢失' : '拾取' }}</el-tag>
            <el-tag type="info" class="ml-10">{{ item.location }}</el-tag>
          </div>
        </div>
        
        <el-descriptions :column="1" border class="mt-20">
          <el-descriptions-item label="发布者">
            <div class="user-info">
              <el-avatar :size="32" :src="item.userAvatar || 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'" />
              <span class="ml-10">{{ item.userNickname }}</span>
              <el-button type="primary" size="small" link class="ml-20" @click="handlePrivateChat">私聊</el-button>
            </div>
          </el-descriptions-item>
          <el-descriptions-item label="发生时间">{{ formatDate(item.time) }}</el-descriptions-item>
          <el-descriptions-item label="详细描述">{{ item.description || '暂无描述' }}</el-descriptions-item>
          <el-descriptions-item label="AI 辅助描述">
            <div v-if="item.aiDescription" class="ai-desc-container">
              <div class="ai-content">{{ item.aiDescription }}</div>
              <el-button type="primary" size="small" link class="mt-5" @click="handleAiDescribe" :loading="aiLoading">
                重新生成 AI 描述
              </el-button>
            </div>
            <div v-else>
              <el-button type="primary" size="small" @click="handleAiDescribe" :loading="aiLoading">
                生成 AI 详细描述
              </el-button>
            </div>
          </el-descriptions-item>
        </el-descriptions>

        <div class="actions mt-20">
          <el-button type="danger" plain @click="reportVisible = true">举报虚假信息</el-button>
        </div>
      </el-col>
    </el-row>

    <!-- 评论区 -->
    <div class="comment-section mt-40">
      <h3>评论留言</h3>
      <div class="comment-input mt-20">
        <el-input v-model="newComment" type="textarea" :rows="3" placeholder="我也要留言..." />
        <el-button type="primary" class="mt-10" @click="submitComment">发表评论</el-button>
      </div>

      <div class="comment-list mt-20">
        <div v-for="comment in comments" :key="comment.id" class="comment-item">
          <div class="comment-header">
            <el-avatar :size="32" :src="comment.userAvatar || 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'" />
            <div class="ml-10">
              <span class="nickname">{{ comment.userNickname }}</span>
              <span class="time">{{ formatDate(comment.createTime) }}</span>
            </div>
          </div>
          <div class="comment-content mt-10">
            {{ comment.content }}
          </div>
          <div class="comment-footer mt-5">
            <el-button type="primary" link size="small" @click="replyTo(comment)">回复</el-button>
          </div>
          
          <!-- 子评论 (无限嵌套递归或简单两层) -->
          <div v-if="comment.children && comment.children.length > 0" class="sub-comments mt-10 ml-40">
            <div v-for="child in comment.children" :key="child.id" class="sub-comment-item">
              <div class="comment-header">
                <el-avatar :size="24" :src="child.userAvatar || 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'" />
                <div class="ml-10">
                  <span class="nickname">{{ child.userNickname }}</span>
                  <span class="time">{{ formatDate(child.createTime) }}</span>
                </div>
              </div>
              <div class="comment-content mt-10">
                {{ child.content }}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 举报对话框 -->
    <el-dialog v-model="reportVisible" title="举报信息" width="400px">
      <el-form :model="reportForm" label-width="80px">
        <el-form-item label="举报理由">
          <el-input v-model="reportForm.reason" type="textarea" :rows="4" placeholder="请详细说明举报理由..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="reportVisible = false">取消</el-button>
          <el-button type="primary" @click="handleReport">提交</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getItemDetail, getSubmitToken, generateAiDescription } from '../api/item'
import { getCommentList, publishComment, submitReport } from '../api/comment'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const item = ref(null)
const comments = ref([])
const loading = ref(false)
const aiLoading = ref(false)
const newComment = ref('')

const reportVisible = ref(false)
const reportForm = reactive({ reason: '' })
const reportSubmitToken = ref('')

const loadData = async () => {
  loading.value = true
  try {
    const [detail, commentRes] = await Promise.all([
      getItemDetail(route.params.id),
      getCommentList(route.params.id)
    ])
    item.value = detail
    comments.value = commentRes
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleAiDescribe = async () => {
  aiLoading.value = true
  try {
    const res = await generateAiDescription(item.value.id)
    item.value.aiDescription = res
    ElMessage.success('AI 描述生成成功')
  } catch (e) {
    console.error(e)
  } finally {
    aiLoading.value = false
  }
}

const submitComment = async () => {
  if (!newComment.value.trim()) return
  try {
    await publishComment(item.value.id, newComment.value)
    newComment.value = ''
    ElMessage.success('发表成功')
    loadData()
  } catch (e) {
    console.error(e)
  }
}

const replyTo = (comment) => {
  ElMessageBox.prompt(`回复 @${comment.userNickname}:`, '回复评论', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPlaceholder: '请输入回复内容...'
  }).then(async ({ value }) => {
    if (!value.trim()) return
    await publishComment(item.value.id, value, comment.id)
    ElMessage.success('回复成功')
    loadData()
  }).catch(() => {})
}

const handleReport = async () => {
  if (!reportForm.reason.trim()) {
    return ElMessage.warning('请输入举报理由')
  }
  try {
    if (!reportSubmitToken.value) {
      const res = await getSubmitToken('report')
      reportSubmitToken.value = res
    }
    await submitReport({ itemId: item.value.id, reason: reportForm.reason }, reportSubmitToken.value)
    ElMessage.success('已收到您的举报，我们将尽快处理')
    reportVisible.value = false
    reportForm.reason = ''
    reportSubmitToken.value = ''
  } catch (e) {
    console.error(e)
    // 失败重新获取Token
    const res = await getSubmitToken('report')
    reportSubmitToken.value = res
  }
}

const handlePrivateChat = () => {
  ElMessage.info('私聊功能开发中，请关注后续更新 (WebSocket)')
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  return dateStr.replace('T', ' ').substring(0, 19)
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.detail-container {
  max-width: 1200px;
  margin: 40px auto;
  padding: 0 20px;
}
.image-card {
  height: 400px;
}
.image-card :deep(.el-image) {
  width: 100%;
  height: 100%;
}
.image-card :deep(.el-image__inner) {
  width: 100% !important;
  height: 100% !important;
  object-fit: contain;
}
.ai-desc-container {
  background-color: #f8f9fa;
  padding: 10px;
  border-radius: 4px;
  border-left: 4px solid #409eff;
}
.ai-content {
  color: #606266;
  line-height: 1.6;
  font-style: italic;
}
.title {
  font-size: 28px;
  margin: 0 0 15px 0;
}
.ml-10 { margin-left: 10px; }
.ml-20 { margin-left: 20px; }
.ml-40 { margin-left: 40px; }
.mt-10 { margin-top: 10px; }
.mt-20 { margin-top: 20px; }
.mt-40 { margin-top: 40px; }
.user-info { display: flex; align-items: center; }
.ai-desc { color: #409eff; font-style: italic; }
.comment-item { border-bottom: 1px solid #ebeef5; padding: 20px 0; }
.comment-header { display: flex; align-items: center; }
.nickname { font-weight: bold; font-size: 14px; }
.time { font-size: 12px; color: #909399; margin-left: 10px; }
.comment-content { font-size: 14px; color: #303133; }
.sub-comments { background-color: #f9f9f9; padding: 10px; border-radius: 4px; }
.sub-comment-item { padding: 5px 0; }
</style>
