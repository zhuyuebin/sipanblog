<template>
  <a-modal
    v-model:open="visible"
    title="系统设置"
    width="700px"
    :footer="null"
    @cancel="handleClose"
  >
    <div class="settings-modal">
      <a-tabs v-model:activeKey="activeTab">
        <!-- 个人设置 -->
        <a-tab-pane key="profile" tab="个人设置">
          <div class="settings-section">
            <a-form
              ref="profileFormRef"
              :model="profileForm"
              :rules="profileRules"
              layout="vertical"
            >
              <a-form-item label="昵称" name="nickname">
                <a-input
                  v-model:value="profileForm.nickname"
                  placeholder="请输入昵称"
                  maxlength="20"
                />
              </a-form-item>
              
              <a-form-item label="邮箱" name="email">
                <a-input
                  v-model:value="profileForm.email"
                  placeholder="请输入邮箱"
                />
              </a-form-item>
              
              <a-form-item label="手机号" name="phone">
                <a-input
                  v-model:value="profileForm.phone"
                  placeholder="请输入手机号"
                  maxlength="11"
                />
              </a-form-item>
              
              <a-form-item>
                <a-button type="primary" @click="handleProfileSubmit" :loading="profileLoading" block>
                  保存个人信息
                </a-button>
              </a-form-item>
            </a-form>
          </div>
        </a-tab-pane>

        <!-- 账号安全 -->
        <a-tab-pane key="security" tab="账号安全">
          <div class="settings-section">
            <a-card title="修改密码" size="small">
              <a-form
                ref="passwordFormRef"
                :model="passwordForm"
                :rules="passwordRules"
                layout="vertical"
              >
                <a-form-item label="原密码" name="oldPassword">
                  <a-input-password
                    v-model:value="passwordForm.oldPassword"
                    placeholder="请输入原密码"
                  />
                </a-form-item>
                
                <a-form-item label="新密码" name="newPassword">
                  <a-input-password
                    v-model:value="passwordForm.newPassword"
                    placeholder="请输入新密码"
                  />
                  <div class="form-tip">密码长度至少 6 位，建议包含字母和数字</div>
                </a-form-item>
                
                <a-form-item label="确认新密码" name="confirmPassword">
                  <a-input-password
                    v-model:value="passwordForm.confirmPassword"
                    placeholder="请再次输入新密码"
                  />
                </a-form-item>
                
                <a-form-item>
                  <a-button type="primary" @click="handlePasswordSubmit" :loading="passwordLoading" block>
                    修改密码
                  </a-button>
                </a-form-item>
              </a-form>
            </a-card>
          </div>
        </a-tab-pane>

        <!-- 系统偏好 -->
        <a-tab-pane key="preference" tab="系统偏好">
          <div class="settings-section">
            <a-alert
              message="系统偏好设置"
              description="更多系统偏好设置正在开发中..."
              type="info"
              show-icon
            />
          </div>
        </a-tab-pane>
      </a-tabs>
    </div>
  </a-modal>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue'
import { message } from 'ant-design-vue'
import { getCurrentUser } from '@/api/auth'
import request from '@/utils/request'

const props = defineProps({
  open: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:open'])

const visible = computed({
  get: () => props.open,
  set: (value) => emit('update:open', value)
})

const activeTab = ref('profile')
const profileLoading = ref(false)
const passwordLoading = ref(false)
const profileFormRef = ref()
const passwordFormRef = ref()

const profileForm = reactive({
  nickname: '',
  email: '',
  phone: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const profileRules = {
  email: [
    { 
      type: 'email', 
      message: '请输入正确的邮箱格式', 
      trigger: 'blur' 
    }
  ],
  phone: [
    { 
      pattern: /^1[3-9]\d{9}$/, 
      message: '请输入正确的手机号', 
      trigger: 'blur' 
    }
  ]
}

const passwordRules = {
  oldPassword: [
    { required: true, message: '请输入原密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { 
      validator: (rule, value) => {
        if (value && value !== passwordForm.newPassword) {
          return Promise.reject('两次输入的密码不一致')
        }
        return Promise.resolve()
      }, 
      trigger: 'blur' 
    }
  ]
}

// 加载用户信息
const loadUserInfo = async () => {
  try {
    const res = await getCurrentUser()
    if (res.code === 200 && res.data) {
      const data = res.data
      profileForm.nickname = data.nickname || data.username
      profileForm.email = data.email || ''
      profileForm.phone = data.phone || ''
    }
  } catch (error) {
    console.error('加载用户信息失败:', error)
    message.error('加载用户信息失败')
  }
}

// 提交个人信息修改
const handleProfileSubmit = async () => {
  try {
    await profileFormRef.value.validate()
    profileLoading.value = true
    
    const token = localStorage.getItem('token')
    const response = await request({
      url: '/admin/user/profile',
      method: 'put',
      headers: {
        'Authorization': `Bearer ${token}`
      },
      params: {
        nickname: profileForm.nickname,
        email: profileForm.email,
        phone: profileForm.phone
      }
    })
    
    if (response.code === 200) {
      message.success('个人信息修改成功')
      // 重新加载用户信息
      await loadUserInfo()
    }
  } catch (error) {
    console.error('修改失败:', error)
  } finally {
    profileLoading.value = false
  }
}

// 提交密码修改
const handlePasswordSubmit = async () => {
  try {
    await passwordFormRef.value.validate()
    passwordLoading.value = true
    
    const token = localStorage.getItem('token')
    const response = await request({
      url: '/admin/user/change-password',
      method: 'post',
      headers: {
        'Authorization': `Bearer ${token}`
      },
      data: {
        oldPassword: passwordForm.oldPassword,
        newPassword: passwordForm.newPassword,
        confirmPassword: passwordForm.confirmPassword
      }
    })
    
    if (response.code === 200) {
      message.success('密码修改成功')
      // 清空表单
      passwordForm.oldPassword = ''
      passwordForm.newPassword = ''
      passwordForm.confirmPassword = ''
    }
  } catch (error) {
    console.error('修改密码失败:', error)
  } finally {
    passwordLoading.value = false
  }
}

// 关闭弹窗
const handleClose = () => {
  visible.value = false
  // 重置表单
  setTimeout(() => {
    activeTab.value = 'profile'
    profileFormRef.value?.resetFields()
    passwordFormRef.value?.resetFields()
  }, 200)
}

watch(() => props.open, (newVal) => {
  if (newVal) {
    loadUserInfo()
  }
})
</script>

<style lang="less" scoped>
.settings-modal {
  padding: 16px 0;
  
  .settings-section {
    padding: 16px;
    
    .form-tip {
      margin-top: 4px;
      font-size: 12px;
      color: rgba(0, 0, 0, 0.45);
    }
  }
}
</style>
