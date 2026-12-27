<!-- Lucian UX/UI Prompt #226 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#226 -->
<template>
  <div ref="rootRef" class="ux u226-full" aria-hidden="true">
    <div class="u226-gd"></div>
    <div class="u226-gl"></div>
    <canvas ref="canvasRef" class="u226-cv"></canvas>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

interface GridBeam {
  v: boolean
  l: number
  p: number
  d: 1 | -1
  sp: number
  len: number
  c: string
}

const rootRef = ref<HTMLDivElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)

const CELL = 44
const COLORS = ['96,165,250', '243,206,122', '129,140,248']

let W = 1280
let H = 800
let beams: GridBeam[] = []
let acc = 0
let rafId = 0
let lastTs = 0
let visible = true
let resizeObs: ResizeObserver | null = null
let interObs: IntersectionObserver | null = null

function isReducedMotion(): boolean {
  return typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

function resizeCanvas() {
  const root = rootRef.value
  const cv = canvasRef.value
  if (!root || !cv) return
  const rect = root.getBoundingClientRect()
  W = Math.max(320, Math.round(rect.width))
  H = Math.max(320, Math.round(rect.height))
  const dpr = Math.min(2, window.devicePixelRatio || 1)
  cv.width = W * dpr
  cv.height = H * dpr
  const cx = cv.getContext('2d')
  cx?.setTransform(dpr, 0, 0, dpr, 0, 0)
}

function spawnBeam() {
  const v = Math.random() < 0.5
  const span = v ? W : H
  const maxIdx = Math.max(2, Math.floor(span / CELL) - 1)
  const line = (1 + Math.floor(Math.random() * maxIdx)) * CELL - 1
  const dir: 1 | -1 = Math.random() < 0.5 ? 1 : -1
  const travelSpan = v ? H : W
  beams.push({
    v,
    l: line,
    p: dir > 0 ? -90 : travelSpan + 90,
    d: dir,
    sp: 120 + Math.random() * 110,
    len: 70 + Math.random() * 65,
    c: COLORS[Math.floor(Math.random() * COLORS.length)]
  })
}

function draw() {
  const cv = canvasRef.value
  if (!cv) return
  const cx = cv.getContext('2d')
  if (!cx) return
  cx.clearRect(0, 0, W, H)
  beams.forEach((b) => {
    const x0 = b.v ? b.l : b.p - b.d * b.len
    const y0 = b.v ? b.p - b.d * b.len : b.l
    const x1 = b.v ? b.l : b.p
    const y1 = b.v ? b.p : b.l
    const g = cx.createLinearGradient(x0, y0, x1, y1)
    g.addColorStop(0, `rgba(${b.c},0)`)
    g.addColorStop(1, `rgba(${b.c},0.88)`)
    cx.strokeStyle = g
    cx.lineWidth = 1.6
    cx.beginPath()
    cx.moveTo(x0 + 0.5, y0 + 0.5)
    cx.lineTo(x1 + 0.5, y1 + 0.5)
    cx.stroke()

    cx.fillStyle = `rgba(${b.c},1)`
    cx.shadowColor = `rgba(${b.c},1)`
    cx.shadowBlur = 9
    cx.beginPath()
    cx.arc(x1 + 0.5, y1 + 0.5, 1.9, 0, Math.PI * 2)
    cx.fill()
    cx.shadowBlur = 0
  })
}

function frame(now: number) {
  rafId = 0
  if (!rootRef.value?.isConnected || !visible) return
  const dt = Math.min(0.05, Math.max(0, (now - lastTs) / 1000))
  lastTs = now
  acc += dt
  if (acc > 0.36 && beams.length < 12) {
    acc = 0
    spawnBeam()
  }
  beams.forEach((b) => {
    b.p += b.d * b.sp * dt
  })
  beams = beams.filter((b) => {
    const lim = (b.v ? H : W) + 95
    return b.d > 0 ? b.p < lim : b.p > -95
  })
  draw()
  rafId = requestAnimationFrame(frame)
}

function startLoop() {
  if (!rafId && visible && !isReducedMotion()) {
    lastTs = performance.now()
    rafId = requestAnimationFrame(frame)
  }
}

function onWindowPointerMove(e: PointerEvent) {
  const root = rootRef.value
  if (!root) return
  const r = root.getBoundingClientRect()
  root.style.setProperty('--mx', `${(e.clientX - r.left).toFixed(0)}px`)
  root.style.setProperty('--my', `${(e.clientY - r.top).toFixed(0)}px`)
}

function onWindowPointerLeave() {
  const root = rootRef.value
  if (!root) return
  root.style.setProperty('--mx', '-300px')
  root.style.setProperty('--my', '-300px')
}

onMounted(() => {
  resizeCanvas()
  for (let i = 0; i < 6; i++) {
    spawnBeam()
    const b = beams[i]
    b.p = (b.v ? H : W) * (0.15 + i * 0.14)
  }
  draw()
  startLoop()

  window.addEventListener('pointermove', onWindowPointerMove, { passive: true })
  document.addEventListener('mouseleave', onWindowPointerLeave)

  if (typeof ResizeObserver !== 'undefined' && rootRef.value) {
    resizeObs = new ResizeObserver(() => {
      resizeCanvas()
      draw()
    })
    resizeObs.observe(rootRef.value)
  }
  if (typeof IntersectionObserver !== 'undefined' && rootRef.value) {
    interObs = new IntersectionObserver((entries) => {
      visible = entries[0]?.isIntersecting ?? true
      startLoop()
    })
    interObs.observe(rootRef.value)
  }
})

onBeforeUnmount(() => {
  if (rafId) cancelAnimationFrame(rafId)
  window.removeEventListener('pointermove', onWindowPointerMove)
  document.removeEventListener('mouseleave', onWindowPointerLeave)
  resizeObs?.disconnect()
  interObs?.disconnect()
})
</script>

<style>
.u226-full {
  position: fixed;
  inset: 0;
  pointer-events: none;
  z-index: 0;
  overflow: hidden;
  --mx: -300px;
  --my: -300px;
}

.u226-full .u226-gd,
.u226-full .u226-gl {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.055) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.055) 1px, transparent 1px);
  background-size: 44px 44px;
  background-position: -1px -1px;
}

.u226-full .u226-gd {
  -webkit-mask-image: radial-gradient(85% 78% at 50% 48%, #000, transparent);
  mask-image: radial-gradient(85% 78% at 50% 48%, #000, transparent);
}

.u226-full .u226-gl {
  background-image:
    linear-gradient(rgba(125, 211, 252, 0.48) 1px, transparent 1px),
    linear-gradient(90deg, rgba(243, 206, 122, 0.42) 1px, transparent 1px);
  -webkit-mask-image: radial-gradient(170px 170px at var(--mx) var(--my), #000, transparent);
  mask-image: radial-gradient(170px 170px at var(--mx) var(--my), #000, transparent);
}

.u226-full .u226-cv {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}
</style>
