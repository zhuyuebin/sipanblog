<template>
  <div class="settings-content">
    <!-- 系统基本信息 -->
    <a-collapse v-model:activeKey="activeKey" accordion>
      <a-collapse key="1" header="🏛️ 系统信息" forceRender>
        <div class="setting-section">
          <div class="info-item">
            <span class="label">系统名称：</span>
            <span class="value">思泮博客</span>
          </div>
          <div class="info-item">
            <span class="label">系统版本：</span>
            <span class="value">v1.0.0</span>
          </div>
          <div class="info-item">
            <span class="label">技术栈：</span>
            <span class="value">Spring Boot + Vue 3</span>
          </div>
          <div class="info-item">
            <span class="label">版权所有：</span>
            <span class="value">©2026 思泮博客</span>
          </div>
        </div>
      </a-collapse>

      <a-collapse key="2" header="⚙️ 功能配置">
        <div class="setting-section">
          <a-form layout="vertical">
            <a-form-item label="文章审核模式">
              <a-switch v-model:checked="settings.postAuditEnabled" />
              <span class="help-text">开启后用户发布的文章需要管理员审核</span>
            </a-form-item>
            
            <a-form-item label="实名认证要求">
              <a-switch v-model:checked="settings.realnameRequired" />
              <span class="help-text">开启后用户必须实名认证才能发布文章</span>
            </a-form-item>
            
            <a-form-item label="评论审核">
              <a-switch v-model:checked="settings.commentAuditEnabled" />
              <span class="help-text">开启后用户评论需要审核后才能显示</span>
            </a-form-item>
            
            <a-form-item label="允许注册">
              <a-switch v-model:checked="settings.registrationEnabled" />
              <span class="help-text">关闭后将停止新用户注册</span>
            </a-form-item>
          </a-form>
        </div>
      </a-collapse>

      <a-collapse key="3" header="🎨 界面设置">
        <div class="setting-section">
          <a-form layout="vertical">
            <a-form-item label="主题色">
              <a-select v-model:value="settings.themeColor" style="width: 200px">
                <a-select-option value="academic-white">学术白</a-select-option>
                <a-select-option value="light-gray">浅灰</a-select-option>
                <a-select-option value="paper-beige">纸 beige</a-select-option>
                <a-select-option value="warm-gray">暖灰</a-select-option>
              </a-select>
            </a-form-item>
            
            <a-form-item label="字体大小">
              <a-radio-group v-model:value="settings.fontSize">
                <a-radio value="small">小</a-radio>
                <a-radio value="medium">中</a-radio>
                <a-radio value="large">大</a-radio>
              </a-radio-group>
            </a-form-item>
            
            <a-form-item label="卡片阴影">
              <a-switch v-model:checked="settings.enableShadow" />
              <span class="help-text">开启后卡片会显示阴影效果</span>
            </a-form-item>
          </a-form>
        </div>
      </a-collapse>

      <a-collapse key="4" header="🔒 安全设置">
        <div class="setting-section">
          <a-form layout="vertical">
            <a-form-item label="登录验证码">
              <a-switch v-model:checked="settings.captchaEnabled" />
              <span class="help-text">开启后登录时需要输入验证码</span>
            </a-form-item>
            
            <a-form-item label="密码强度要求">
              <a-select v-model:value="settings.passwordStrength" style="width: 200px">
                <a-select-option value="low">低</a-select-option>
                <a-select-option value="medium">中</a-select-option>
                <a-select-option value="high">高</a-select-option>
              </a-select>
            </a-form-item>
            
            <a-form-item label="会话超时时间（分钟）">
              <a-input-number v-model:value="settings.sessionTimeout" :min="5" :max="1440" style="width: 200px" />
            </a-form-item>
          </a-form>
        </div>
      </a-collapse>
    </a-collapse>

    <div class="actions">
      <a-button type="primary" @click="handleSaveSettings" :loading="saving">
        保存设置
      </a-button>
      <a-button @click="handleReset">重置</a-button>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { message } from 'ant-design-vue'

const activeKey = ref(['1'])
const saving = ref(false)

// 系统设置默认值
const settings = reactive({
  // 功能配置
  postAuditEnabled: true,
  realnameRequired: true,
  commentAuditEnabled: false,
  registrationEnabled: true,
  
  // 界面设置
  themeColor: 'purple',
  fontSize: 'medium',
  enableShadow: true,
  
  // 安全设置
  captchaEnabled: true,
  passwordStrength: 'medium',
  sessionTimeout: 60,
})

// 保存设置
const handleSaveSettings = async () => {
  saving.value = true
  
  try {
    // TODO: 调用后端 API 保存设置
    console.log('保存系统设置:', settings)
    
    // 模拟保存
    await new Promise(resolve => setTimeout(resolve, 500))
    
    message.success('系统设置已保存')
  } catch (error) {
    message.error('保存失败：' + error.message)
  } finally {
    saving.value = false
  }
}

// 重置设置
const handleReset = () => {
  // 重置为默认值
  settings.postAuditEnabled = true
  settings.realnameRequired = true
  settings.commentAuditEnabled = false
  settings.registrationEnabled = true
  settings.themeColor = 'purple'
  settings.fontSize = 'medium'
  settings.enableShadow = true
  settings.captchaEnabled = true
  settings.passwordStrength = 'medium'
  settings.sessionTimeout = 60
  
  message.success('已重置为默认设置')
}

// 暴露方法给父组件
defineExpose({
  getSettings: () => ({ ...settings })
})
</script>

<style lang="less" scoped>
.settings-content {
  padding: 8px 0;
}

.setting-section {
  padding: 16px 0;
  
  .info-item {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 0;
    border-bottom: 1px solid #f0f0f0;
    
    &:last-child {
      border-bottom: none;
    }
    
    .label {
      font-weight: 500;
      color: #666;
      margin-right: 16px;
    }
    
    .value {
      color: #333;
      font-weight: 500;
    }
  }
  
  .help-text {
    font-size: 12px;
    color: #999;
    margin-left: 8px;
  }
}

.actions {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}
</style>
