<!-- Lucian UX/UI Prompt #022 · MIT License (c) 2026 Seokwoooo · https://lucianlabs.dev/uxui-prompt/#022 -->
<template>
  <button
    ref="rootRef"
    class="ux u022-pill"
    :class="{ 'is-on': liked, 'is-pop': popping }"
    type="button"
    :aria-pressed="liked"
    :disabled="disabled"
    :aria-label="liked ? '取消点赞' : '点赞共鸣'"
    @click="handleToggle"
  >
    <span class="u022-stage" aria-hidden="true">
      <span class="u022-ring"></span>
      <span class="u022-dot" style="--a: 0deg; --c: #ff4d6d; --c2: #ffb26b"><i></i><i></i></span>
      <span class="u022-dot" style="--a: 51deg; --c: #8b6cff; --c2: #ff7a93"><i></i><i></i></span>
      <span class="u022-dot" style="--a: 103deg; --c: #ffb547; --c2: #22c3a6"><i></i><i></i></span>
      <span class="u022-dot" style="--a: 154deg; --c: #ff4d6d; --c2: #8b6cff"><i></i><i></i></span>
      <span class="u022-dot" style="--a: 206deg; --c: #22c3a6; --c2: #ffb547"><i></i><i></i></span>
      <span class="u022-dot" style="--a: 257deg; --c: #ff7a93; --c2: #3d8bff"><i></i><i></i></span>
      <span class="u022-dot" style="--a: 309deg; --c: #3d8bff; --c2: #ff4d6d"><i></i><i></i></span>
      <span class="u022-heart">
        <svg viewBox="0 0 52 52">
          <defs>
            <linearGradient :id="gradId" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stop-color="#FF7A93" />
              <stop offset="1" stop-color="#F0264D" />
            </linearGradient>
          </defs>
          <path
            class="u022-f"
            :style="{ fill: `url(#${gradId})` }"
            d="M26 45S5 33 5 18.5C5 11.6 10.4 7 16.4 7c4.3 0 7.6 2.3 9.6 5.6C28 9.3 31.3 7 35.6 7 41.6 7 47 11.6 47 18.5 47 33 26 45 26 45z"
          />
          <path
            class="u022-o"
            :style="{ stroke: liked ? 'transparent' : '' }"
            d="M26 45S5 33 5 18.5C5 11.6 10.4 7 16.4 7c4.3 0 7.6 2.3 9.6 5.6C28 9.3 31.3 7 35.6 7 41.6 7 47 11.6 47 18.5 47 33 26 45 26 45z"
          />
        </svg>
      </span>
    </span>
    <span class="u022-label">{{ liked ? '已赞' : '点赞' }}</span>
    <span ref="rollRef" class="u022-roll" aria-live="polite">
      <span>{{ count }}</span>
      <span></span>
    </span>
  </button>
</template>

<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'

const props = defineProps<{
  liked: boolean
  count: number
  disabled?: boolean
}>()

const emit = defineEmits<{
  (e: 'toggle'): void
}>()

const gradId = `u022-g-${Math.random().toString(36).slice(2, 7)}`
const rootRef = ref<HTMLButtonElement | null>(null)
const rollRef = ref<HTMLSpanElement | null>(null)
const popping = ref(false)
let slotIdx = 0
let popTimer: ReturnType<typeof setTimeout> | undefined

