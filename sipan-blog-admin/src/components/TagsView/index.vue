<template>
  <div class="tags-view-container">
    <scroll-pane ref="scrollPaneRef" class="tags-view-wrapper">
      <router-link
        v-for="tag in visitedViews"
        :key="tag.path"
        :to="{ path: tag.path }"
        custom
      >
        <template #default="{ navigate }">
          <div
            class="tags-view-item"
            :class="{ active: isActive(tag) }"
            @click="navigate"
            @click.middle="!isAffix(tag) ? closeSelectedTag(tag) : ''"
            @contextmenu.prevent="openContextMenu($event, tag)"
          >
            {{ generateTitle(tag) }}
            <close-outlined
              v-if="!isAffix(tag)"
              class="close-icon"
              @click.prevent.stop="closeSelectedTag(tag)"
            />
          </div>
        </template>
      </router-link>
    </scroll-pane>
    
    <!-- 右键菜单 -->
    <ul
      v-show="contextMenuVisible"
      :style="{ left: contextMenuLeft + 'px', top: contextMenuTop + 'px' }"
      class="contextmenu"
    >
      <li @click="refreshSelectedTag(selectedTag)">
        <reload-outlined />
        刷新页面
      </li>
      <li v-if="!isAffix(selectedTag)" @click="closeSelectedTag(selectedTag)">
        <close-outlined />
        关闭当前
      </li>
      <li @click="closeOthersTags(selectedTag)">
        <close-circle-outlined />
        关闭其他
      </li>
      <li @click="closeLeftTags(selectedTag)">
        <arrow-left-outlined />
        关闭左侧
      </li>
      <li @click="closeRightTags(selectedTag)">
        <arrow-right-outlined />
        关闭右侧
      </li>
      <li @click="closeAllTags(selectedTag)">
        <minus-circle-outlined />
        关闭全部
      </li>
    </ul>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useTagsViewStore } from '@/stores/tagsView'
import {
  CloseOutlined,
  ReloadOutlined,
  CloseCircleOutlined,
  ArrowLeftOutlined,
  ArrowRightOutlined,
  MinusCircleOutlined
} from '@ant-design/icons-vue'
import ScrollPane from './ScrollPane.vue'

const route = useRoute()
const router = useRouter()
const tagsViewStore = useTagsViewStore()

const scrollPaneRef = ref(null)
const contextMenuVisible = ref(false)
const contextMenuLeft = ref(0)
const contextMenuTop = ref(0)
const selectedTag = ref({})

const visitedViews = computed(() => tagsViewStore.getVisitedViews)

// 判断当前标签是否激活
const isActive = (tag) => {
  return tag.path === route.path
}

// 判断是否是固定标签
const isAffix = (tag) => {
  return tag.affix
}

// 生成标题
const generateTitle = (tag) => {
  return tag.title || tag.name || '未命名'
}

// 添加标签
const addTags = () => {
  const { name, path, meta } = route
  if (name && meta?.key) {
    tagsViewStore.addView({ name, path, ...meta })
  }
}

// 关闭选中的标签
const closeSelectedTag = (view) => {
  tagsViewStore.delView(view).then((visitedViews) => {
    if (isActive(view)) {
      toLastView(visitedViews, view)
    }
  })
}

// 跳转到最后一个视图
const toLastView = (visitedViews, view) => {
  const latestView = visitedViews.slice(-1)[0]
  if (latestView) {
    router.push(latestView.path || '/dashboard')
  } else {
    // 如果没有标签了，跳转到默认页
    router.push('/dashboard')
  }
}

// 刷新选中的标签
const refreshSelectedTag = (view) => {
  // 先关闭再打开，实现刷新效果
  tagsViewStore.delCachedView(view)
  const { path } = view
  router.replace({
    path: '/redirect' + path
  })
}

// 关闭其他标签
const closeOthersTags = (view) => {
  tagsViewStore.delOthersViews(view).then(() => {
    if (!isActive(view)) {
      router.push(view.path)
    }
  })
}

// 关闭左侧标签
const closeLeftTags = (view) => {
  tagsViewStore.delLeftViews(view).then(() => {
    if (!isActive(view)) {
      router.push(view.path)
    }
  })
}

