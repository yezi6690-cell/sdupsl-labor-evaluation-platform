<template>
  <div class="emblem-box" :class="{ 'is-unlocked': unlocked, 'is-locked': !unlocked }">
    <!-- 1. 卷宗匠心：皇家赤金十六芒太阳星 + 法治天平 -->
    <svg v-if="code === 'PRO_STORY_MASTER'" viewBox="0 0 80 80" class="emblem-svg">
      <defs>
        <linearGradient :id="`${uid}-g1`" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#fef08a" />
          <stop offset="50%" stop-color="#f59e0b" />
          <stop offset="100%" stop-color="#b45309" />
        </linearGradient>
        <radialGradient :id="`${uid}-c1`" cx="35%" cy="30%" r="70%">
          <stop offset="0%" stop-color="#be123c" />
          <stop offset="100%" stop-color="#4c0519" />
        </radialGradient>
      </defs>
      <polygon
        points="40,3 47,12 58,7 60,19 72,21 68,32 77,40 68,48 72,59 60,61 58,73 47,68 40,77 33,68 22,73 20,61 8,59 12,48 3,40 12,32 8,21 20,19 22,7 33,12"
        :fill="`url(#${uid}-g1)`"
      />
      <circle cx="40" cy="40" r="25" :fill="`url(#${uid}-c1)`" stroke="#fef08a" stroke-width="2" />
      <path d="M40 21v31M29 52h22M25 29h30" stroke="#fef08a" stroke-width="2.4" stroke-linecap="round" />
      <path d="M26 29l-5 11h10l-5-11zm28 0l-5 11h10l-5-11z" fill="#fbbf24" stroke="#fef9c3" stroke-width="1.3" stroke-linejoin="round" />
      <circle cx="40" cy="20" r="3" fill="#ffffff" />
    </svg>

    <!-- 2. 山政劳动楷模：宝蓝鎏金六角王冠盾 + 荣耀金杯 -->
    <svg v-else-if="code === 'EXCELLENCE_90'" viewBox="0 0 80 80" class="emblem-svg">
      <defs>
        <linearGradient :id="`${uid}-g2`" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#fde68a" />
          <stop offset="100%" stop-color="#d97706" />
        </linearGradient>
        <linearGradient :id="`${uid}-c2`" x1="0%" y1="0%" x2="0%" y2="100%">
          <stop offset="0%" stop-color="#2563eb" />
          <stop offset="100%" stop-color="#172554" />
        </linearGradient>
      </defs>
      <polygon
        points="40,5 70,21 70,59 40,75 10,59 10,21"
        :fill="`url(#${uid}-c2)`"
        :stroke="`url(#${uid}-g2)`"
        stroke-width="3.5"
      />
      <polygon points="31,18 36,12 40,17 44,12 49,18" fill="#facc15" />
      <path
        d="M28 24h24v9c0 7.2-5.2 12.5-12 12.5S28 40.2 28 33v-9z"
        :fill="`url(#${uid}-g2)`"
        stroke="#fef9c3"
        stroke-width="1.6"
      />
      <path
        d="M28 27h-5c0 5 2.5 8 6 8.5M52 27h5c0 5-2.5 8-6 8.5M40 45.5V55M31 55h18"
        fill="none"
        stroke="#fde68a"
        stroke-width="2.3"
        stroke-linecap="round"
      />
      <polygon points="40,28 42,32 46,32.5 43,35 44,39 40,37 36,39 37,35 34,32.5 38,32" fill="#ffffff" />
    </svg>

    <!-- 3. 三维全满贯：幻彩旋转水晶菱形 + 绿/金/蓝三原色交织环 -->
    <svg v-else-if="code === 'TRI_LABOR_COMPLETE'" viewBox="0 0 80 80" class="emblem-svg">
      <defs>
        <linearGradient :id="`${uid}-g3`" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#34d399" />
          <stop offset="50%" stop-color="#c084fc" />
          <stop offset="100%" stop-color="#38bdf8" />
        </linearGradient>
      </defs>
      <rect
        x="14"
        y="14"
        width="52"
        height="52"
        rx="11"
        transform="rotate(45 40 40)"
        fill="#15112b"
        :stroke="`url(#${uid}-g3)`"
        stroke-width="3.4"
      />
      <circle cx="40" cy="31" r="10.5" fill="rgba(52,211,153,0.2)" stroke="#34d399" stroke-width="2.8" />
      <circle cx="32" cy="45" r="10.5" fill="rgba(251,191,36,0.2)" stroke="#fbbf24" stroke-width="2.8" />
      <circle cx="48" cy="45" r="10.5" fill="rgba(56,189,248,0.2)" stroke="#38bdf8" stroke-width="2.8" />
      <circle cx="40" cy="40.5" r="3.5" fill="#ffffff" />
    </svg>

    <!-- 4. 千言笃行：青玉八瓣海棠花印 + 象牙书卷与珊瑚金羽笔 -->
    <svg v-else-if="code === 'WORDS_2500'" viewBox="0 0 80 80" class="emblem-svg">
      <defs>
        <radialGradient :id="`${uid}-c4`" cx="40%" cy="35%" r="65%">
          <stop offset="0%" stop-color="#0d9488" />
          <stop offset="100%" stop-color="#064e3b" />
        </radialGradient>
      </defs>
      <path
        d="M40,6 C47,6 50,11 56,11 C63,11 69,17 69,24 C69,30 74,33 74,40 C74,47 69,50 69,56 C69,63 63,69 56,69 C50,69 47,74 40,74 C33,74 30,69 24,69 C17,69 11,63 11,56 C11,50 6,47 6,40 C6,33 11,30 11,24 C11,17 17,11 24,11 C30,11 33,6 40,6 Z"
        :fill="`url(#${uid}-c4)`"
        stroke="#5eead4"
        stroke-width="2.8"
      />
      <path
        d="M22 51c5.5-3 11.5-3 18 0 6.5-3 12.5-3 18 0V34c-5.5-3-11.5-3-18 0-6.5-3-12.5-3-18 0v17z"
        fill="#fef3c7"
        stroke="#f59e0b"
        stroke-width="1.6"
        stroke-linejoin="round"
      />
      <path d="M40 34v17" stroke="#d97706" stroke-width="1.5" />
      <path d="M56 18c-9 1-16 8-18 19l-3 11 10-3.5c9-3 15-12 11-26.5z" fill="#fb923c" stroke="#fff7ed" stroke-width="1.3" />
      <path d="M35 49l17-24" stroke="#ffffff" stroke-width="1.6" stroke-linecap="round" />
    </svg>

    <!-- 5. 多元勋章家：紫晶骑士盾徽 + 底部双燕尾红绶带 + 三耀星 -->
    <svg v-else-if="code === 'VALUE_ADDED_3'" viewBox="0 0 80 80" class="emblem-svg">
      <defs>
        <linearGradient :id="`${uid}-c5`" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#9333ea" />
          <stop offset="100%" stop-color="#3b0764" />
        </linearGradient>
      </defs>
      <!-- 底部燕尾双飘带 -->
      <polygon points="26,56 20,76 28,71 34,76 35,58" fill="#e11d48" />
      <polygon points="54,56 60,76 52,71 46,76 45,58" fill="#e11d48" />
      <!-- 骑士尖盾 -->
      <path
        d="M40 6l26 9v20c0 15.5-11 26.5-26 32C25 61.5 14 50.5 14 35V15L40 6z"
        :fill="`url(#${uid}-c5)`"
        stroke="#e9d5ff"
        stroke-width="2.8"
        stroke-linejoin="round"
      />
      <polygon
        points="40,18 43.5,25.5 51.5,26.6 45.7,32.2 47.1,40.2 40,36.4 32.9,40.2 34.3,32.2 28.5,26.6 36.5,25.5"
        fill="#facc15"
        stroke="#fef9c3"
        stroke-width="1"
      />
      <circle cx="27" cy="45" r="4" fill="#38bdf8" stroke="#e0f2fe" stroke-width="1.2" />
      <circle cx="53" cy="45" r="4" fill="#f472b6" stroke="#fce7f3" stroke-width="1.2" />
    </svg>

    <!-- 6. 思辨发声者：烈焰珊瑚切角八边形 + 金色扩音号角与青色声波 -->
    <svg v-else-if="code === 'FEATURED_VOICE'" viewBox="0 0 80 80" class="emblem-svg">
      <defs>
        <linearGradient :id="`${uid}-c6`" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#e11d48" />
          <stop offset="100%" stop-color="#7c2d12" />
        </linearGradient>
      </defs>
      <polygon
        points="26,8 54,8 72,26 72,54 54,72 26,72 8,54 8,26"
        :fill="`url(#${uid}-c6)`"
        stroke="#fda4af"
        stroke-width="2.8"
      />
      <path
        d="M22 35h9l13-10v30l-13-10h-9V35z"
        fill="#fbbf24"
        stroke="#fef9c3"
        stroke-width="1.8"
        stroke-linejoin="round"
      />
      <path d="M26 45l2.5 8h5l-2-8" fill="#fb7185" />
      <path
        d="M50 32c3.2 2.4 4.8 5 4.8 8s-1.6 5.6-4.8 8M56 26.5c5.2 3.8 7.8 8.3 7.8 13.5s-2.6 9.7-7.8 13.5"
        fill="none"
        stroke="#38bdf8"
        stroke-width="2.8"
        stroke-linecap="round"
      />
    </svg>

    <!-- 7. 躬行先锋：极光森绿远征盾 + 雪顶双峰、朝阳与鲜红登峰旗 -->
    <svg v-else-if="code === 'EVENT_RUNNER'" viewBox="0 0 80 80" class="emblem-svg">
      <defs>
        <linearGradient :id="`${uid}-c7`" x1="0%" y1="0%" x2="0%" y2="100%">
          <stop offset="0%" stop-color="#0f172a" />
          <stop offset="100%" stop-color="#065f46" />
        </linearGradient>
      </defs>
      <polygon
        points="40,5 69,15 64,53 40,75 16,53 11,15"
        :fill="`url(#${uid}-c7)`"
        stroke="#4ade80"
        stroke-width="2.8"
        stroke-linejoin="round"
      />
      <circle cx="53" cy="25" r="5.5" fill="#facc15" />
      <!-- 双峰与雪顶 -->
      <polygon points="18,55 34,31 45,46 53,36 63,55" fill="#10b981" stroke="#a7f3d0" stroke-width="1.5" stroke-linejoin="round" />
      <polygon points="34,31 29,39 34,37 39,39" fill="#ffffff" />
      <!-- 鲜红登峰战旗 -->
      <path d="M34 31V15" stroke="#f8fafc" stroke-width="2.2" stroke-linecap="round" />
      <polygon points="34,15 50,20 34,25" fill="#ef4444" stroke="#fecaca" stroke-width="1" />
    </svg>

    <!-- 8. 知行导学：深海四极星盘罗盘 + 金流苏学士帽与冰蓝典籍 -->
    <svg v-else viewBox="0 0 80 80" class="emblem-svg">
      <defs>
        <radialGradient :id="`${uid}-c8`" cx="35%" cy="30%" r="70%">
          <stop offset="0%" stop-color="#1d4ed8" />
          <stop offset="100%" stop-color="#0c1938" />
        </radialGradient>
      </defs>
      <!-- 罗盘外突四极星针 -->
      <polygon points="40,2 45,13 35,13" fill="#facc15" />
      <polygon points="40,78 45,67 35,67" fill="#38bdf8" />
      <polygon points="2,40 13,45 13,35" fill="#38bdf8" />
      <polygon points="78,40 67,45 67,35" fill="#38bdf8" />
      <circle cx="40" cy="40" r="28" :fill="`url(#${uid}-c8)`" stroke="#60a5fa" stroke-width="2.8" />
      <!-- 学士帽与金色流苏 -->
      <polygon points="40,21 59,29.5 40,38 21,29.5" fill="#38bdf8" stroke="#e0f2fe" stroke-width="1.5" stroke-linejoin="round" />
      <path d="M29 34v10c0 3.8 5 6.8 11 6.8s11-3 11-6.8V34" fill="#1e3a8a" stroke="#bae6fd" stroke-width="1.8" />
      <path d="M56 30.5v14" stroke="#facc15" stroke-width="2.2" stroke-linecap="round" />
      <circle cx="56" cy="45.5" r="2.3" fill="#facc15" />
    </svg>

    <!-- 未解锁态右下角精致锁扣角标（完全保留原徽章彩色图案辨识度） -->
    <span v-if="!unlocked" class="lock-pill" title="待点亮">
      <svg viewBox="0 0 16 16">
        <path
          fill="currentColor"
          d="M11 6V4.5a3 3 0 00-6 0V6H4a1 1 0 00-1 1v6a1 1 0 001 1h8a1 1 0 001-1V7a1 1 0 00-1-1h-1zm-4-1.5a1.5 1.5 0 013 0V6H7V4.5z"
        />
      </svg>
    </span>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  code: string
  rarity: 'LEGENDARY' | 'EPIC' | 'RARE'
  unlocked: boolean
}>()

const uid = `medal-${Math.random().toString(36).slice(2, 9)}`
</script>

<style scoped>
.emblem-box {
  position: relative;
  width: 66px;
  height: 66px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.28s cubic-bezier(0.16, 1, 0.3, 1), filter 0.28s ease;
}

.emblem-svg {
  width: 100%;
  height: 100%;
  overflow: visible;
}

.emblem-box.is-unlocked {
  filter: drop-shadow(0 6px 16px rgba(250, 204, 21, 0.38));
}

.emblem-box.is-unlocked:hover {
  transform: scale(1.1) rotate(-3deg);
}

/* 未解锁态依然保留8枚徽章各自的鲜明宝石色彩与造型，仅略收亮度 */
.emblem-box.is-locked .emblem-svg {
  filter: saturate(0.85) brightness(0.92);
}

.emblem-box.is-locked:hover {
  transform: scale(1.06);
}

.lock-pill {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 21px;
  height: 21px;
  border-radius: 50%;
  background: #0f172a;
  border: 1.5px solid rgba(248, 250, 252, 0.45);
  color: #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 3px 8px rgba(0, 0, 0, 0.6);
}

.lock-pill svg {
  width: 11px;
  height: 11px;
}
</style>
