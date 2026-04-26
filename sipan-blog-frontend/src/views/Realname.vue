<template>
  <div class="realname-container">
    <div class="realname-box warm-shadow">
      <div class="header">
        <div class="icon-animation">
          <span class="bounce-icon">🆔</span>
        </div>
        <h1 class="title">实名认证</h1>
        <p class="subtitle">完成认证，开启完整创作体验 ✨</p>
      </div>

      <!-- 状态提示 -->
      <a-alert
        v-if="realnameStatus === 'APPROVED'"
        message="✅ 您已通过实名认证"
        description="恭喜！您现在可以发布文章、评论互动啦~"
        type="success"
        show-icon
        class="status-alert"
      />

      <a-alert
        v-else-if="realnameStatus === 'PENDING'"
        message="⏳ 实名认证审核中"
        description="您的认证申请已提交，请耐心等待管理员审核通过"
        type="info"
        show-icon
        class="status-alert"
      />

      <a-alert
        v-else-if="realnameStatus === 'REJECTED'"
        message="❌ 实名认证未通过"
        description="您的认证申请未通过审核，请修改信息后重新提交"
        type="warning"
        show-icon
        class="status-alert"
      />

      <a-alert
        v-if="showRestrictionAlert"
        message="⚠️ 请先完成实名认证"
        description="根据平台规定，只有实名认证用户才能发布文章。请您理解并配合完成认证。"
        type="warning"
        show-icon
        closable
        class="restriction-alert"
      />

      <!-- 认证表单 -->
      <a-form
        v-show="realnameStatus !== 'APPROVED'"
        ref="formRef"
        :model="formState"
        :rules="rules"
        @finish="handleSubmit"
        class="realname-form"
      >
        <a-form-item name="realName" label="真实姓名">
          <a-input
            v-model:value="formState.realName"
            size="large"
            placeholder="请输入您的真实姓名"
          >
            <template #prefix>
              <user-outlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item name="idCard" label="身份证号">
          <a-input
            v-model:value="formState.idCard"
            size="large"
            placeholder="请输入 18 位身份证号码"
          >
            <template #prefix>
              <idcard-outlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item name="phone" label="手机号">
          <a-input
            v-model:value="formState.phone"
            size="large"
            placeholder="请输入您的手机号"
          >
            <template #prefix>
              <mobile-outlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item name="nickname" label="昵称">
          <a-input
            v-model:value="formState.nickname"
            size="large"
            placeholder="请输入您在平台上显示的昵称（可选）"
          >
            <template #prefix>
              <smile-outlined class="input-icon" />
            </template>
          </a-input>
        </a-form-item>

        <a-form-item>
          <div class="tips-box">
            <a-alert
              message="温馨提示"
              type="info"
              show-icon
              closable
            >
              <template #description>
                <ul>
                  <li>实名认证信息仅用于身份验证，不会公开显示</li>
                  <li>请确保填写的信息真实有效，否则可能影响审核结果</li>
                  <li>认证成功后，您可以享受完整的博客功能</li>
                  <li>我们承诺保护您的个人信息安全</li>
                </ul>
              </template>
            </a-alert>
          </div>
        </a-form-item>

        <a-form-item>
          <a-button
            type="primary"
            html-type="submit"
            size="large"
            :loading="loading"
            block
            class="submit-btn"
          >
            <span v-if="!loading">
              {{ realnameStatus === 'REJECTED' ? '🔄 重新提交认证' : '📤 提交认证申请' }}
            </span>
            <span v-else>提交中...</span>
          </a-button>
        </a-form-item>
      </a-form>

      <!-- 已认证用户的操作区 -->
      <div v-if="realnameStatus === 'APPROVED'" class="approved-actions">
        <a-button type="primary" size="large" block @click="goToCreatePost">
          ✍️ 开始创作
        </a-button>
        <a-button size="large" block style="margin-top: 12px" @click="goHome">
          🏠 返回首页
        </a-button>
      </div>

      <div class="footer">
        <p>©2026 思泮博客 - 让分享更有价值 💕</p>
        <a-button 
          v-if="realnameStatus !== 'APPROVED'"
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
import { reactive, ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  UserOutlined,
  IdcardOutlined,
  MobileOutlined,
  SmileOutlined,
} from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'
import { getRealnameStatus, submitRealnameApplication } from '@/api/realname'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const realnameStatus = ref('')
const showRestrictionAlert = ref(route.query.restricted === 'true')

const formState = reactive({
  realName: '',
  idCard: '',
  phone: '',
  nickname: '',
})

