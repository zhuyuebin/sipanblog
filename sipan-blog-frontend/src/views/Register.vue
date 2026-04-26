<template>
  <div class="register-container">
    <!-- 漂浮的装饰元素 -->
    <div class="decorations">
      <div class="floating-balloon" style="top: 10%; left: 15%">🎈</div>
      <div class="floating-gift" style="top: 25%; right: 20%">🎁</div>
      <div class="floating-rainbow" style="bottom: 20%; left: 10%">🌈</div>
      <div class="floating-sparkle" style="top: 15%; left: 80%">✨</div>
      <div class="floating-flower" style="bottom: 30%; right: 15%">🌸</div>
    </div>

    <div class="register-box warm-shadow">
      <div class="login-header">
        <div class="logo-animation">
          <span class="bounce-icon">🎉</span>
        </div>
        <h1 class="title">加入思泮博客大家庭</h1>
        <p class="subtitle">免费注册，开启你的创作之旅 🚀</p>
      </div>

      <a-form
        ref="formRef"
        :model="formState"
        :rules="rules"
        @finish="handleRegister"
        class="register-form"
      >
        <a-form-item name="username">
          <a-input
            v-model:value="formState.username"
            size="large"
            placeholder="请输入用户名（4-20 位字母、数字或下划线）"
          >
            <template #prefix>
              <user-outlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item name="email">
          <a-input
            v-model:value="formState.email"
            size="large"
            placeholder="请输入邮箱地址"
          >
            <template #prefix>
              <mail-outlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item name="phone">
          <a-input
            v-model:value="formState.phone"
            size="large"
            placeholder="请输入手机号（可选）"
          >
            <template #prefix>
              <mobile-outlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item name="password">
          <a-input-password
            v-model:value="formState.password"
            size="large"
            placeholder="请输入密码（6-20 位）"
          >
            <template #prefix>
              <lock-outlined class="input-icon" />
            </template>
          </a-input-password>
        </a-form-item>

        <a-form-item name="confirmPassword">
          <a-input-password
            v-model:value="formState.confirmPassword"
            size="large"
            placeholder="请再次输入密码"
          >
            <template #prefix>
              <lock-outlined class="input-icon" />
            </template>
          </a-input-password>
        </a-form-item>

        <a-form-item name="agree">
          <a-checkbox v-model:checked="formState.agree">
            <span class="checkbox-label">
              我已阅读并同意
              <a href="#" @click.prevent="showAgreement">《用户协议》</a>
              和
              <a href="#" @click.prevent="showPrivacy">《隐私政策》</a>
            </span>
          </a-checkbox>
        </a-form-item>

        <a-form-item>
          <a-button
            type="primary"
            html-type="submit"
            size="large"
            :loading="loading"
            block
            class="register-btn"
          >
            <span v-if="!loading">🌟 立即注册</span>
            <span v-else>注册中...</span>
          </a-button>
        </a-form-item>

        <div class="login-link">
          已有账号？
          <router-link to="/login" class="login-btn">
            🔐 立即登录
          </router-link>
        </div>
      </a-form>

      <div class="register-footer">
        <p>©2026 思泮博客 版权所有</p>
        <p class="footer-note">在这里，每个人都是创作者 📝</p>
        <a-button 
          type="text" 
          size="large" 
          @click="goHome"
          class="back-home-btn"
        >
          🏠 返回首页
        </a-button>
      </div>
    </div>

    <!-- 用户协议模态框 -->
    <a-modal
      v-model:open="agreementVisible"
      title="用户协议"
      width="600px"
      ok-text="同意"
      cancel-text="不同意"
      @ok="agreementVisible = false"
    >
      <div class="agreement-content">
        <p>欢迎使用思泮博客系统！</p>
        <p>1. 本服务仅供用户进行博客创作、分享和交流。</p>
        <p>2. 用户应保证发布内容的合法性和真实性。</p>
        <p>3. 禁止发布违法、色情、暴力等不良信息。</p>
        <p>4. 平台有权对违规内容进行处理。</p>
        <p>5. 用户需妥善保管账号信息，不得转借他人。</p>
        <p>更多详细条款请参阅完整版用户协议...</p>
      </div>
    </a-modal>

    <!-- 隐私政策模态框 -->
    <a-modal
      v-model:open="privacyVisible"
      title="隐私政策"
      width="600px"
      ok-text="同意"
      cancel-text="不同意"
      @ok="privacyVisible = false"
    >
      <div class="privacy-content">
        <p>我们非常重视您的隐私保护！</p>
        <p>1. 我们会收集您的基本信息用于账号管理。</p>
        <p>2. 您的个人信息将严格保密，不会泄露给第三方。</p>
        <p>3. 您可以随时查看、修改或删除您的个人信息。</p>
        <p>4. 我们使用 Cookie 技术提升用户体验。</p>
        <p>5. 如需了解更多详情，请联系客服。</p>
        <p>更多详细内容请参阅完整版隐私政策...</p>
      </div>
    </a-modal>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  UserOutlined,
  MailOutlined,
  MobileOutlined,
  LockOutlined,
  PlusOutlined,
} from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const agreementVisible = ref(false)
const privacyVisible = ref(false)

const formState = reactive({
  username: '',
  email: '',
  phone: '',
  password: '',
  confirmPassword: '',
  agree: false,
})

