<template>
  <div ref="scrollContainer" class="scroll-container" @wheel.prevent="handleScroll">
    <div ref="scrollWrapper" class="scroll-wrapper">
      <slot />
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const scrollContainer = ref(null)
const scrollWrapper = ref(null)

const handleScroll = (e) => {
  const eventDelta = e.wheelDelta || -e.deltaY * 40
  const $scrollWrapper = scrollWrapper.value
  const $container = scrollContainer.value
  
  if (!$container || !$scrollWrapper) return
  
  $container.scrollLeft = $container.scrollLeft + eventDelta / 4
}

const moveToTarget = (currentTag) => {
  const $container = scrollContainer.value
  const $tagsWidth = currentTag.offsetWidth
  
  // 获取当前标签距离左侧的距离
  const offsetLeft = currentTag.offsetLeft
  
  // 容器宽度
  const containerWidth = $container.offsetWidth
  
  // 计算需要滚动的位置
  let targetPosition = offsetLeft - (containerWidth - $tagsWidth) / 2
  
  // 边界处理
  if (targetPosition < 0) {
    targetPosition = 0
  }
  
  const maxScroll = $container.scrollWidth - containerWidth
  if (targetPosition > maxScroll) {
    targetPosition = maxScroll
  }
  
  // 平滑滚动
  $container.scrollTo({
    left: targetPosition,
    behavior: 'smooth'
  })
}

defineExpose({
  moveToTarget
})
</script>

<style lang="less" scoped>
.scroll-container {
  white-space: nowrap;
  position: relative;
  overflow: hidden;
  width: 100%;
  
  .scroll-wrapper {
    display: inline-block;
  }
}
</style>
