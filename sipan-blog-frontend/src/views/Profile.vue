<template>
  <div class="profile-modal">
    <!-- 用户信息卡片 -->
    <div class="user-card">
      <div class="avatar-section">
        <!-- 头像上传组件 -->
        <a-upload
          name="file"
          list-type="picture-card"
          class="avatar-uploader"
          :show-upload-list="false"
          action="/api/file/upload"
          :headers="{
            Authorization: `Bearer ${userStore.accessToken}`
          }"
          :before-upload="beforeUpload"
          @change="handleAvatarChange"
          @error="handleUploadError"
        >
          <img v-if="userAvatar" :src="userAvatar" alt="avatar" class="avatar" />
          <div v-else>
            <plus-outlined />
            <div>上传头像</div>
          </div>
        </a-upload>
        <h2 class="username">{{ userStore.userInfo?.username || '用户' }}</h2>
        <p class="nickname">{{ userStore.userInfo?.nickname || '暂无昵称' }}</p>
      </div>

      <div class="info-section">
        <div class="info-item">
          <div class="info-icon-wrapper">
            <mail-outlined class="icon" />
          </div>
          <div class="info-content">
            <span class="info-label">邮箱：</span>
            <span class="info-value">{{ (userStore.userInfo?.email && userStore.userInfo.email.trim()) ? userStore.userInfo.email : '未绑定' }}</span>
          </div>
        </div>
        <div class="info-item">
          <div class="info-icon-wrapper">
            <mobile-outlined class="icon" />
          </div>
          <div class="info-content">
            <span class="info-label">手机：</span>
            <span class="info-value">{{ (userStore.userInfo?.phone && userStore.userInfo.phone.trim()) ? userStore.userInfo.phone : '未绑定' }}</span>
          </div>
        </div>
        <div class="info-item">
          <div class="info-icon-wrapper">
            <idcard-outlined class="icon" />
          </div>
          <div class="info-content">
            <span class="info-label">实名：</span>
            <span>
              <a-tag :color="realnameTagColor">
                {{ realnameStatusText }}
              </a-tag>
            </span>
          </div>
        </div>
      </div>

      <div class="actions">
        <a-button type="primary" block @click="showEditProfile = true">
          编辑资料
        </a-button>
        <a-button block style="margin-top: 12px" @click="handleRealname">
          实名认证
        </a-button>
        <a-button block style="margin-top: 12px" @click="showChangePassword = true">
          修改密码
        </a-button>
      </div>
    </div>

    <!-- 我的文章 -->
    <div class="posts-section">
      <h3 class="section-title">📝 我的文章</h3>
      <div class="post-list">
        <div
          v-for="post in myPosts"
          :key="post.id"
          class="post-item"
          @click="viewPost(post.id)"
        >
          <div class="post-title">{{ post.title }}</div>
          <div class="post-meta">
            <span><eye-outlined /> {{ post.viewCount }}</span>
            <span style="margin-left: 16px"><message-outlined /> {{ post.commentCount }}</span>
            <span style="margin-left: 16px; margin-right: 16px">{{ formatDate(post.createTime) }}</span>
            <a-tag color="red" v-if="isHotPost(post)">🔥 热门</a-tag>
            <a-tag color="green" v-if="post.status === 2">已发布</a-tag>
            <a-tag color="gold" v-else-if="post.status === 1">待审核</a-tag>
            <a-tag color="red" v-else-if="post.status === 3">已拒绝</a-tag>
            <a-tag color="default" v-else-if="post.status === 0">草稿</a-tag>
          </div>
          <!-- 标签展示 -->
          <div class="post-tags" v-if="post.tags && post.tags.length > 0">
            <a-tag
              v-for="tag in post.tags"
              :key="tag.id || tag"
              color="blue"
              size="small"
            >
              {{ typeof tag === 'string' ? tag : (tag.tagName || tag.name || '未知标签') }}
            </a-tag>
          </div>
        </div>

        <a-empty v-if="myPosts.length === 0" description="暂无文章">
          <a-button type="primary" @click="handleCreatePost">
            写第一篇文章
          </a-button>
        </a-empty>
      </div>
    </div>

    <!-- 编辑资料弹窗 -->
    <a-modal
      v-model:open="showEditProfile"
      title="编辑个人资料"
      ok-text="保存"
      cancel-text="取消"
      @ok="handleUpdateProfile"
    >
      <a-form :model="editForm" layout="vertical">
        <a-form-item label="昵称">
          <a-input v-model:value="editForm.nickname" placeholder="请输入昵称" />
        </a-form-item>
        <a-form-item label="邮箱">
          <a-input v-model:value="editForm.email" placeholder="请输入邮箱" />
        </a-form-item>
        <a-form-item label="手机号">
          <a-input v-model:value="editForm.phone" placeholder="请输入手机号" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 修改密码弹窗 -->
    <a-modal
      v-model:open="showChangePassword"
      title="修改密码"
      ok-text="确认修改"
      cancel-text="取消"
      @ok="handleChangePassword"
      :confirm-loading="changePasswordLoading"
    >
      <a-form ref="passwordFormRef" :model="passwordForm" layout="vertical">
        <a-form-item 
          label="当前密码" 
          name="oldPassword"
          :rules="[{ required: true, message: '请输入当前密码', trigger: 'blur' }]"
        >
          <a-input-password 
            v-model:value="passwordForm.oldPassword" 
            placeholder="请输入当前密码" 
            size="large"
          />
        </a-form-item>
        <a-form-item 
          label="新密码" 
          name="newPassword"
          :rules="[
            { required: true, message: '请输入新密码', trigger: 'blur' },
            { min: 6, message: '密码长度至少 6 位', trigger: 'blur' }
          ]"
        >
          <a-input-password 
            v-model:value="passwordForm.newPassword" 
            placeholder="请输入新密码（6-20 位）" 
            size="large"
          />
        </a-form-item>
        <a-form-item 
          label="确认新密码" 
          name="confirmPassword"
          :rules="[
            { required: true, message: '请再次输入新密码', trigger: 'blur' },
            { validator: validateConfirmPassword, trigger: 'blur' }
          ]"
        >
          <a-input-password 
            v-model:value="passwordForm.confirmPassword" 
            placeholder="请再次输入新密码" 
            size="large"
          />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import { uploadAvatar, updateUserProfile } from '@/api/user'
