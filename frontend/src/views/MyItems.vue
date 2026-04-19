<template>
  <div class="my-items-container">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <span>我的发布</span>
        </div>
      </template>

      <el-table :data="items" style="width: 100%" v-loading="loading">
        <el-table-column label="图片" width="100">
          <template #default="scope">
            <el-image 
              style="width: 60px; height: 60px" 
              :src="scope.row.images && scope.row.images.length > 0 ? scope.row.images[0] : ''" 
              :preview-src-list="scope.row.images"
              fit="cover"
            />
          </template>
        </el-table-column>
        <el-table-column prop="itemName" label="物品名称" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.type === 0 ? 'danger' : 'success'">
              {{ scope.row.type === 0 ? '丢失' : '拾取' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="location" label="地点" width="120" />
        <el-table-column prop="createTime" label="发布时间" width="180" />
        <el-table-column label="操作" width="280">
          <template #default="scope">
            <el-button size="small" @click="handleEdit(scope.row)">修改</el-button>
            <el-button 
              size="small" 
              type="primary" 
              plain 
              :disabled="scope.row.topApplyStatus === 1"
              @click="handleApplyTop(scope.row)"
            >
              {{ scope.row.topApplyStatus === 1 ? '置顶审核中' : '申请置顶' }}
            </el-button>
            <el-button size="small" type="danger" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 修改弹窗 -->
    <el-dialog v-model="editDialogVisible" title="修改物品信息" width="50%">
      <el-form :model="editForm" :rules="rules" ref="editFormRef" label-width="100px">
        <el-form-item label="物品名称" prop="itemName">
          <el-input v-model="editForm.itemName" />
        </el-form-item>
        <el-form-item label="发生地点" prop="location">
          <el-select 
            v-model="editForm.location" 
            style="width: 100%" 
            filterable 
            allow-create 
            default-first-option 
            placeholder="请选择或输入地点"
          >
            <el-option label="一饭" value="一饭" />
            <el-option label="二饭" value="二饭" />
            <el-option label="图书馆" value="图书馆" />
            <el-option label="西区篮球场" value="西区篮球场" />
            <el-option label="教学楼" value="教学楼" />
          </el-select>
        </el-form-item>
        <el-form-item label="发生时间" prop="time">
          <el-date-picker v-model="editForm.time" type="datetime" style="width: 100%" />
        </el-form-item>
        <el-form-item label="详细描述" prop="description">
          <el-input v-model="editForm.description" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="editDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitEdit">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import { getMyItems, deleteItem, updateItem, applyTop } from '../api/item'
import { ElMessage, ElMessageBox } from 'element-plus'

const items = ref([])
const loading = ref(false)
const editDialogVisible = ref(false)
const editFormRef = ref(null)

const editForm = reactive({
  id: null,
  itemName: '',
  location: '',
  time: '',
  description: '',
  images: [],
  type: 0
})

const rules = {
  itemName: [{ required: true, message: '请输入物品名称', trigger: 'blur' }],
  location: [{ required: true, message: '请选择地点', trigger: 'change' }],
  time: [{ required: true, message: '请选择时间', trigger: 'change' }],
  description: [{ required: true, message: '请输入描述', trigger: 'blur' }]
}

const fetchItems = async () => {
  loading.value = true
  try {
    items.value = await getMyItems()
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleEdit = (row) => {
  Object.assign(editForm, row)
  editDialogVisible.value = true
}

const handleApplyTop = (row) => {
  ElMessageBox.prompt('请输入申请置顶的理由（如：物品非常重要）', '置顶申请', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPlaceholder: '请输入理由...'
  }).then(async ({ value }) => {
    if (!value || !value.trim()) {
      return ElMessage.warning('请输入理由')
    }
    try {
      await applyTop(row.id, value)
      ElMessage.success('申请已提交，请等待管理员审核')
      fetchItems()
    } catch (e) {
      console.error(e)
    }
  }).catch(() => {})
}

const submitEdit = async () => {
  if (!editFormRef.value) return
  await editFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        await updateItem(editForm.id, editForm)
        ElMessage.success('修改成功')
        editDialogVisible.value = false
        fetchItems()
      } catch (e) {
        console.error(e)
      }
    }
  })
}

const handleDelete = (row) => {
  ElMessageBox.confirm('确定要删除这条发布吗？', '提示', {
    type: 'warning'
  }).then(async () => {
    try {
      await deleteItem(row.id)
      ElMessage.success('删除成功')
      fetchItems()
    } catch (e) {
      console.error(e)
    }
  })
}

onMounted(() => {
  fetchItems()
})
</script>

<style scoped>
.my-items-container {
  max-width: 1000px;
  margin: 20px auto;
}
.card-header {
  font-weight: bold;
}
</style>