// 验证规则
const rules = {
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度在 2-20 个字符之间', trigger: 'blur' },
  ],
  idCard: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    {
      pattern: /^[1-9]\d{5}(18|19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/,
      message: '请输入正确的身份证号码',
      trigger: 'blur',
    },
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    {
      pattern: /^1[3-9]\d{9}$/,
      message: '请输入正确的手机号',
      trigger: 'blur',
    },
  ],
  nickname: [
    {
      min: 2,
      max: 20,
      message: '昵称长度在 2-20 个字符之间',
      trigger: 'blur',
    },
  ],
}

// 获取实名认证状态
const fetchRealnameStatus = async () => {
  try {
    const res = await getRealnameStatus()
    if (res.code === 200) {
      // 后端返回的是数字 (0-待审核，1-已通过，2-已拒绝)，需要转换为字符串
      const statusMap = {
        0: 'PENDING',
        1: 'APPROVED',
        2: 'REJECTED'
      }
      realnameStatus.value = statusMap[res.data?.realnameStatus] || ''
      
      // 如果有昵称，填充到表单
      if (res.data?.nickname) {
        formState.nickname = res.data.nickname
      }
    }
  } catch (error) {
    console.error('获取实名状态失败:', error)
  }
}

// 提交实名认证申请
const handleSubmit = async () => {
  loading.value = true

  try {
    await submitRealnameApplication(formState)
    message.success('🎉 认证申请已提交，请等待审核')
    
    // 重新获取状态，确保页面显示正确的状态
    await fetchRealnameStatus()
    
    // 刷新用户信息，同步实名认证状态
    if (userStore.isLoggedIn()) {
      await userStore.fetchUserInfo()
      console.log('用户信息已刷新:', userStore.userInfo)
    }
    
    // 跳转到来源页面，如果没有来源则返回首页
    const redirect = route.query.redirect || '/'
    setTimeout(() => {
      router.push(redirect)
    }, 1000) // 延迟 1 秒跳转，让用户看到成功提示
  } catch (error) {
    console.error('提交认证失败:', error)
  } finally {
    loading.value = false
  }
}

// 去创建文章
const goToCreatePost = () => {
  router.push('/post/create')
}

// 返回首页
const goHome = () => {
  router.push('/')
}

onMounted(() => {
  fetchRealnameStatus()
  
  // 刷新用户信息，确保实名认证状态是最新的
  if (userStore.isLoggedIn()) {
    userStore.fetchUserInfo().then(() => {
      console.log('用户信息已刷新:', userStore.userInfo)
    }).catch((error) => {
      console.error('刷新用户信息失败:', error)
    })
  }
})
</script>

<style lang="less" scoped>
.realname-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #a8edea 0%, #fed6e3 100%);
  padding: 24px;
}

.realname-box {
  width: 100%;
  max-width: 560px;
  padding: 48px;
  background: white;
  border-radius: 24px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);

  .header {
    text-align: center;
    margin-bottom: 36px;

    .icon-animation {
      margin-bottom: 16px;

      .bounce-icon {
        font-size: 64px;
        display: inline-block;
        animation: bounce 2.5s infinite;
      }
    }

    .title {
      font-size: 32px;
      font-weight: bold;
      background: linear-gradient(135deg, #a8edea 0%, #764ba2 100%);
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
    transform: translateY(-6px);
  }
}

.status-alert {
  margin-bottom: 24px;
  border-radius: 12px !important;
}

.restriction-alert {
  margin-bottom: 24px;
  border-radius: 12px !important;
}

.realname-form {
  :deep(.ant-form-item) {
    margin-bottom: 24px;

    .ant-form-item-label > label {
      font-weight: bold;
      color: #333;
    }
  }

  .input-icon {
    color: #a8edea;
    font-size: 16px;
  }

  .tips-box {
    margin-top: 16px;

    :deep(.ant-alert) {
      border-radius: 12px;

      ul {
        margin: 8px 0 0 0;
        padding-left: 20px;

        li {
          margin-bottom: 6px;
          color: #666;
          line-height: 1.6;
        }
      }
    }
  }

  .submit-btn {
    height: 48px;
    font-size: 16px;
    font-weight: bold;
    border-radius: 24px !important;
    background: linear-gradient(135deg, #a8edea 0%, #fed6e3 100%);
    transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);

    &:hover {
      transform: translateY(-1px);
      box-shadow: 0 4px 12px rgba(168, 237, 234, 0.3);
    }
  }
}

.approved-actions {
  margin-top: 32px;

  :deep(.ant-btn) {
    border-radius: 20px !important;
  }
}

.footer {
  margin-top: 32px;
  text-align: center;

  p {
    color: rgba(0, 0, 0, 0.45);
    font-size: 12px;
    margin: 0;
  }

  .back-home-btn {
    margin-top: 16px;
    color: #a8edea;
    font-size: 14px;
    border-radius: 20px !important;
    transition: all 0.3s;

    &:hover {
      color: #764ba2;
      background-color: rgba(168, 237, 234, 0.1);
    }
  }
}
</style>
