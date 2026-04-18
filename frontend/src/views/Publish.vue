<template>
  <div class="publish-container">
    <el-card class="publish-card">
      <template #header>
        <div class="card-header">
          <span>发布{{ type === 0 ? '失物' : '拾取' }}信息</span>
        </div>
      </template>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="信息类型" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio :label="0">丢失</el-radio>
            <el-radio :label="1">拾取</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="物品名称" prop="itemName">
          <el-input v-model="form.itemName" placeholder="如：校园卡、蓝色雨伞" clearable />
        </el-form-item>
        <el-form-item label="发生地点" prop="location">
          <el-select 
            v-model="form.location" 
            placeholder="请选择或输入地点" 
            clearable 
            filterable 
            allow-create
            default-first-option
          >
            <el-option label="一饭" value="一饭" />
            <el-option label="二饭" value="二饭" />
            <el-option label="图书馆" value="图书馆" />
            <el-option label="西区篮球场" value="西区篮球场" />
            <el-option label="教学楼" value="教学楼" />
          </el-select>
        </el-form-item>
        <el-form-item label="发生时间" prop="time">
          <el-date-picker v-model="form.time" type="datetime" placeholder="选择日期时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="详细描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="4" placeholder="请详细描述物品特征..." />
        </el-form-item>
        <el-form-item label="上传图片">
          <el-upload
            class="upload-demo"
            action="/api/file/upload"
            :headers="headers"
            list-type="picture-card"
            :on-success="handleUploadSuccess"
            :on-remove="handleRemove"
            multiple
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSubmit" class="submit-btn">发布</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { publishItem, getSubmitToken } from '../api/item'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const submitToken = ref('')

const form = reactive({
  type: 0,
  itemName: '',
  location: '',
  time: '',
  description: '',
  images: []
})

const headers = {
  'Authorization': localStorage.getItem('token')
}

const rules = {
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  itemName: [
    { required: true, message: '请输入物品名称', trigger: 'blur' },
    { max: 100, message: '名称过长', trigger: 'blur' }
  ],
  location: [{ required: true, message: '请选择地点', trigger: 'change' }],
  time: [{ required: true, message: '请选择时间', trigger: 'change' }],
  description: [
    { required: true, message: '请输入详细描述', trigger: 'blur' },
    { max: 500, message: '描述过长', trigger: 'blur' }
  ]
}

const handleUploadSuccess = (response) => {
  if (response.code === 0) {
    form.images.push(response.data)
  }
}

const handleRemove = (file) => {
  const path = file.response?.data
  if (path) {
    form.images = form.images.filter(img => img !== path)
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await publishItem(form, submitToken.value)
        ElMessage.success('发布成功')
        router.push('/')
      } catch (e) {
        console.error(e)
        // 提交失败后可能需要重新获取Token
        fetchSubmitToken()
      } finally {
        loading.value = false
      }
    }
  })
}

const fetchSubmitToken = async () => {
  try {
    const res = await getSubmitToken('publish')
    submitToken.value = res
  } catch (e) {
    console.error('获取提交凭证失败')
  }
}

onMounted(() => {
  fetchSubmitToken()
})
</script>

<style scoped>
.publish-container {
  max-width: 800px;
  margin: 0 auto;
}
.publish-card {
  margin-top: 20px;
}
.card-header {
  font-size: 18px;
  font-weight: bold;
}
.submit-btn {
  width: 100%;
}
</style>
