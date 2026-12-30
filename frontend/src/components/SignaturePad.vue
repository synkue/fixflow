<template>
  <div class="sig-wrap">
    <canvas
      ref="canvasRef"
      class="sig-canvas"
      @pointerdown="start"
      @pointermove="move"
      @pointerup="end"
      @pointercancel="end"
      @pointerleave="end"
    ></canvas>
    <div class="sig-bar">
      <span class="muted">请客户在框内签名</span>
      <el-button size="small" @click="clear">清除重写</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

const emit = defineEmits<{ (e: 'change', value: string): void }>()
const canvasRef = ref<HTMLCanvasElement>()
let ctx: CanvasRenderingContext2D | null = null
let drawing = false
let hasInk = false
let lastX = 0
let lastY = 0
let ro: ResizeObserver | undefined

function setupCanvas() {
  const canvas = canvasRef.value
  if (!canvas) return
  const dpr = window.devicePixelRatio || 1
  const rect = canvas.getBoundingClientRect()
  const width = Math.max(rect.width, 200)
  const height = rect.height || 160
  canvas.width = Math.round(width * dpr)
  canvas.height = Math.round(height * dpr)
  ctx = canvas.getContext('2d')
  if (!ctx) return
  ctx.scale(dpr, dpr)
  ctx.lineCap = 'round'
  ctx.lineJoin = 'round'
  ctx.lineWidth = 2.6
  ctx.strokeStyle = '#0f172a'
  ctx.fillStyle = '#ffffff'
  ctx.fillRect(0, 0, width, height)
}

function pos(e: PointerEvent) {
  const rect = canvasRef.value!.getBoundingClientRect()
  return { x: e.clientX - rect.left, y: e.clientY - rect.top }
}

function start(e: PointerEvent) {
  if (!ctx) return
  drawing = true
  const p = pos(e)
  lastX = p.x
  lastY = p.y
  ctx.beginPath()
  ctx.moveTo(p.x, p.y)
  ;(e.target as HTMLElement).setPointerCapture?.(e.pointerId)
}

function move(e: PointerEvent) {
  if (!drawing || !ctx) return
  const p = pos(e)
  ctx.beginPath()
  ctx.moveTo(lastX, lastY)
  ctx.lineTo(p.x, p.y)
  ctx.stroke()
  lastX = p.x
  lastY = p.y
  hasInk = true
}

function end() {
  if (!drawing) return
  drawing = false
  if (hasInk) emit('change', toDataURL())
}

function clear() {
  const canvas = canvasRef.value
  if (!canvas || !ctx) return
  const rect = canvas.getBoundingClientRect()
  ctx.clearRect(0, 0, rect.width, rect.height)
  ctx.fillStyle = '#ffffff'
  ctx.fillRect(0, 0, rect.width, rect.height)
  hasInk = false
  emit('change', '')
}

function toDataURL(): string {
  if (!canvasRef.value || !hasInk) return ''
  return canvasRef.value.toDataURL('image/png')
}

function isEmpty() {
  return !hasInk
}

onMounted(() => {
  setupCanvas()
  ro = new ResizeObserver(() => {
    if (!hasInk) setupCanvas()
  })
  if (canvasRef.value) ro.observe(canvasRef.value)
})

onBeforeUnmount(() => ro?.disconnect())

defineExpose({ clear, toDataURL, isEmpty })
</script>

<style scoped>
.sig-wrap {
  width: 100%;
}
.sig-canvas {
  width: 100%;
  height: 160px;
  border: 1px dashed #cbd5e1;
  border-radius: 10px;
  background: #fff;
  touch-action: none;
  display: block;
  cursor: crosshair;
}
.sig-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}
</style>
