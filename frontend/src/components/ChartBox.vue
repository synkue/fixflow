<template>
  <div ref="el" :style="{ height: typeof height === 'number' ? height + 'px' : height || '300px', width: '100%' }"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import type { ECharts } from 'echarts'

const props = defineProps<{ option: any; height?: number | string }>()
const el = ref<HTMLElement>()
let chart: ECharts | undefined
let ro: ResizeObserver | undefined

function render() {
  if (chart && props.option) {
    chart.setOption(props.option, true)
  }
}

watch(
  () => props.option,
  () => render(),
  { deep: true }
)

onMounted(() => {
  if (!el.value) return
  chart = echarts.init(el.value)
  render()
  ro = new ResizeObserver(() => chart?.resize())
  ro.observe(el.value)
})

onBeforeUnmount(() => {
  ro?.disconnect()
  chart?.dispose()
})
</script>