import { useRouter } from 'vue-router'
import {
  MailOutlined,
  MobileOutlined,
  IdcardOutlined,
  EyeOutlined,
  MessageOutlined,
} from '@ant-design/icons-vue'
import { useUserStore } from '@/stores/user'
import { getUserPosts } from '@/api/blog'
import { getRealnameStatus } from '@/api/realname'
import request from '@/utils/request'

const router = useRouter()
const userStore = useUserStore()
const showEditProfile = ref(false)
const showChangePassword = ref(false)
const changePasswordLoading = ref(false)
const myPosts = ref([])
const realnameStatus = ref('')
const passwordFormRef = ref()

// 头像相关 - 使用 avatar.js 工具函数处理
import { getAvatarUrl } from '@/utils/avatar'

const userAvatar = computed(() => {
  if (!userStore.userInfo) {
    console.log('⚠️ [userAvatar] userInfo 未加载')
    return getAvatarUrl('')
  }
  
  // 调试信息：打印后端返回的原始 avatar 值
  console.log('🔍 [userAvatar] 后端返回的 avatar 原始值:', userStore.userInfo.avatar)
  
  // 使用工具函数处理头像 URL
  const avatarUrl = getAvatarUrl(userStore.userInfo.avatar)
  console.log('✅ [userAvatar] 最终使用的头像 URL:', avatarUrl)
  
  return avatarUrl
})

// 上传前校验
const beforeUpload = (file) => {
  const isJpgOrPng = file.type === 'image/jpeg' || file.type === 'image/png'
  if (!isJpgOrPng) {
    message.error('只能上传 JPG/PNG 格式的图片!')
    return false
  }
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isLt2M) {
    message.error('图片大小不能超过 2MB!')
    return false
  }
  return true
}

