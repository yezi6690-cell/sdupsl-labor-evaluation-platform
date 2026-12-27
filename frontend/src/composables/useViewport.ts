import { computed, onMounted, onUnmounted, ref } from 'vue'

const MOBILE_BREAKPOINT = 768
const sharedWidth = ref<number>(typeof window !== 'undefined' ? window.innerWidth : 1280)
let activeListeners = 0

function syncViewportWidth() {
  if (typeof window !== 'undefined') {
    sharedWidth.value = window.innerWidth
  }
}

export function useViewport() {
  onMounted(() => {
    syncViewportWidth()
    if (activeListeners === 0 && typeof window !== 'undefined') {
      window.addEventListener('resize', syncViewportWidth, { passive: true })
    }
    activeListeners++
  })

  onUnmounted(() => {
    activeListeners = Math.max(0, activeListeners - 1)
    if (activeListeners === 0 && typeof window !== 'undefined') {
      window.removeEventListener('resize', syncViewportWidth)
    }
  })

  const isMobile = computed(() => sharedWidth.value < MOBILE_BREAKPOINT)
  const isDesktop = computed(() => sharedWidth.value >= MOBILE_BREAKPOINT)

  return {
    viewportWidth: sharedWidth,
    isMobile,
    isDesktop,
    breakpoint: MOBILE_BREAKPOINT
  }
}