// 自定义验证器：检查两次密码是否一致
const validateConfirmPassword = ({ getFieldValue }) => ({
  validator(_, value) {
    if (!value || getFieldValue('password') === value) {
      return Promise.resolve()
    }
    return Promise.reject(new Error('两次输入的密码不一致'))
  },
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    {
      pattern: /^[a-zA-Z0-9_]{4,20}$/,
      message: '用户名必须是 4-20 位的字母、数字或下划线',
      trigger: 'blur',
    },
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    {
      type: 'email',
      message: '请输入正确的邮箱格式',
      trigger: 'blur',
    },
  ],
  phone: [
    {
      pattern: /^1[3-9]\d{9}$/,
      message: '请输入正确的手机号',
      trigger: 'blur',
    },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度必须在 6-20 位之间', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    validateConfirmPassword,
  ],
  agree: [
    {
      validator: (_, value) => {
        if (value) {
          return Promise.resolve()
        }
        return Promise.reject(new Error('请先同意用户协议和隐私政策'))
      },
      trigger: 'change',
    },
  ],
}

const handleRegister = async () => {
  loading.value = true

  try {
    await userStore.userRegister({
      username: formState.username,
      email: formState.email,
      phone: formState.phone,
      password: formState.password,
    })

    message.success('🎉 注册成功！即将跳转到登录页面...')

    setTimeout(() => {
      router.push('/login')
    }, 1500)
  } catch (error) {
    console.error('注册失败:', error)
    // 错误信息由 request.js 统一处理显示
  } finally {
    loading.value = false
  }
}

const showAgreement = () => {
  agreementVisible.value = true
}

const showPrivacy = () => {
  privacyVisible.value = true
}

// 返回首页
const goHome = () => {
  router.push('/')
}
</script>

<style lang="less" scoped>
.register-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #ff9a9e 0%, #fad0c4 100%);
  position: relative;
  overflow: hidden;

  .decorations {
    position: absolute;
    width: 100%;
    height: 100%;
    pointer-events: none;

    .floating-balloon,
    .floating-gift,
    .floating-rainbow,
    .floating-sparkle,
    .floating-flower {
      position: absolute;
      font-size: 40px;
      animation: float 8s ease-in-out infinite;
      opacity: 0.25;
    }

    .floating-balloon {
      animation-delay: 0s;
      font-size: 50px;
    }

    .floating-gift {
      animation-delay: 1.5s;
    }

    .floating-rainbow {
      animation-delay: 3s;
      font-size: 60px;
    }

    .floating-sparkle {
      animation-delay: 4.5s;
    }

    .floating-flower {
      animation-delay: 2s;
    }
  }
}

@keyframes float {
  0%,
  100% {
    transform: translateY(0) rotate(0deg);
  }
  50% {
    transform: translateY(-8px) rotate(3deg);
  }
}

.register-box {
  width: 480px;
  padding: 48px;
  background: white;
  border-radius: 24px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  position: relative;
  z-index: 1;

  .login-header {
    text-align: center;
    margin-bottom: 36px;

    .logo-animation {
      margin-bottom: 16px;

      .bounce-icon {
        font-size: 64px;
        display: inline-block;
        animation: bounce 2s infinite;
      }
    }

    .title {
      font-size: 32px;
      font-weight: bold;
      background: linear-gradient(135deg, #ff6b6b 0%, #f7a593 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
      margin-bottom: 12px;
    }

    .subtitle {
      color: rgba(0, 0, 0, 0.65);
      font-size: 16px;
    }
  }
}

@keyframes bounce {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-10px);
  }
}

.register-form {
  :deep(.ant-form-item) {
    margin-bottom: 20px;
  }

  .input-icon {
    color: #ff6b6b;
    font-size: 16px;
  }

  .checkbox-label {
    color: #666;
    font-size: 14px;

    a {
      color: #ff6b6b;
      text-decoration: none;

      &:hover {
        text-decoration: underline;
      }
    }
  }

  // 头像上传样式
  .avatar-uploader {
    :deep(.ant-upload) {
      width: 96px;
      height: 96px;
      border-radius: 50%;
      overflow: hidden;
    }

    .avatar-preview {
      width: 96px;
      height: 96px;
      border-radius: 50%;
      object-fit: cover;
    }

    .upload-text {
      font-size: 12px;
      color: #999;
      margin-top: 4px;
    }
  }

  .register-btn {
    height: 48px;
    font-size: 16px;
    font-weight: bold;
    border-radius: 24px !important;
    background: linear-gradient(135deg, #ff6b6b 0%, #f7a593 100%);
    transition: all 0.3s;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 6px 16px rgba(255, 107, 107, 0.4);
    }
  }
}

.login-link {
  text-align: center;
  color: #666;
  font-size: 14px;
  margin-top: 16px;

  .login-btn {
    color: #ff6b6b;
    font-weight: bold;
    text-decoration: none;
    margin-left: 4px;

    &:hover {
      text-decoration: underline;
    }
  }
}

.register-footer {
  margin-top: 32px;
  text-align: center;

  p {
    color: rgba(0, 0, 0, 0.45);
    font-size: 12px;
    margin: 8px 0;
  }

  .footer-note {
    font-size: 13px;
    color: #ff6b6b;
  }

  .back-home-btn {
    margin-top: 16px;
    color: #ff6b6b;
    font-size: 14px;
    border-radius: 20px !important;
    transition: all 0.3s;

    &:hover {
      color: #f7a593;
      background-color: rgba(255, 107, 107, 0.1);
    }
  }
}

.agreement-content,
.privacy-content {
  max-height: 400px;
  overflow-y: auto;
  line-height: 1.8;
  color: #666;

  p {
    margin-bottom: 12px;
  }
}
</style>