// 处理头像上传
const handleAvatarChange = async ({ file }) => {
  console.log('📸 文件上传状态:', file.status)
  console.log('📸 文件响应:', file.response)
  
  if (file.status === 'done') {
    const response = file.response
    if (response.code === 200) {
      // 后端返回的 url 已经是完整路径（包含 /files/），直接使用
      const avatarUrl = response.data.url
      console.log('✅ 上传成功，头像 URL:', avatarUrl)
      console.log('👤 当前用户信息:', userStore.userInfo)
      
      // 调用 API 更新用户信息（会先更新 register.avatar，然后同步更新 realname.avatar）
      try {
        console.log('📡 准备调用 updateUserProfile API...')
        // 🔥 关键修复：只传递 avatar 字段，不传递其他字段，避免覆盖数据库中的有效数据
        const payload = {
          avatar: avatarUrl
        }
        
        console.log('📦 发送的完整 payload:', JSON.stringify(payload))
        console.log('🔍 avatar 值检查:', payload.avatar ? '✅ 有值' : '❌ 无值')
        console.log('🔍 avatar 类型:', typeof payload.avatar)
        console.log('🔍 avatar 长度:', payload.avatar?.length)
        
        const res = await updateUserProfile(payload)
        
        console.log('📥 API 响应:', res)
        console.log('📥 API 响应 code:', res.code)
        console.log('📥 API 响应 message:', res.message)
        
        if (res.code === 200) {
          message.success('头像上传成功')
          // 重新获取用户信息，确保从 register.avatar 获取最新的头像
          console.log('🔄 重新获取用户信息...')
          await userStore.fetchUserInfo()
          console.log('✅ 用户信息已刷新:', userStore.userInfo)
          console.log('✅ 新头像路径:', userStore.userInfo?.avatar)
        } else {
          message.error(res.message || '更新用户信息失败')
          console.error('❌ 更新失败，响应码:', res.code)
        }
      } catch (error) {
        message.error('头像上传成功，但更新用户信息失败')
        console.error('❌ 更新用户信息失败:', error)
        console.error('❌ 错误详情:', error.response?.data)
        console.error('❌ 错误状态码:', error.response?.status)
        console.error('❌ 错误消息:', error.response?.data?.message)
      }
    } else {
      message.error(response.message || '头像上传失败')
      console.error('❌ 上传失败，响应:', response)
    }
  } else if (file.status === 'error') {
    console.error('上传错误详情:', {
      file: file.name,
      error: file.error,
      response: file.response,
      status: file.status
    })
    const errorMsg = file.response?.message || file.error?.message || '网络错误，上传失败'
    message.error(errorMsg)
  }
}

// 处理上传错误
const handleUploadError = (error, file) => {
  console.error('上传组件错误:', {
    error,
    file: file.name,
    type: file.type,
    size: file.size
  })
  message.error('上传失败，请检查网络连接或重试')
}

// 编辑表单 - 初始值设为空字符串，避免引用类型问题
const editForm = reactive({
  nickname: '',
  email: '',
  phone: '',
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const realnameTagColor = computed(() => {
  switch (realnameStatus.value) {
    case 'APPROVED':
      return 'green'
    case 'PENDING':
      return 'orange'
    case 'REJECTED':
      return 'red'
    default:
      return 'default'
  }
})

const realnameStatusText = computed(() => {
  switch (realnameStatus.value) {
    case 'APPROVED':
      return '已认证'
    case 'PENDING':
      return '审核中'
    case 'REJECTED':
      return '未通过'
    default:
      return '未认证'
  }
})

// 获取用户的文章列表
const fetchMyPosts = async () => {
  // 确保用户信息已加载
  if (!userStore.userInfo?.userId) {
    console.warn('用户信息未加载，尝试刷新用户信息...')
    try {
      await userStore.fetchUserInfo()
    } catch (error) {
      console.error('刷新用户信息失败:', error)
      return
    }
  }
  
  const userId = userStore.userInfo?.userId
  if (!userId) return

  try {
    const res = await getUserPosts(userId, { pageNum: 1, pageSize: 10 })
    if (res.code === 200) {
      myPosts.value = res.data.records || []
    }
  } catch (error) {
    console.error('获取文章列表失败:', error)
  }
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
    }
  } catch (error) {
    console.error('获取实名状态失败:', error)
  }
}

// 自定义验证器：检查两次输入的密码是否一致
const validateConfirmPassword = () => ({
  validator(_, value) {
    if (!value) {
      return Promise.reject(new Error('请再次输入新密码'))
    }
    if (value !== passwordForm.newPassword) {
      return Promise.reject(new Error('两次输入的密码不一致'))
    }
    return Promise.resolve()
  },
})

