<template>
  <div class="comment-item" :class="{ 'sub-item': level > 0 }">
    <div class="comment-header">
      <el-avatar 
        :size="level === 0 ? 32 : 24" 
        :src="comment.userAvatar || 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'" 
      />
      <div class="ml-10">
        <span class="nickname">{{ comment.userNickname }}</span>
        <span class="time">{{ formatDate(comment.createTime) }}</span>
      </div>
    </div>
    <div class="comment-content mt-10">
      {{ comment.content }}
    </div>
    <div class="comment-footer mt-5">
      <el-button type="primary" link size="small" @click="$emit('reply', comment)">回复</el-button>
      <el-button 
        v-if="userStore.userInfo?.role === 'admin'" 
        type="danger" 
        link 
        size="small" 
        @click="$emit('delete', comment.id)"
      >
        删除
      </el-button>
    </div>
    
    <!-- 递归渲染子评论 -->
    <div v-if="comment.children && comment.children.length > 0" class="sub-comments mt-10" :class="{ 'ml-40': level === 0, 'ml-20': level > 0 }">
      <CommentItem 
        v-for="child in comment.children" 
        :key="child.id" 
        :comment="child" 
        :level="level + 1" 
        @reply="$emit('reply', $event)"
        @delete="$emit('delete', $event)"
      />
    </div>
  </div>
</template>

<script setup>
import { defineProps, defineEmits } from 'vue'
import { useUserStore } from '../stores/user'

const userStore = useUserStore()

const props = defineProps({
  comment: {
    type: Object,
    required: true
  },
  level: {
    type: Number,
    default: 0
  }
})

const emit = defineEmits(['reply', 'delete'])

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  return dateStr.replace('T', ' ').substring(0, 19)
}
</script>

<script>
export default {
  name: 'CommentItem'
}
</script>

<style scoped>
.comment-item {
  border-bottom: 1px solid #ebeef5;
  padding: 20px 0;
}
.sub-item {
  border-bottom: none;
  padding: 10px 0;
}
.comment-header {
  display: flex;
  align-items: center;
}
.nickname {
  font-weight: bold;
  font-size: 14px;
}
.time {
  font-size: 12px;
  color: #909399;
  margin-left: 10px;
}
.comment-content {
  font-size: 14px;
  color: #303133;
}
.sub-comments {
  background-color: #f9f9f9;
  padding: 10px;
  border-radius: 4px;
}
.ml-10 { margin-left: 10px; }
.ml-20 { margin-left: 20px; }
.ml-40 { margin-left: 40px; }
.mt-5 { margin-top: 5px; }
.mt-10 { margin-top: 10px; }
</style>
