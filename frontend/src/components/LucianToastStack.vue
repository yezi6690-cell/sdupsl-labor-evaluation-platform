<!-- Lucian UX/UI Prompt #435 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#435 -->
<template>
  <div ref="rootRef" class="ux u435-host" aria-live="polite">
    <section
      ref="regionRef"
      class="u435-rg"
      :class="{ 'is-paused': paused }"
      aria-label="系统即时通知"
      @pointerenter="onEnter"
      @pointerleave="onLeave"
      @focusin="onFocusIn"
      @focusout="onFocusOut"
      @keydown="onKeydown"
    ></section>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

export interface LucianToastEventDetail {
  message: string
  tone?: 'success' | 'info' | 'warn'
}

interface ToastRecord {
  el: HTMLDivElement
  gone?: boolean
  tm?: ReturnType<typeof setTimeout>
  t0: number
  left: number
  dx?: number
  v?: number
}

const rootRef = ref<HTMLDivElement | null>(null)
const regionRef = ref<HTMLElement | null>(null)
const paused = ref(false)

const H = 56
const GAP = 8
const LIFE = 3800
const MAX = 3

const toasts: ToastRecord[] = []
let open = false
let leaveTimer: ReturnType<typeof setTimeout> | undefined

function isReducedMotion(): boolean {
  return typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

function layout() {
  const rg = regionRef.value
  if (!rg) return
  const live = toasts.filter((t) => !t.gone)
  const n = live.length
  rg.style.pointerEvents = n > 0 ? 'auto' : 'none'
  live.forEach((t, k) => {
    const i = n - 1 - k
    const y = open ? -i * (H + GAP) : -i * 11
    const s = open ? 1 : 1 - i * 0.055
    t.el.style.setProperty('--y', `${y}px`)
    t.el.style.setProperty('--s', s.toFixed(3))
    t.el.style.setProperty('--o', String(i < MAX ? 1 : 0))
    t.el.style.zIndex = String(20 - i)
    t.el.classList.toggle('is-back', !open && i > 0)
  })
  rg.style.height = n === 0 ? '0px' : `${open && n > 1 ? n * H + (n - 1) * GAP : H + 20}px`
}

function startTimer(t: ToastRecord) {
  if (t.tm) clearTimeout(t.tm)
  t.t0 = Date.now()
  if (!paused.value) {
    t.tm = setTimeout(() => {
      if (rootRef.value?.isConnected) dismiss(t)
    }, t.left)
  }
}

function initBar(t: ToastRecord, ms: number) {
  const pb = t.el.querySelector('.u435-pb')
  if (pb) {
    pb.innerHTML = `<i style="animation-duration:${ms}ms"></i>`
  }
  t.left = ms
  startTimer(t)
}

function dismiss(t: ToastRecord, dir = 0, quiet = false) {
  if (t.gone) return
  t.gone = true
  if (t.tm) clearTimeout(t.tm)
  const el = t.el
  el.style.pointerEvents = 'none'
  const cleanup = () => {
    el.remove()
    const idx = toasts.indexOf(t)
    if (idx >= 0) toasts.splice(idx, 1)
    layout()
  }
  layout()
  if (isReducedMotion() || !el.animate) {
    cleanup()
    return
  }
  const y = el.style.getPropertyValue('--y') || '0px'
  const s = Number(el.style.getPropertyValue('--s') || '1')
  if (dir !== 0) {
    const vel = Math.max(1.2, Math.abs(t.v || 0))
    const dist = 380
    const dur = Math.max(160, Math.min(320, dist / vel))
    el.classList.add('is-drag')
    el.animate(
      [
        { transform: `translate3d(${t.dx || 0}px,${y},0) scale(${s})`, opacity: 1 },
        { transform: `translate3d(${dir * dist}px,${y},0) scale(${s}) rotate(${dir * 6}deg)`, opacity: 0 }
      ],
      { duration: dur, easing: 'cubic-bezier(.2,.7,.3,1)', fill: 'forwards' }
    ).onfinish = cleanup
  } else {
    el.animate(
      [
        { opacity: quiet ? 0 : 1 },
        { transform: `translate3d(0,calc(${y} + 14px),0) scale(${(s * 0.94).toFixed(3)})`, opacity: 0 }
      ],
      { duration: 260, easing: 'cubic-bezier(.4,0,.6,1)', fill: 'forwards' }
    ).onfinish = cleanup
  }
}

function attachSwipe(t: ToastRecord) {
  const el = t.el
  let dragging = false
  let x0 = 0
  let trail: Array<[number, number]> = []

  el.addEventListener('pointerdown', (e: PointerEvent) => {
    if (e.button !== 0 || (e.target as HTMLElement | null)?.closest('button') || t.gone) return
    dragging = true
    x0 = e.clientX
    t.dx = 0
    t.v = 0
    trail = [[e.clientX, e.timeStamp]]
    el.classList.add('is-drag')
    try {
      el.setPointerCapture(e.pointerId)
    } catch {
      // ignore
    }
  })

  el.addEventListener('pointermove', (e: PointerEvent) => {
    if (!dragging) return
    t.dx = e.clientX - x0
    trail.push([e.clientX, e.timeStamp])
    if (trail.length > 5) trail.shift()
    el.style.setProperty('--x', `${t.dx.toFixed(1)}px`)
    el.style.opacity = String(Math.max(0.35, 1 - Math.abs(t.dx) / 320))
  })

  const endDrag = () => {
    if (!dragging) return
    dragging = false
    const a = trail[0]
    const b = trail[trail.length - 1]
    t.v = b && a && b[1] > a[1] ? (b[0] - a[0]) / (b[1] - a[1]) : 0
    el.style.opacity = ''
    if (Math.abs(t.dx || 0) > 80 || Math.abs(t.v) > 0.6) {
      const sign = (Math.abs(t.v) > 0.6 ? t.v : t.dx || 0) > 0 ? 1 : -1
      dismiss(t, sign)
      return
    }
    el.classList.remove('is-drag')
    el.style.setProperty('--x', '0px')
    t.dx = 0
  }

  el.addEventListener('pointerup', endDrag)
  el.addEventListener('pointercancel', endDrag)
}

function pushToast(message: string) {
  const rg = regionRef.value
  if (!rg) return
  const rm = isReducedMotion()
  const el = document.createElement('div')
  el.className = 'u435-t'
  el.setAttribute('role', 'status')
  el.innerHTML =
    '<span class="u435-ic" aria-hidden="true"><span class="ok"><svg viewBox="0 0 24 24"><path d="m6 12.5 4 4 8-9"/></svg></span></span>' +
    '<span class="u435-tx"><b></b></span>' +
    '<button type="button" class="u435-x" aria-label="关闭通知"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6 6 18"/></svg></button>' +
    '<span class="u435-pb" aria-hidden="true"></span>'

  const labelEl = el.querySelector('.u435-tx b')
  if (labelEl) labelEl.textContent = message

  const record: ToastRecord = { el, t0: Date.now(), left: LIFE }
  el.querySelector('.u435-x')?.addEventListener('click', () => dismiss(record))
  attachSwipe(record)
  toasts.push(record)

  if (!rm) {
    el.classList.add('is-in')
    el.style.setProperty('--y', '84px')
    el.style.setProperty('--s', '.9')
    el.style.setProperty('--o', '0')
    el.style.transition = 'none'
    rg.appendChild(el)
    void el.offsetWidth
    el.style.transition = ''
  } else {
    rg.appendChild(el)
  }

  initBar(record, LIFE)
  const live = toasts.filter((x) => !x.gone)
  if (live.length > MAX) dismiss(live[0], 0, true)
  layout()
}

function setOpen(v: boolean) {
  if (open === v) return
  open = v
  paused.value = v
  toasts.forEach((t) => {
    if (t.gone) return
    if (v) {
      if (t.tm) clearTimeout(t.tm)
      t.left = Math.max(500, t.left - (Date.now() - t.t0))
    } else {
      startTimer(t)
    }
  })
  layout()
}

function onEnter() {
  if (leaveTimer) clearTimeout(leaveTimer)
  setOpen(true)
}

function onLeave() {
  if (leaveTimer) clearTimeout(leaveTimer)
  leaveTimer = setTimeout(() => {
    if (!regionRef.value?.contains(document.activeElement)) {
      setOpen(false)
    }
  }, 120)
}

function onFocusIn() {
  setOpen(true)
}

function onFocusOut(ev: FocusEvent) {
  if (!regionRef.value?.contains(ev.relatedTarget as Node | null)) {
    setOpen(false)
  }
}

function onKeydown(ev: KeyboardEvent) {
  if (ev.key !== 'Escape') return
  const target = (ev.target as HTMLElement | null)?.closest('.u435-t')
  const found = toasts.find((x) => x.el === target)
  if (found && !found.gone) {
    ev.preventDefault()
    ev.stopPropagation()
    dismiss(found)
  }
}

function handleWindowToast(ev: Event) {
  const custom = ev as CustomEvent<LucianToastEventDetail>
  if (custom.detail?.message) {
    pushToast(custom.detail.message)
  }
}

onMounted(() => {
  window.addEventListener('sdupsl-lucian-toast', handleWindowToast)
})

onBeforeUnmount(() => {
  window.removeEventListener('sdupsl-lucian-toast', handleWindowToast)
  if (leaveTimer) clearTimeout(leaveTimer)
  toasts.forEach((t) => {
    if (t.tm) clearTimeout(t.tm)
  })
  toasts.length = 0
})
</script>

<style>
.u435-host {
  position: fixed;
  right: 22px;
  bottom: 22px;
  width: min(360px, calc(100vw - 32px));
  z-index: 4200;
  pointer-events: none;
}

.u435-host .u435-rg {
  position: relative;
  width: 100%;
  height: 0;
  pointer-events: none;
}

.u435-host .u435-t {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 56px;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 0 10px 0 15px;
  border-radius: 16px;
  background: var(--ux-surface);
  backdrop-filter: blur(22px) saturate(180%);
  -webkit-backdrop-filter: blur(22px) saturate(180%);
  box-shadow:
    0 0 0 1px var(--ux-line-2),
    0 16px 34px -12px var(--ux-shadow-strong),
    0 2px 6px -2px var(--ux-shadow);
  transform-origin: 50% 100%;
  transform: translate3d(var(--x, 0px), var(--y, 0px), 0) scale(var(--s, 1));
  opacity: var(--o, 1);
  transition:
    transform 0.62s cubic-bezier(0.3, 1.42, 0.52, 1),
    opacity 0.3s var(--ux-ease);
  touch-action: pan-y;
  user-select: none;
  -webkit-user-select: none;
  cursor: grab;
  pointer-events: auto;
}

.u435-host .u435-t.is-drag {
  transition: opacity 0.3s var(--ux-ease);
  cursor: grabbing;
}

.u435-host .u435-t > * {
  transition: opacity 0.25s var(--ux-ease);
}

.u435-host .u435-t.is-back > * {
  opacity: 0;
}

.u435-host .u435-ic {
  position: relative;
  flex: none;
  width: 24px;
  height: 24px;
}

.u435-host .u435-ic > span {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  display: grid;
  place-items: center;
  transition:
    opacity 0.25s var(--ux-ease),
    transform 0.45s cubic-bezier(0.34, 1.6, 0.5, 1);
}

.u435-host .u435-ic .ok {
  background: var(--ux-mint);
  color: #ffffff;
}

.u435-host .u435-ic svg {
  width: 13px;
  height: 13px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.u435-host .u435-ic .ok path {
  stroke-dasharray: 18;
  stroke-dashoffset: 18;
  animation: u435-draw 0.4s var(--ux-ease) 0.22s forwards;
}

.u435-host .u435-t.is-in .u435-ic .ok {
  animation: u435-pop 0.5s cubic-bezier(0.34, 1.7, 0.5, 1) 0.08s both;
}

@keyframes u435-draw {
  to {
    stroke-dashoffset: 0;
  }
}

@keyframes u435-pop {
  from {
    transform: scale(0.3);
  }
}

.u435-host .u435-tx {
  flex: 1;
  min-width: 0;
  display: grid;
}

.u435-host .u435-tx b {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ux-ink);
  letter-spacing: -0.01em;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.u435-host .u435-x {
  flex: none;
  width: 26px;
  height: 26px;
  padding: 0;
  border: 0;
  border-radius: 8px;
  display: grid;
  place-items: center;
  background: none;
  color: var(--ux-ink-3);
  transition: background-color 0.15s, color 0.15s;
}

.u435-host .u435-x:hover {
  background: var(--ux-surface-2);
  color: var(--ux-ink);
}

.u435-host .u435-x svg {
  width: 12px;
  height: 12px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2.4;
  stroke-linecap: round;
}

.u435-host .u435-pb {
  position: absolute;
  left: 16px;
  right: 16px;
  bottom: 0;
  height: 2.5px;
  border-radius: 2px;
  overflow: hidden;
}

.u435-host .u435-pb i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: var(--ux-accent);
  opacity: 0.82;
  transform-origin: 0 50%;
  animation: u435-pb linear forwards;
}

@keyframes u435-pb {
  from {
    transform: scaleX(1);
  }
  to {
    transform: scaleX(0);
  }
}

.u435-host .u435-rg.is-paused .u435-pb i {
  animation-play-state: paused;
}

@media (prefers-reduced-motion: reduce) {
  .u435-host .u435-pb {
    display: none;
  }
}
</style>
