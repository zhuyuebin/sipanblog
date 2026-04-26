<template>
  <div class="profile">
    <a-card :bordered="false" title="个人中心">
      <a-row :gutter="24">
        <!-- 个人信息 -->
        <a-col :span="12">
          <div class="profile-info">
            <div class="avatar-wrapper">
              <a-avatar :size="100">
                <template #icon><user-outlined /></template>
              </a-avatar>
            </div>
            <div class="info-item">
              <label>用户名:</label>
              <span>{{ userInfo.username }}</span>
            </div>
            <div class="info-item">
              <label>邮箱:</label>
              <span>{{ userInfo.email || '-' }}</span>
            </div>
            <div class="info-item">
              <label>手机号:</label>
              <span>{{ userInfo.phone || '-' }}</span>
            </div>
            <div class="info-item">
              <label>角色:</label>
              <span>{{ userInfo.roleName || '-' }}</span>
            </div>
            <div class="info-item">
              <label>创建时间:</label>
              <span>{{ userInfo.createTime }}</span>
            </div>
            <div class="tip-box">
              <a-alert 
                type="info" 
                message="提示" 
                description="如需修改个人信息或密码，请点击右上角头像，在系统设置中进行操作。"
                show-icon
              />
            </div>
          </div>
        </a-col>

        <!-- 快捷操作 -->
        <a-col :span="12">
          <a-card title="快捷操作" size="small">
            <a-space direction="vertical" style="width: 100%" size="large">
              <a-button type="primary" block @click="showSettings('profile')">
                <user-outlined />
                编辑个人信息
              </a-button>
              <a-button block @click="showSettings('security')">
                <lock-outlined />
                修改密码
              </a-button>
            </a-space>
          </a-card>
        </a-col>
      </a-row>
    </a-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { UserOutlined, LockOutlined } from '@ant-design/icons-vue'

const router = useRouter()
const loading = ref(false)

const userInfo = reactive({
  username: '',
  email: '',
  phone: '',
  roleName: '',
  createTime: ''
})

const form = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const rules = {
  oldPassword: [
    { required: true, message: '请输入原密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: (rule, value) => {
        if (value && value !== form.newPassword) {
          return Promise.reject('两次输入的密码不一致')
        }
        return Promise.resolve()
      }, trigger: 'blur' }
  ]
}

const formRef = ref()

// 加载用户信息
const loadUserInfo = async () => {
  try {
    // TODO: 调用后端 API 获取用户信息
    // 暂时使用模拟数据
    userInfo.username = 'admin'
    userInfo.email = 'admin@example.com'
    userInfo.phone = '13800138000'
    userInfo.roleName = '超级管理员'
    userInfo.createTime = '2026-03-01 10:00:00'
  } catch (error) {
    console.error('加载用户信息失败:', error)
  }
}

// 显示设置弹窗
const showSettings = (tab) => {
  // 通过事件总线或直接路由到个人中心页
  // 这里简化处理，直接提示用户
  message.info('请点击右上角头像打开系统设置')
}

onMounted(() => {
  loadUserInfo()
})
</script>

<style lang="less" scoped>
.profile {
  .profile-info {
    padding: 12px 0;
    
    .avatar-wrapper {
      text-align: center;
      margin-bottom: 24px;
    }
    
    .info-item {
      margin-bottom: 16px;
      display: flex;
      
      label {
        width: 100px;
        color: rgba(0, 0, 0, 0.45);
        font-weight: 500;
      }
      
      span {
        flex: 1;
        color: rgba(0, 0, 0, 0.85);
      }
    }
    
    .tip-box {
      margin-top: 24px;
    }
  }
}
</style>
