<!-- Lucian UX/UI Prompt #228 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#228 -->
<template>
  <div
    ref="rootRef"
    class="ux u228-grid-host"
    @pointermove="onPointerMove"
    @pointerleave="onPointerLeave"
  >
    <slot />
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

const rootRef = ref<HTMLDivElement | null>(null)
let pointer = { x: -800, y: -800 }
let glowAlpha = 0
let glowTarget = 0
let rafId = 0
let lastTs = 0

function isReducedMotion(): boolean {
  return typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

function applyCardCoordinates() {
  const root = rootRef.value
  if (!root) return
  const rb = root.getBoundingClientRect()
  const cards = root.querySelectorAll<HTMLElement>('.u228-c')
  cards.forEach((el) => {
    const r = el.getBoundingClientRect()
    const lx = pointer.x - (r.left - rb.left)
    const ly = pointer.y - (r.top - rb.top)
    el.style.setProperty('--cx', `${lx.toFixed(1)}px`)
    el.style.setProperty('--cy', `${ly.toFixed(1)}px`)
    el.style.setProperty('--o', glowAlpha.toFixed(3))
    const inner = el.querySelector<HTMLElement>('.u228-in')
    if (inner) {
      inner.style.setProperty('--cx', `${(lx - 1.5).toFixed(1)}px`)
      inner.style.setProperty('--cy', `${(ly - 1.5).toFixed(1)}px`)
      inner.style.setProperty('--o', glowAlpha.toFixed(3))
    }
  })
}

function frame(now: number) {
  rafId = 0
  if (!rootRef.value?.isConnected) return
  const dt = Math.min(0.05, Math.max(0, (now - lastTs) / 1000))
  lastTs = now
  const rm = isReducedMotion()
  glowAlpha += (glowTarget - glowAlpha) * (rm ? 1 : Math.min(1, dt * (glowTarget ? 8 : 2.5)))
  applyCardCoordinates()
  if (Math.abs(glowTarget - glowAlpha) > 0.005) {
    rafId = requestAnimationFrame(frame)
  }
}

function kick() {
  if (!rafId) {
    lastTs = performance.now()
    rafId = requestAnimationFrame(frame)
  }
}

function onPointerMove(e: PointerEvent) {
  const root = rootRef.value
  if (!root) return
  const b = root.getBoundingClientRect()
  pointer = { x: e.clientX - b.left, y: e.clientY - b.top }
  glowTarget = 1
  applyCardCoordinates()
  kick()
}

function onPointerLeave() {
  glowTarget = 0
  kick()
}

onMounted(() => {
  applyCardCoordinates()
})

onBeforeUnmount(() => {
  if (rafId) cancelAnimationFrame(rafId)
})
</script>

<style>
.u228-grid-host {
  position: relative;
}

.u228-grid-host .u228-c {
  position: relative;
  border-radius: 17px;
  padding: 1.5px;
  background:
    radial-gradient(
      220px circle at var(--cx, -500px) var(--cy, -500px),
      color-mix(in srgb, var(--ux-accent) calc(var(--o, 0) * 100%), transparent),
      color-mix(in srgb, var(--ux-accent-2) calc(var(--o, 0) * 52%), transparent) 42%,
      transparent 72%
    ),
    var(--ux-line);
  box-shadow: var(--glass-shadow);
  transition:
    transform 0.28s cubic-bezier(0.16, 1, 0.3, 1),
    box-shadow 0.28s ease;
}

.u228-grid-host .u228-c:hover {
  transform: translateY(-3px);
  box-shadow: var(--glass-shadow-hover);
}

.u228-grid-host .u228-in {
  position: relative;
  height: 100%;
  width: 100%;
  border-radius: 15.5px;
  background:
    radial-gradient(
      260px circle at var(--cx, -500px) var(--cy, -500px),
      color-mix(in srgb, var(--ux-accent) calc(var(--o, 0) * 14%), transparent),
      transparent 62%
    ),
    var(--ux-surface);
  overflow: hidden;
}
</style>
