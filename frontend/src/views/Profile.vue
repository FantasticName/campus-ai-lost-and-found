<template>
  <div class="profile-container">
    <el-card class="profile-card">
      <template #header>
        <div class="card-header">
          <span>个人资料</span>
        </div>
      </template>
      <el-form :model="userForm" :rules="userRules" ref="userFormRef" label-width="80px">
        <el-form-item label="头像">
          <el-upload
            class="avatar-uploader"
            action=""
            :show-file-list="false"
            :http-request="handleUploadAvatar"
          >
            <el-avatar v-if="userForm.avatar" :src="userForm.avatar" :size="100" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="userForm.username" placeholder="4-16位字母、数字、下划线" />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="userForm.nickname" placeholder="自定义昵称" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="userForm.email" placeholder="邮箱地址" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="userForm.phone" placeholder="11位数字" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleUpdateProfile">保存修改</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="password-card mt-20">
      <template #header>
        <div class="card-header">
          <span>修改密码</span>
        </div>
      </template>
      <el-form :model="passForm" :rules="passRules" ref="passFormRef" label-width="100px">
        <el-form-item label="旧密码" prop="oldPassword">
          <el-input v-model="passForm.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="checkPassword">
          <el-input v-model="passForm.checkPassword" type="password" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="danger" @click="handleChangePassword">修改密码</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getCurrentUser, updateProfile, changePassword, uploadAvatar } from '../api/user'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

const userStore = useUserStore()
const userFormRef = ref(null)
const userForm = reactive({
  username: '',
  nickname: '',
  email: '',
  phone: '',
  avatar: ''
})

const userRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 4, max: 16, message: '长度在 4 到 16 个字符', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '仅支持字母、数字和下划线', trigger: 'blur' }
  ],
  nickname: [
    { min: 2, max: 20, message: '昵称长度在 2 到 20 个字符', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1\d{10}$/, message: '请输入正确的11位手机号', trigger: 'blur' }
  ]
}

const passFormRef = ref(null)
const passForm = reactive({
  oldPassword: '',
  newPassword: '',
  checkPassword: ''
})

const passRules = {
  oldPassword: [{ required: true, message: '请输入旧密码', trigger: 'blur' }],
  newPassword: [{ required: true, message: '请输入新密码', trigger: 'blur' }, { min: 6, max: 12, message: '6-12位长度', trigger: 'blur' }],
  checkPassword: [{ required: true, message: '请再次输入新密码', trigger: 'blur' }]
}

const handleUploadAvatar = async (options) => {
  const formData = new FormData()
  formData.append('file', options.file)
  try {
    const avatarUrl = await uploadAvatar(formData)
    userForm.avatar = avatarUrl
    ElMessage.success('头像上传成功')
    // 更新 store 中的用户信息
    await userStore.fetchUserInfo()
  } catch (e) {
    console.error(e)
  }
}

const handleUpdateProfile = async () => {
  if (!userFormRef.value) return
  await userFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        const updatedUser = await updateProfile(userForm)
        userStore.setUserInfo(updatedUser)
        ElMessage.success('保存成功')
      } catch (e) {
        console.error(e)
      }
    }
  })
}

const handleChangePassword = async () => {
  if (!passFormRef.value) return
  await passFormRef.value.validate(async (valid) => {
    if (valid) {
      if (passForm.newPassword !== passForm.checkPassword) {
        return ElMessage.error('两次输入的新密码不一致')
      }
      try {
        await changePassword(passForm)
        ElMessage.success('修改成功')
        passForm.oldPassword = ''
        passForm.newPassword = ''
        passForm.checkPassword = ''
      } catch (e) {
        console.error(e)
      }
    }
  })
}

onMounted(async () => {
  const user = await getCurrentUser()
  Object.assign(userForm, user)
})
</script>

<style scoped>
.profile-container {
  max-width: 600px;
  margin: 0 auto;
}
.mt-20 { margin-top: 20px; }
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 100px;
  height: 100px;
  line-height: 100px;
  text-align: center;
  border: 1px dashed #d9d9d9;
  border-radius: 50%;
}
</style>
