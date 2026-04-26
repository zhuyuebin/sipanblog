<template>
  <div class="login-container">
    <!-- 漂浮的装饰元素 -->
    <div class="decorations">
      <div class="floating-star" style="top: 10%; left: 10%">⭐</div>
      <div class="floating-cloud" style="top: 20%; right: 15%">☁️</div>
      <div class="floating-heart" style="bottom: 15%; left: 20%">💖</div>
      <div class="floating-moon" style="top: 30%; left: 80%">🌙</div>
      <div class="floating-sun" style="bottom: 25%; right: 10%">☀️</div>
    </div>

    <div class="login-box warm-shadow">
      <div class="login-header">
        <div class="logo-animation">
          <span class="bounce-icon">📝</span>
        </div>
        <h1 class="title">欢迎来到思泮博客</h1>
        <p class="subtitle">登录开启你的知识分享之旅 ✨</p>
      </div>

      <a-form
        ref="formRef"
        :model="formState"
        :rules="rules"
        @finish="handleLogin"
        class="login-form"
      >
        <a-form-item name="account">
          <a-input
            v-model:value="formState.account"
            size="large"
            placeholder="请输入用户名/邮箱/手机号"
          >
            <template #prefix>
              <user-outlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item name="password">
          <a-input-password
            v-model:value="formState.password"
            size="large"
            placeholder="请输入密码"
          >
            <template #prefix>
              <lock-outlined class="input-icon" />
            </template>
          </a-input-password>
        </a-form-item>

        <a-form-item>
          <div class="form-options">
            <a-checkbox v-model:checked="formState.remember">
              <span class="checkbox-label">🔒 记住我，免密登录</span>
            </a-checkbox>
            <a class="forgot-password" href="#">忘记密码？</a>
          </div>
        </a-form-item>

        <a-form-item>
          <a-button
            type="primary"
            html-type="submit"
            size="large"
            :loading="loading"
            block
            class="login-btn"
          >
            <span v-if="!loading">🚀 立即登录</span>
            <span v-else>登录中...</span>
          </a-button>
        </a-form-item>

        <div class="divider">
          <span>或者</span>
        </div>

        <div class="register-link">
          还没有账号？
          <router-link to="/register" class="register-btn">
            🎉 免费注册
          </router-link>
        </div>
      </a-form>

        <div class="login-footer">
        <p>©2026 思泮博客 版权所有</p>
        <p class="footer-note">用文字记录生活，用分享传递价值 💕</p>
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
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import { UserOutlined, LockOutlined } from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'
import RsaUtil from '@/utils/rsa'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)

const formState = reactive({
  account: '',
  password: '',
  remember: false,
})

const rules = {
  account: [
    { required: true, message: '请输入用户名/邮箱/手机号', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少 6 位', trigger: 'blur' },
  ],
}

const handleLogin = async () => {
  loading.value = true

  try {
    // 暂时使用明文密码（RSA 密钥对不匹配，待修复）
    // const encryptedPassword = RsaUtil.encrypt(formState.password)
    
    await userStore.userLogin({
      account: formState.account,
      password: formState.password, // 使用明文密码
      encrypted: false, // 标记未加密
    })

    // 如果选择了记住我，保存到 localStorage
    if (formState.remember) {
      localStorage.setItem('remembered_account', formState.account)
    } else {
      localStorage.removeItem('remembered_account')
    }

    message.success('🎉 登录成功！欢迎回来~')

    // 跳转到之前访问的页面或首页
    const redirect = route.query.redirect || '/'
    router.push(redirect)
  } catch (error) {
    console.error('登录失败:', error)
    // 错误信息由 request.js 统一处理显示
  } finally {
    loading.value = false
  }
}

// 返回首页
const goHome = () => {
  router.push('/')
}

// 页面加载时检查是否有记住的账号
if (localStorage.getItem('remembered_account')) {
  formState.account = localStorage.getItem('remembered_account')
  formState.remember = true
}
</script>

<style lang="less" scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  position: relative;
  overflow: hidden;

  .decorations {
    position: absolute;
    width: 100%;
    height: 100%;
    pointer-events: none;

    .floating-star,
    .floating-cloud,
    .floating-heart,
    .floating-moon,
    .floating-sun {
      position: absolute;
      font-size: 40px;
      animation: float 8s ease-in-out infinite;
      opacity: 0.25;
    }

    .floating-star {
      animation-delay: 0s;
    }

    .floating-cloud {
      animation-delay: 1s;
      font-size: 60px;
    }

    .floating-heart {
      animation-delay: 2s;
    }

    .floating-moon {
      animation-delay: 3s;
    }

    .floating-sun {
      animation-delay: 4s;
      font-size: 50px;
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

.login-box {
  width: 460px;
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
      background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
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

.login-form {
  :deep(.ant-form-item) {
    margin-bottom: 24px;
  }

  .input-icon {
    color: #667eea;
    font-size: 16px;
  }

  .form-options {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .checkbox-label {
      color: #666;
      font-size: 14px;
    }

    .forgot-password {
      color: #667eea;
      font-size: 14px;
      text-decoration: none;

      &:hover {
        text-decoration: underline;
      }
    }
  }

  .login-btn {
    height: 48px;
    font-size: 16px;
    font-weight: bold;
    border-radius: 24px !important;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);

    &:hover {
      transform: translateY(-1px);
      box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
    }
  }
}

.divider {
  text-align: center;
  margin: 24px 0;
  position: relative;

  &::before,
  &::after {
    content: '';
    position: absolute;
    top: 50%;
    width: 30%;
    height: 1px;
    background: #e8e8e8;
  }

  &::before {
    left: 0;
  }

  &::after {
    right: 0;
  }

  span {
    color: #999;
    font-size: 14px;
    background: white;
    padding: 0 12px;
    position: relative;
  }
}

.register-link {
  text-align: center;
  color: #666;
  font-size: 14px;

  .register-btn {
    color: #667eea;
    font-weight: bold;
    text-decoration: none;
    margin-left: 4px;

    &:hover {
      text-decoration: underline;
    }
  }
}

.login-footer {
  margin-top: 32px;
  text-align: center;

  p {
    color: rgba(0, 0, 0, 0.45);
    font-size: 12px;
    margin: 8px 0;
  }

  .footer-note {
    font-size: 13px;
    color: #667eea;
  }

  .back-home-btn {
    margin-top: 16px;
    color: #667eea;
    font-size: 14px;
    border-radius: 20px !important;
    transition: all 0.3s;

    &:hover {
      color: #764ba2;
      background-color: rgba(102, 126, 234, 0.1);
    }
  }
}
</style>
