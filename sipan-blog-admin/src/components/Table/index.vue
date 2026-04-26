<template>
  <a-table v-bind="props" :scroll="{ x: 'max-content' }">
    <template v-for="(_, name) in $slots" #[name]="slotData">
      <slot :name="name" v-bind="slotData || {}"></slot>
    </template>
  </a-table>
</template>

<script setup>
const props = defineProps({
  columns: {
    type: Array,
    required: true
  },
  dataSource: {
    type: Array,
    default: () => []
  },
  loading: {
    type: Boolean,
    default: false
  },
  pagination: {
    type: [Object, Boolean],
    default: true
  },
  rowSelection: {
    type: Object,
    default: null
  },
  bordered: {
    type: Boolean,
    default: true
  },
  size: {
    type: String,
    default: 'middle'
  }
})
</script>

<style lang="less" scoped>
// 可以在这里添加一些默认的表格样式
</style>
