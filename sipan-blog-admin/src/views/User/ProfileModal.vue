<template>
  <a-modal
    v-model:open="visible"
    title="个人中心"
    width="800px"
    :footer="null"
    @cancel="handleClose"
  >
    <div class="profile-modal">
      <a-row :gutter="24">
        <!-- 个人信息 -->
        <a-col :span="10">
          <div class="profile-card">
            <div class="avatar-section">
              <a-avatar :size="100">
                <template #icon><user-outlined /></template>
              </a-avatar>
              <div class="username">{{ userInfo.username }}</div>
              <div class="role-tag">
                <a-tag color="blue">{{ userInfo.roleName || '普通用户' }}</a-tag>
              </div>
            </div>
            
            <a-divider />
            
            <div class="info-list">
              <div class="info-item">
                <label><mail-outlined /> 邮箱:</label>
                <span>{{ userInfo.email || '-' }}</span>
              </div>
              <div class="info-item">
                <label><phone-outlined /> 手机号:</label>
                <span>{{ userInfo.phone || '-' }}</span>
              </div>
              <div class="info-item">
                <label><clock-circle-outlined /> 创建时间:</label>
                <span>{{ userInfo.createTime }}</span>
              </div>
            </div>
          </div>
        </a-col>

        <!-- 编辑表单 -->
        <a-col :span="14">
          <a-card title="编辑个人信息" size="small">
            <a-form
              ref="formRef"
              :model="form"
              :rules="rules"
              layout="vertical"
            >
              <a-form-item label="昵称" name="nickname">
                <a-input
                  v-model:value="form.nickname"
                  placeholder="请输入昵称"
                  maxlength="20"
                />
              </a-form-item>
              
              <a-form-item label="邮箱" name="email">
                <a-input
                  v-model:value="form.email"
                  placeholder="请输入邮箱"
                />
              </a-form-item>
              
              <a-form-item label="手机号" name="phone">
                <a-input
                  v-model:value="form.phone"
                  placeholder="请输入手机号"
                  maxlength="11"
                />
              </a-form-item>
              
              <a-form-item>
                <a-button type="primary" @click="handleSubmit" :loading="submitLoading" block>
                  保存修改
                </a-button>
              </a-form-item>
            </a-form>
          </a-card>
        </a-col>
      </a-row>
    </div>
  </a-modal>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue'
import { message } from 'ant-design-vue'
import { UserOutlined, MailOutlined, PhoneOutlined, ClockCircleOutlined } from '@ant-design/icons-vue'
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

const submitLoading = ref(false)
const formRef = ref()

const userInfo = reactive({
  username: '',
  email: '',
  phone: '',
  roleName: '',
  createTime: ''
})

const form = reactive({
  nickname: '',
  email: '',
  phone: ''
})

// 用于触发视图更新
const refreshFlag = ref(0)

const rules = {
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

// 加载用户信息
const loadUserInfo = async () => {
  try {
    const res = await getCurrentUser()
    console.log('📋 后端返回的用户数据:', res)
    if (res.code === 200 && res.data) {
      const data = res.data
      console.log('✅ res.data 内容:', data)
      console.log('📝 nickname:', data.nickname)
      console.log('📧 email:', data.email)
      console.log('📱 phone:', data.phone)
      
      // 使用 Object.assign 确保响应式更新
      Object.assign(userInfo, {
        username: data.username || '',
        email: data.email || '',
        phone: data.phone || '',
        createTime: data.createTime || '-'
      })
      
      // 根据用户类型显示角色名称
      if (data.userType === 3) {
        userInfo.roleName = '管理员'
      } else if (data.userType === 2) {
        userInfo.roleName = '实名用户'
      } else {
        userInfo.roleName = '普通用户'
      }
      // 如果有 roles 数组，优先使用
      if (data.roles && data.roles.length > 0) {
        userInfo.roleName = data.roles.join(', ')
      }
      
      // 填充表单
      form.nickname = data.nickname || data.username
      form.email = data.email || ''
      form.phone = data.phone || ''
      
      // 触发视图更新
      refreshFlag.value++
      
      console.log('✅ userInfo 更新后:', userInfo)
      console.log('✅ 表单数据已填充:', form)
    }
  } catch (error) {
    console.error('加载用户信息失败:', error)
    message.error('加载用户信息失败')
  }
}

// 提交修改
const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitLoading.value = true
    
    const token = localStorage.getItem('token')
    const response = await request({
      url: '/admin/user/profile',
      method: 'put',
      headers: {
        'Authorization': `Bearer ${token}`,
        'Content-Type': 'application/json'
      },
      data: {
        nickname: form.nickname,
        email: form.email,
        phone: form.phone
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
    submitLoading.value = false
  }
}

// 关闭弹窗
const handleClose = () => {
  visible.value = false
}

watch(() => props.open, (newVal) => {
  console.log('🔍 ProfileModal open 状态变化:', newVal)
  if (newVal) {
    console.log('⚡ 开始加载用户信息...')
    loadUserInfo()
  }
})
</script>

<style lang="less" scoped>
.profile-modal {
  padding: 16px 0;
  
  .profile-card {
    background: #fafafa;
    border-radius: 8px;
    padding: 24px;
    
    .avatar-section {
      text-align: center;
      
      .username {
        margin-top: 16px;
        font-size: 18px;
        font-weight: 600;
        color: rgba(0, 0, 0, 0.85);
      }
      
      .role-tag {
        margin-top: 8px;
      }
    }
    
    .info-list {
      .info-item {
        display: flex;
        align-items: center;
        margin-bottom: 16px;
        
        label {
          width: 100px;
          color: rgba(0, 0, 0, 0.65);
          display: flex;
          align-items: center;
          gap: 6px;
        }
        
        span {
          flex: 1;
          color: rgba(0, 0, 0, 0.85);
        }
      }
    }
  }
}
</style>