// 更新个人资料
const handleUpdateProfile = async () => {
  try {
    const payload = {}
    
    // 只有当字段存在且不为空时才传递
    if (editForm.nickname && editForm.nickname.trim()) {
      payload.nickname = editForm.nickname
    }
    if (editForm.email && editForm.email.trim()) {
      payload.email = editForm.email
    }
    if (editForm.phone && editForm.phone.trim()) {
      payload.phone = editForm.phone
    }
    
    console.log('📦 发送的数据:', payload)
    
    const res = await updateUserProfile(payload)
    
    if (res.code === 200) {
      message.success('资料更新成功')
      showEditProfile.value = false
      // 重新获取用户信息
      await userStore.fetchUserInfo()
      // 更新表单数据
      editForm.nickname = userStore.userInfo?.nickname || ''
      editForm.email = userStore.userInfo?.email || ''
      editForm.phone = userStore.userInfo?.phone || ''
    } else {
      message.error(res.message || '更新失败')
    }
  } catch (error) {
    message.error('更新失败')
    console.error('更新失败:', error)
  }
}

// 修改密码
const handleChangePassword = async () => {
  console.log('点击了确认修改按钮')
  console.log('表单数据:', passwordForm)
  
  // 手动验证
  if (!passwordForm.oldPassword) {
    message.error('请输入当前密码')
    return
  }
  if (!passwordForm.newPassword) {
    message.error('请输入新密码')
    return
  }
  if (passwordForm.newPassword.length < 6) {
    message.error('新密码长度至少 6 位')
    return
  }
  if (!passwordForm.confirmPassword) {
    message.error('请再次输入新密码')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    message.error('两次输入的密码不一致')
    return
  }
  
  console.log('手动验证通过，准备发送请求...')
  changePasswordLoading.value = true
  
  try {
    const response = await request.post('/admin/user/change-password', {
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
      confirmPassword: passwordForm.confirmPassword,
    })
    
    console.log('后端响应:', response)
    message.success('🎉 密码修改成功！请重新登录')
    showChangePassword.value = false
    
    // 清空表单
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    
    // 退出登录，让用户重新登录
    setTimeout(() => {
      userStore.userLogout()
      router.push('/login')
    }, 1500)
  } catch (error) {
    console.error('密码修改失败:', error)
    console.error('错误详情:', error.response?.data || error.message)
    // 错误信息由 request.js 统一处理显示
  } finally {
    changePasswordLoading.value = false
  }
}

// 查看文章
const viewPost = (postId) => {
  router.push(`/post/${postId}`)
}

// 实名认证
const handleRealname = () => {
  router.push('/realname')
}

// 创建文章
const handleCreatePost = () => {
  router.push('/post/create')
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
  })
}

// 判断是否为热门文章（根据后端返回的热度分数）
const isHotPost = (post) => {
  // 直接使用后端计算的热度分数
  const hotScore = post.hotScore || 0
  return hotScore >= 300
}

onMounted(() => {
  // 刷新用户信息，确保实名认证状态是最新的
  if (userStore.isLoggedIn()) {
    userStore.fetchUserInfo().then(() => {
      console.log('用户信息已刷新:', userStore.userInfo)
      console.log('✅ 邮箱:', userStore.userInfo?.email)
      console.log('✅ 手机号:', userStore.userInfo?.phone)
      // 更新表单数据
      editForm.nickname = userStore.userInfo?.nickname || ''
      editForm.email = userStore.userInfo?.email || ''
      editForm.phone = userStore.userInfo?.phone || ''
    }).catch((error) => {
      console.error('刷新用户信息失败:', error)
    })
  }
  
  fetchMyPosts()
  fetchRealnameStatus()
})
</script>

