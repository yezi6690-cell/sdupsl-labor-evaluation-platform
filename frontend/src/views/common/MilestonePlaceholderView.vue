<template>
  <div class="milestone-card">
    <div class="ms-header">
      <span class="ms-badge">系统规划模块</span>
      <span class="ms-cycle">{{ deliveryCycle }}</span>
    </div>

    <h2 class="ms-title">{{ moduleTitle }}</h2>
    <p class="ms-summary">{{ moduleSummary }}</p>

    <div v-if="featurePoints.length > 0" class="ms-checklist">
      <div class="check-heading">核心功能规划</div>
      <ul>
        <li v-for="(pt, idx) in featurePoints" :key="idx">{{ pt }}</li>
      </ul>
    </div>

    <div class="ms-foundation-tip">
      当前班级生命周期管理、毕业封存只读保护与全班评价档案批量导出能力已就绪，自动化归档巡检与到期清理运维看板将在本模块统一提供。
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

const moduleTitle = computed(() => (route.meta.title as string) || '归档运维中心')
const deliveryCycle = computed(() => (route.meta.cycle as string) || '下一阶段排期建设')
const moduleSummary = computed(
  () =>
    (route.meta.summary as string) ||
    '面向全校毕业班级的三年期封存档案巡检、存储容量监控与到期合规清理审计中心。'
)
const featurePoints = computed<string[]>(() => (route.meta.points as string[]) || [])
</script>

<style scoped>
.milestone-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-hairline);
  border-radius: 14px;
  padding: 32px 30px;
  max-width: 780px;
  margin: 12px auto;
}

.ms-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.ms-badge {
  background: var(--surface-tint);
  border: 1px solid var(--surface-tint-border);
  color: var(--aura-primary);
  font-size: 12px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 6px;
}

.ms-cycle {
  font-size: 12.5px;
  color: var(--text-muted);
}

.ms-title {
  margin: 0 0 10px;
  font-size: 20px;
  color: var(--text-primary);
}

.ms-summary {
  font-size: 14px;
  color: var(--text-secondary);
  line-height: 1.7;
  margin: 0 0 22px;
}

.ms-checklist {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 16px 20px;
  margin-bottom: 20px;
}

.check-heading {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 8px;
}

.ms-checklist ul {
  margin: 0;
  padding-left: 18px;
  color: var(--text-secondary);
  font-size: 13.5px;
  line-height: 1.85;
}

.ms-foundation-tip {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-left: 3px solid var(--aura-primary);
  padding: 12px 16px;
  border-radius: 8px;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.65;
}
</style>