function isReducedMotion(): boolean {
  return typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

function rollTo(nextVal: number, goingUp: boolean) {
  const roll = rollRef.value
  if (!roll || roll.children.length < 2) return
  const cur = roll.children[slotIdx] as HTMLElement
  const nxt = roll.children[1 - slotIdx] as HTMLElement
  nxt.style.transition = 'none'
  nxt.textContent = String(nextVal)
  nxt.style.transform = `translateY(${goingUp ? 100 : -100}%)`
  nxt.style.opacity = '0'
  void nxt.offsetWidth
  nxt.style.transition = ''
  nxt.style.transform = 'none'
  nxt.style.opacity = '1'
  cur.style.transform = `translateY(${goingUp ? -100 : 100}%)`
  cur.style.opacity = '0'
  slotIdx = 1 - slotIdx
}

watch(
  () => props.count,
  (newVal, oldVal) => {
    if (newVal !== oldVal) {
      rollTo(newVal, newVal > (oldVal ?? 0))
    }
  }
)

function handleToggle() {
  if (props.disabled) return
  const willLike = !props.liked
  if (popTimer) clearTimeout(popTimer)
  popping.value = false
  if (willLike && !isReducedMotion()) {
    requestAnimationFrame(() => {
      popping.value = true
      popTimer = setTimeout(() => {
        popping.value = false
      }, 880)
    })
  }
  emit('toggle')
}

onBeforeUnmount(() => {
  if (popTimer) clearTimeout(popTimer)
})
</script>

<style>
.u022-pill {
  position: relative;
  height: 32px;
  padding: 0 12px 0 9px;
  border: 1px solid var(--ux-line);
  border-radius: 999px;
  background: var(--ux-surface-2);
  color: var(--ux-ink-2);
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  font-weight: 650;
  overflow: visible;
  transition:
    transform 0.4s var(--ux-spring),
    border-color 0.25s ease,
    background-color 0.25s ease,
    box-shadow 0.35s var(--ux-ease),
    color 0.2s ease;
}

.u022-pill:hover:not(:disabled) {
  transform: translateY(-1px);
  border-color: rgba(255, 77, 109, 0.45);
  color: var(--ux-ink);
}

.u022-pill:active:not(:disabled) {
  transform: scale(0.93);
}

.u022-pill:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.u022-pill.is-on {
  background: rgba(244, 63, 94, 0.12);
  border-color: rgba(244, 63, 94, 0.38);
  color: #f43f5e;
  box-shadow: 0 6px 18px -6px rgba(244, 63, 94, 0.45);
}

.u022-pill .u022-stage {
  position: relative;
  width: 20px;
  height: 20px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  overflow: visible;
}

.u022-pill .u022-heart {
  width: 17px;
  height: 17px;
  display: block;
}

.u022-pill .u022-heart svg {
  width: 100%;
  height: 100%;
  overflow: visible;
}

.u022-pill .u022-o {
  fill: none;
  stroke: currentColor;
  stroke-width: 3.4;
  stroke-linejoin: round;
}

.u022-pill .u022-f {
  transform-origin: 50% 55%;
  transform: scale(0);
  transition: transform 0.2s var(--ux-ease);
}

.u022-pill.is-on .u022-f {
  transform: scale(1);
}

.u022-pill.is-pop .u022-heart {
  animation: u022-beat 0.7s var(--ux-ease);
}

@keyframes u022-beat {
  0% {
    transform: scale(1);
  }
  18% {
    transform: scale(0.7);
  }
  48% {
    transform: scale(1.32);
  }
  70% {
    transform: scale(0.94);
  }
  100% {
    transform: scale(1);
  }
}

.u022-pill.is-pop .u022-f {
  animation: u022-fill 0.7s var(--ux-ease);
}

@keyframes u022-fill {
  0%,
  18% {
    transform: scale(0);
  }
  48% {
    transform: scale(1);
  }
}

.u022-pill .u022-ring {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 44px;
  height: 44px;
  margin: -22px;
  border-radius: 50%;
  border: 5px solid #ff7a93;
  transform: scale(0);
  opacity: 0;
  pointer-events: none;
}

.u022-pill.is-pop .u022-ring {
  animation: u022-ring 0.6s var(--ux-ease) 0.08s;
}

@keyframes u022-ring {
  0% {
    transform: scale(0.28);
    opacity: 1;
    border-width: 8px;
  }
  100% {
    transform: scale(1.1);
    opacity: 0;
    border-width: 0;
  }
}

.u022-pill .u022-dot {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 0;
  height: 0;
  pointer-events: none;
  transform: rotate(var(--a));
}

.u022-pill .u022-dot i {
  position: absolute;
  width: 4.5px;
  height: 4.5px;
  margin: -2.25px;
  border-radius: 50%;
  background: var(--c);
  opacity: 0;
}

.u022-pill .u022-dot i + i {
  width: 3px;
  height: 3px;
  margin: -1.5px;
  background: var(--c2);
}

.u022-pill.is-pop .u022-dot i {
  animation: u022-fly 0.68s var(--ux-ease) 0.14s;
}

.u022-pill.is-pop .u022-dot i + i {
  animation-name: u022-fly2;
}

@keyframes u022-fly {
  0% {
    opacity: 1;
    transform: translate(0, -14px) scale(1);
  }
  100% {
    opacity: 0;
    transform: translate(0, -30px) scale(0.2);
  }
}

@keyframes u022-fly2 {
  0% {
    opacity: 1;
    transform: translate(4px, -12px) scale(1);
  }
  100% {
    opacity: 0;
    transform: translate(8px, -26px) scale(0.2);
  }
}

.u022-pill .u022-roll {
  position: relative;
  display: inline-block;
  min-width: 10px;
  height: 18px;
  overflow: hidden;
  font-variant-numeric: tabular-nums;
}

.u022-pill .u022-roll span {
  display: block;
  line-height: 18px;
  transition:
    transform 0.48s var(--ux-spring),
    opacity 0.28s var(--ux-ease);
}

.u022-pill .u022-roll span + span {
  position: absolute;
  left: 0;
  top: 0;
}
</style>