<style lang="less" scoped>
.profile-modal {
  padding: 24px 0;

  .user-card {
    text-align: center;

    .avatar-section {
      margin-bottom: 24px;

      :deep(.avatar-uploader) {
        width: 120px;
        height: 120px;
        margin: 0 auto 16px;
        
        .ant-upload {
          width: 120px;
          height: 120px;
          border-radius: 50%;
          overflow: hidden;
          display: flex;
          align-items: center;
          justify-content: center;
          background: #f8f9fa;
          border: 2px dashed #d9d9d9;
          transition: all 0.3s ease;

          &:hover {
            border-color: #667eea;
            box-shadow: 0 4px 12px rgba(102, 126, 234, 0.2);
          }

          img {
            width: 100%;
            height: 100%;
            object-fit: cover;
          }
        }
      }

      .username {
        font-size: 24px;
        font-weight: bold;
        color: #333;
        margin: 16px 0 8px;
      }

      .nickname {
        color: #999;
        font-size: 14px;
      }
    }

    .info-section {
      text-align: left;
      margin-bottom: 24px;
      background: linear-gradient(135deg, rgba(248, 249, 250, 0.8) 0%, rgba(255, 250, 245, 0.9) 100%);
      border-radius: 16px;
      padding: 20px;
      border: 1px solid rgba(255, 107, 107, 0.08);

      .info-item {
        display: flex;
        align-items: center;
        gap: 16px;
        margin-bottom: 16px;
        padding: 12px;
        border-radius: 12px;
        background: white;
        transition: all 0.3s ease;
        border: 1px solid rgba(255, 107, 107, 0.05);

        &:last-child {
          margin-bottom: 0;
        }

        &:hover {
          transform: translateX(4px);
          box-shadow: 0 4px 12px rgba(255, 107, 107, 0.1);
          border-color: rgba(255, 107, 107, 0.15);
        }

        .info-icon-wrapper {
          width: 40px;
          height: 40px;
          border-radius: 50%;
          background: linear-gradient(135deg, rgba(255, 107, 107, 0.1) 0%, rgba(255, 142, 83, 0.15) 100%);
          display: flex;
          align-items: center;
          justify-content: center;
          flex-shrink: 0;
          transition: all 0.3s ease;

          .info-item:hover & {
            background: linear-gradient(135deg, rgba(255, 107, 107, 0.2) 0%, rgba(255, 142, 83, 0.25) 100%);
            transform: scale(1.1) rotate(5deg);
          }

          .icon {
            color: #ff6b6b;
            font-size: 18px;
          }
        }

        .info-content {
          flex: 1;
          display: flex;
          align-items: center;
          gap: 8px;
          min-width: 0;

          .info-label {
            color: #999;
            font-size: 14px;
            font-weight: 500;
            white-space: nowrap;
          }

          .info-value {
            color: #333;
            font-size: 15px;
            font-weight: 600;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
          }
        }
      }
    }

    .actions {
      margin-top: 24px;

      :deep(.ant-btn) {
        border-radius: 20px !important;
        transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);

        &:hover {
          transform: translateY(-1px);
          box-shadow: 0 3px 10px rgba(102, 126, 234, 0.25);
        }

        &:nth-child(1) {
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          border: none;
        }

        &:nth-child(2) {
          background: linear-gradient(135deg, #a8edea 0%, #fed6e3 100%);
          border: none;
          color: #333;
        }

        &:nth-child(3) {
          background: linear-gradient(135deg, #ff9a9e 0%, #fad0c4 100%);
          border: none;
          color: #fff;
        }
      }
    }
  }

  .posts-section {
    margin-top: 32px;

    .section-title {
      font-size: 20px;
      font-weight: bold;
      color: #333;
      margin: 20px 0;
    }

    .post-list {
      display: flex;
      flex-direction: column;
      gap: 16px;
      max-height: 400px;
      overflow-y: auto;
      padding-right: 8px;

      .post-item {
        padding: 16px;
        border: 1px solid #f0f0f0;
        border-radius: 12px;
        cursor: pointer;
        transition: all 0.3s;
        background: white;

        &:hover {
          border-color: #667eea;
          box-shadow: 0 2px 6px rgba(102, 126, 234, 0.12);
          transform: translateY(-1px);
        }

        .post-title {
          font-size: 16px;
          font-weight: bold;
          color: #333;
          margin-bottom: 8px;
        }

        .post-meta {
          display: flex;
          align-items: center;
          flex-wrap: wrap;
          gap: 8px;
          color: #999;
          font-size: 13px;
        }
        
        .post-tags {
          margin-top: 8px;
          display: flex;
          flex-wrap: wrap;
          gap: 4px;
        }
      }
    }
  }
}
</style>