// 关闭右侧标签
const closeRightTags = (view) => {
  tagsViewStore.delRightViews(view).then(() => {
    if (!isActive(view)) {
      router.push(view.path)
    }
  })
}

// 关闭所有标签（保留固定的）
const closeAllTags = (view) => {
  tagsViewStore.resetViews()
  router.push('/dashboard')
}

// 打开右键菜单
const openContextMenu = (e, tag) => {
  const menuMinWidth = 105
  
  const offsetLeft = document.body.getBoundingClientRect().left
  const offsetWidth = document.body.offsetWidth
  const maxLeft = offsetWidth - menuMinWidth
  const left = e.clientX - offsetLeft + 15
  
  if (left > maxLeft) {
    contextMenuLeft.value = maxLeft
  } else {
    contextMenuLeft.value = left
  }
  
  contextMenuTop.value = e.clientY
  contextMenuVisible.value = true
  selectedTag.value = tag
}

// 关闭右键菜单
const closeContextMenu = () => {
  contextMenuVisible.value = false
}

// 监听路由变化
watch(
  () => route.path,
  () => {
    addTags()
    moveToCurrentTag()
  }
)

// 移动滚动条到当前标签
const moveToCurrentTag = () => {
  const tags = document.querySelectorAll('.tags-view-item')
  tags.forEach((tag) => {
    if (tag.__vue__?.to?.path === route.path) {
      scrollPaneRef.value?.moveToTarget(tag)
      return
    }
  })
}

// 点击其他地方关闭菜单
onMounted(() => {
  addTags()
  document.addEventListener('click', closeContextMenu)
})
</script>

<style lang="less" scoped>
.tags-view-container {
  height: 40px;
  width: 100%;
  background: #f5f7fa;
  display: flex;
  align-items: center;
  
  .tags-view-wrapper {
    display: flex;
    align-items: center;
    height: 100%;
    overflow-x: auto;
    overflow-y: hidden;
    white-space: nowrap;
    
    &::-webkit-scrollbar {
      height: 0;
      width: 0;
    }
    
    .tags-view-item {
      display: inline-flex;
      align-items: center;
      position: relative;
      cursor: pointer;
      height: 28px;
      line-height: 28px;
      border: 1px solid #d8dce5;
      border-radius: 4px;
      color: #495060;
      background: #fff;
      padding: 0 10px;
      font-size: 12px;
      margin: 0 4px;
      transition: all 0.3s ease;
      white-space: nowrap;
      
      &:first-of-type {
        margin-left: 8px;
      }
      
      &:last-of-type {
        margin-right: 8px;
      }
      
      &:hover {
        border-color: #42b983;
        color: #42b983;
      }
      
      &.active {
        background-color: #42b983;
        color: #fff;
        border-color: #42b983;
        
        &::before {
          content: '';
          background: #fff;
          display: inline-block;
          width: 6px;
          height: 6px;
          border-radius: 50%;
          position: relative;
          margin-right: 6px;
        }
      }
      
      .close-icon {
        width: 14px;
        height: 14px;
        vertical-align: middle;
        border-radius: 50%;
        transition: all 0.3s cubic-bezier(0.645, 0.045, 0.355, 1);
        transform-origin: 100% 50%;
        margin-left: 4px;
        
        &:hover {
          background-color: #b4bccc;
          color: #fff;
        }
      }
    }
  }
  
  .contextmenu {
    margin: 0;
    background: #fff;
    z-index: 3000;
    position: absolute;
    list-style-type: none;
    padding: 3px 0;
    border-radius: 4px;
    font-size: 12px;
    font-weight: 400;
    color: #333;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
    
    li {
      margin: 0;
      padding: 5px 12px;
      line-height: 1.5;
      cursor: pointer;
      transition: all 0.2s ease;
      
      &:hover {
        background: #f5f7fa;
        color: #42b983;
      }
      
      svg {
        margin-right: 6px;
        vertical-align: -2px;
        width: 12px;
        height: 12px;
      }
    }
  }
}
</style>
