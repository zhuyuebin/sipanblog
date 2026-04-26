<template>
  <div class="login-container">
    <div class="login-box">
      <div class="login-header">
        <h1>思泮博客</h1>
        <p>后台管理系统</p>
      </div>
      
      <a-form
        ref="formRef"
        :model="formState"
        :rules="rules"
        @finish="handleLogin"
        class="login-form"
      >
        <a-form-item name="username">
          <a-input
            v-model:value="formState.username"
            size="large"
            placeholder="用户名"
          >
            <template #prefix>
              <user-outlined />
            </template>
          </a-input>
        </a-form-item>
        
        <a-form-item name="password">
          <a-input-password
            v-model:value="formState.password"
            size="large"
            placeholder="密码"
          >
            <template #prefix>
              <lock-outlined />
            </template>
          </a-input-password>
        </a-form-item>
        
        <a-form-item>
          <a-checkbox v-model:checked="formState.remember">自动登录</a-checkbox>
          <a class="forgot-password" href="#">忘记密码</a>
        </a-form-item>
        
        <a-form-item>
          <a-button
            type="primary"
            html-type="submit"
            size="large"
            :loading="loading"
            block
          >
            登录
          </a-button>
        </a-form-item>
      </a-form>
      
      <div class="login-footer">
        <p>©2026 思泮博客 版权所有</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { UserOutlined, LockOutlined } from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'
import { login, getCurrentUser } from '@/api/auth'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)

const formState = reactive({
  username: '',
  password: '',
  remember: false
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少 6 位', trigger: 'blur' }
  ]
}

const handleLogin = async () => {
  loading.value = true
  
  try {
    const res = await login({
      account: formState.username,
      password: formState.password
    })
    
    // 保存 token
    userStore.setTokens(res.data.accessToken, res.data.refreshToken)
    
    // 获取用户信息
    const userInfoRes = await getCurrentUser()
    if (userInfoRes.code === 200) {
      userStore.setUserInfo(userInfoRes.data)
      
      // 【联合校验】检查用户是否有权限访问后台（需要同时满足 userType 和 role 条件）
      if (!userStore.canAccessAdminPanel) {
        // 没有权限，不允许登录后台
        const userTypeMap = { 1: '注册用户', 2: '实名用户', 3: '管理员' }
        const currentType = userTypeMap[userInfoRes.data.userType] || '未知类型'
        message.error(`该账号${currentType ? '(' + currentType + ')' : ''}没有后台管理权限，请使用管理员账号登录`)
        userStore.logout()
        return
      }
    }
    
    message.success('登录成功')
    router.push('/')
  } catch (error) {
    console.error('登录失败:', error)
    // 错误信息由 request.js 统一处理显示
  } finally {
    loading.value = false
  }
}
</script>

<style lang="less" scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-box {
  width: 400px;
  padding: 40px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  
  .login-header {
    text-align: center;
    margin-bottom: 30px;
    
    h1 {
      font-size: 28px;
      color: #1890ff;
      margin-bottom: 8px;
    }
    
    p {
      color: rgba(0, 0, 0, 0.45);
      font-size: 14px;
    }
  }
  
  .login-form {
    :deep(.ant-form-item) {
      margin-bottom: 24px;
    }
    
    .forgot-password {
      float: right;
      color: #1890ff;
    }
  }
  
  .login-footer {
    margin-top: 24px;
    text-align: center;
    
    p {
      color: rgba(0, 0, 0, 0.45);
      font-size: 12px;
      margin: 0;
    }
  }
}
</style>
