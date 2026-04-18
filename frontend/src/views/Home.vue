<template>
  <div class="home-container">
    <div class="search-bar">
      <el-form :inline="true" :model="queryForm" class="demo-form-inline">
        <el-form-item label="物品名称">
          <el-input v-model="queryForm.itemName" placeholder="搜索物品..." clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="地点">
          <el-select 
            v-model="queryForm.location" 
            placeholder="搜索地点..." 
            clearable 
            filterable 
            allow-create 
            default-first-option 
            @change="handleSearch"
          >
            <el-option label="一饭" value="一饭" />
            <el-option label="二饭" value="二饭" />
            <el-option label="图书馆" value="图书馆" />
            <el-option label="西区篮球场" value="西区篮球场" />
            <el-option label="教学楼" value="教学楼" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="queryForm.timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            @change="handleSearch"
          />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="queryForm.type" @change="handleSearch">
            <el-radio-button label="">全部</el-radio-button>
            <el-radio-button :label="0">丢失</el-radio-button>
            <el-radio-button :label="1">拾取</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="item-list" v-loading="loading">
      <el-row :gutter="20">
        <el-col v-for="item in items" :key="item.id" :xs="24" :sm="12" :md="8" :lg="6">
          <el-card :body-style="{ padding: '0px' }" class="item-card" @click="viewDetail(item.id)">
            <div class="item-image-container">
              <el-image 
                :src="item.images && item.images.length > 0 ? item.images[0] : 'https://cube.elemecdn.com/e/fd/0fc7d20532fdaf769a25683617711png.png'" 
                fit="cover" 
                class="item-image"
              />
              <el-tag :type="item.type === 0 ? 'danger' : 'success'" class="item-type-tag">
                {{ item.type === 0 ? '丢失' : '拾取' }}
              </el-tag>
              <el-tag v-if="item.isTop" type="warning" class="item-top-tag">置顶</el-tag>
            </div>
            <div class="item-info">
              <h3 class="item-name">{{ item.itemName }}</h3>
              <p class="item-desc">{{ item.description || '暂无描述' }}</p>
              <div class="item-meta">
                <span><el-icon><Location /></el-icon> {{ item.location }}</span>
                <span><el-icon><Calendar /></el-icon> {{ formatDate(item.time) }}</span>
              </div>
              <div class="item-footer">
                <el-avatar :size="24" :src="item.userAvatar || 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'" />
                <span class="nickname">{{ item.userNickname }}</span>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
      
      <div v-if="items.length > 0" class="load-more">
        <el-button v-if="hasMore" type="text" @click="loadMore" :loading="loadingMore">
          加载更多...
        </el-button>
        <span v-else class="no-more">没有更多了</span>
      </div>
      <el-empty v-else-if="!loading" description="暂无数据" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getFeed } from '../api/item'
import { Location, Calendar } from '@element-plus/icons-vue'

const router = useRouter()
const items = ref([])
const loading = ref(false)
const loadingMore = ref(false)
const hasMore = ref(true)
const cursor = ref(null)

const queryForm = ref({
  itemName: '',
  location: '',
  type: '',
  timeRange: []
})

const handleSearch = () => {
  cursor.value = null
  items.value = []
  loadData()
}

const loadData = async (isMore = false) => {
  if (isMore) loadingMore.value = true
  else loading.value = true
  
  try {
    const params = {
      ...queryForm.value,
      startTime: queryForm.value.timeRange?.[0] || null,
      endTime: queryForm.value.timeRange?.[1] || null,
      cursor: cursor.value,
      size: 12
    }
    // 移除不需要发送到后端的 timeRange 字段
    delete params.timeRange
    
    const res = await getFeed(params)
    if (res.length < params.size) {
      hasMore.value = false
    } else {
      hasMore.value = true
      cursor.value = res[res.length - 1].createTime
    }
    
    if (isMore) {
      items.value = [...items.value, ...res]
    } else {
      items.value = res
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

const loadMore = () => {
  loadData(true)
}

const viewDetail = (id) => {
  router.push(`/item/${id}`)
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  return dateStr.substring(0, 10)
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.home-container {
  max-width: 1200px;
  margin: 0 auto;
}
.search-bar {
  background-color: #fff;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 20px;
  box-shadow: 0 2px 12px 0 rgba(0,0,0,0.1);
}
.item-card {
  margin-bottom: 20px;
  cursor: pointer;
  transition: transform 0.3s;
}
.item-card:hover {
  transform: translateY(-5px);
}
.item-image-container {
  position: relative;
  height: 200px;
}
.item-image {
  width: 100%;
  height: 100%;
}
.item-type-tag {
  position: absolute;
  top: 10px;
  left: 10px;
}
.item-top-tag {
  position: absolute;
  top: 10px;
  right: 10px;
}
.item-info {
  padding: 14px;
}
.item-name {
  margin: 0 0 10px 0;
  font-size: 16px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.item-desc {
  font-size: 13px;
  color: #606266;
  margin-bottom: 10px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  height: 36px;
}
.item-meta {
  font-size: 12px;
  color: #909399;
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
}
.item-footer {
  display: flex;
  align-items: center;
  border-top: 1px solid #ebeef5;
  padding-top: 10px;
}
.nickname {
  font-size: 12px;
  color: #606266;
  margin-left: 8px;
}
.load-more {
  text-align: center;
  margin: 20px 0;
}
.no-more {
  color: #909399;
  font-size: 14px;
}
</style>
