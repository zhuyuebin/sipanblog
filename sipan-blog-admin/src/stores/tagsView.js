import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export const useTagsViewStore = defineStore('tagsView', () => {
  // 标签页列表
  const visitedViews = ref([])
  
  // 缓存的组件名称（用于 keep-alive）
  const cachedViews = ref([])
  
  // 默认标签页（控制台）
  const defaultTag = {
    path: '/dashboard',
    name: 'Dashboard',
    title: '控制台',
    key: 'dashboard',
    parentKey: '',
    affix: true // 固定标签，不可关闭
  }
  
  // 获取所有标签页
  const getVisitedViews = computed(() => visitedViews.value)
  
  // 获取缓存的视图
  const getCachedViews = computed(() => cachedViews.value)
  
  // 添加标签页
  const addView = (view) => {
    // 检查是否已存在
    const index = visitedViews.value.findIndex(v => v.path === view.path)
    
    if (index !== -1) {
      // 如果已存在，更新标题
      visitedViews.value[index].title = view.title || visitedViews.value[index].title
    } else {
      // 添加新标签页
      visitedViews.value.push({
        ...view,
        title: view.title || view.name || '未命名'
      })
    }
    
    // 添加到缓存
    addCachedView(view)
  }
  
  // 添加缓存视图
  const addCachedView = (view) => {
    const viewName = view.name
    if (cachedViews.value.includes(viewName)) return
    if (!view.meta?.noCache) {
      cachedViews.value.push(viewName)
    }
  }
  
  // 删除标签页
  const delView = (view) => {
    return new Promise((resolve) => {
      const index = visitedViews.value.findIndex(v => v.path === view.path)
      
      if (index > -1) {
        visitedViews.value.splice(index, 1)
      }
      
      // 从缓存中移除
      delCachedView(view)
      
      resolve([...visitedViews.value])
    })
  }
  
  // 删除缓存视图
  const delCachedView = (view) => {
    const viewName = view.name
    const index = cachedViews.value.indexOf(viewName)
    if (index > -1) {
      cachedViews.value.splice(index, 1)
    }
  }
  
  // 删除其他标签页
  const delOthersViews = (view) => {
    return new Promise((resolve) => {
      visitedViews.value.forEach((item, index) => {
        if (item.path !== view.path && !item.affix) {
          visitedViews.value.splice(index, 1)
          index--
        }
      })
      
      // 更新缓存
      cachedViews.value = []
      visitedViews.value.forEach(item => {
        if (item.name && !item.meta?.noCache) {
          cachedViews.value.push(item.name)
        }
      })
      
      resolve([...visitedViews.value])
    })
  }
  
  // 删除左侧标签页
  const delLeftViews = (view) => {
    return new Promise((resolve) => {
      const currentIndex = visitedViews.value.findIndex(v => v.path === view.path)
      
      visitedViews.value.forEach((item, index) => {
        if (index < currentIndex && !item.affix) {
          const i = visitedViews.value.indexOf(item)
          visitedViews.value.splice(i, 1)
        }
      })
      
      // 更新缓存
      updateCachedViews()
      
      resolve([...visitedViews.value])
    })
  }
  
  // 删除右侧标签页
  const delRightViews = (view) => {
    return new Promise((resolve) => {
      const currentIndex = visitedViews.value.findIndex(v => v.path === view.path)
      
      visitedViews.value.forEach((item, index) => {
        if (index > currentIndex && !item.affix) {
          const i = visitedViews.value.indexOf(item)
          visitedViews.value.splice(i, 1)
        }
      })
      
      // 更新缓存
      updateCachedViews()
      
      resolve([...visitedViews.value])
    })
  }
  
  // 更新缓存视图
  const updateCachedViews = () => {
    cachedViews.value = []
    visitedViews.value.forEach(item => {
      if (item.name && !item.meta?.noCache) {
        cachedViews.value.push(item.name)
      }
    })
  }
  
  // 重置标签页
  const resetViews = () => {
    visitedViews.value = [defaultTag]
    cachedViews.value = []
  }
  
  // 初始化标签页（添加默认标签页）
  const initViews = () => {
    if (visitedViews.value.length === 0) {
      visitedViews.value.push(defaultTag)
    }
  }
  
  return {
    visitedViews,
    cachedViews,
    defaultTag,
    getVisitedViews,
    getCachedViews,
    addView,
    delView,
    delOthersViews,
    delLeftViews,
    delRightViews,
    resetViews,
    initViews
  }
})
