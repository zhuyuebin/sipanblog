<template>
  <a-form v-bind="props" :label-col="{ span: 4 }" :wrapper-col="{ span: 20 }">
    <template v-for="(_, name) in $slots" #[name]="slotData">
      <slot :name="name" v-bind="slotData || {}"></slot>
    </template>
  </a-form>
</template>

<script setup>
const props = defineProps({
  model: {
    type: Object,
    default: () => ({})
  },
  rules: {
    type: Object,
    default: () => ({})
  },
  layout: {
    type: String,
    default: 'horizontal'
  }
})
</script>

<style lang="less" scoped>
// 表单基础样式
</style>
