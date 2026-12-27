<template>
  <div class="logbook-page">
    <!-- 顶部学期与新建操作栏 -->
    <div class="header-card">
      <div class="header-left">
        <span class="lbl">实践学期：</span>
        <el-select v-model="selectedSemester" style="width: 220px" @change="loadLogs">
          <el-option
            v-for="s in semesters"
            :key="s.semesterCode"
            :label="`${s.semesterName}${s.isCurrent === 1 ? ' (当前)' : ''}`"
            :value="s.semesterCode"
          />
        </el-select>
      </div>
      <el-button type="primary" @click="openLogDrawer()">+ 新建平时实践记录</el-button>
    </div>

    <!-- 三维劳动统计卡（#228 跨卡片光标联动发光边框） + 《评价手册》达标参考线 -->
    <LucianGlowGrid class="stats-grid">
      <div
        v-for="cfg in laborTypeCards"
        :key="cfg.type"
        class="u228-c"
      >
        <div
          class="u228-in stat-card"
          :class="{ active: activeFilterType === cfg.type }"
          @click="toggleTypeFilter(cfg.type)"
        >
          <div class="stat-top">
            <span class="stat-title">{{ cfg.label }}</span>
            <el-tag :type="cfg.tagType" size="small">
              已记 {{ overview?.summaryByType?.[cfg.type]?.logCount ?? 0 }} 篇
            </el-tag>
          </div>
          <div class="stat-nums">
            <span>最高单篇字数：<strong>{{ overview?.summaryByType?.[cfg.type]?.maxWordCount ?? 0 }}</strong> 字</span>
            <span>累计照片：<strong>{{ overview?.summaryByType?.[cfg.type]?.totalImageCount ?? 0 }}</strong> 张</span>
          </div>
          <div class="stat-benchmark">手册达标参考线：{{ cfg.benchmark }}</div>
        </div>
      </div>
    </LucianGlowGrid>

    <!-- 时间轴卡片流 -->
    <div v-loading="loading" class="timeline-wrap">
      <div v-if="activeFilterType" class="filter-chip-row">
        <span>当前筛选：<strong>{{ laborLabel(activeFilterType) }}</strong></span>
        <el-button link type="primary" size="small" @click="toggleTypeFilter(activeFilterType)">
          查看全部分类
        </el-button>
      </div>

      <div v-if="logs.length > 0" class="log-cards">
        <article v-for="item in logs" :key="item.id" class="log-card">
          <div class="log-head">
            <div class="log-badges">
              <el-tag :type="laborTagType(item.laborType)" size="small" effect="dark">
                {{ item.laborTypeLabel }}
              </el-tag>
              <span class="occur-date tabular-nums">{{ item.occurDate }}</span>
              <span v-if="item.location" class="loc-tag">{{ item.location }}</span>
            </div>
            <div class="word-pill" :class="{ reached: isBenchmarkReached(item) }">
              纯文字 {{ item.wordCount }} 字 · {{ item.imageUrls.length }} 张实拍图
            </div>
          </div>

          <h3 class="log-title">{{ item.title }}</h3>
          <div v-if="item.linkedEventTitle" class="linked-event">
            关联校内活动：{{ item.linkedEventTitle }}
          </div>

          <p class="log-content">{{ item.content }}</p>

          <!-- 九宫格实拍缩略图 -->
          <div v-if="item.imageUrls.length > 0" class="photo-grid">
            <div
              v-for="(url, idx) in item.imageUrls"
              :key="url"
              class="photo-tile"
              @click="openPreview(item.imageUrls, idx)"
            >
              <img :src="url" :alt="item.title" />
            </div>
          </div>

          <!-- 分阶段动态折叠时间线 -->
          <div v-if="item.stageUpdates?.length" class="stages-box">
            <div class="stages-toggle" @click="toggleStages(item.id)">
              <span>
                阶段进展记录（{{ item.stageUpdates.length }} 条）
              </span>
              <span>{{ expandedStageIds.has(item.id) ? '收起' : '展开' }}</span>
            </div>
            <div v-if="expandedStageIds.has(item.id)" class="stage-timeline">
              <div v-for="st in item.stageUpdates" :key="st.stageId" class="stage-node">
                <div class="stage-time">{{ st.createdAt }}</div>
                <div class="stage-note">{{ st.note }}</div>
                <div v-if="st.images?.length" class="stage-imgs">
                  <img
                    v-for="(sImg, sIdx) in st.images"
                    :key="sImg"
                    :src="sImg"
                    alt="阶段实拍"
                    @click="openPreview(st.images, sIdx)"
                  />
                </div>
              </div>
            </div>
          </div>

          <div class="log-footer">
            <el-button size="small" type="success" plain @click="openStageDrawer(item)">
              + 追加阶段动态
            </el-button>
            <el-button size="small" @click="openLogDrawer(item)">编辑</el-button>
            <el-button size="small" type="danger" plain @click="handleDeleteLog(item)">删除</el-button>
          </div>
        </article>
      </div>

      <el-empty v-else description="本学期暂未记录平时图文实践日志，随时拍照记录劳动瞬间吧！" />
    </div>

    <!-- 新建/编辑实践日志抽屉（复用 M1 SmartImageUploader 组件） -->
    <el-drawer
      v-model="logDrawerVisible"
      :title="logForm.id ? '编辑平时图文实践记录' : '新建平时图文实践记录'"
      :size="isMobile ? '96%' : '620px'"
    >
      <el-form label-position="top">
        <div class="two-col">
          <el-form-item label="劳动分类" required>
            <el-select v-model="logForm.laborType" style="width: 100%">
              <el-option label="日常劳动 (建议≥200字)" value="DAILY" />
              <el-option label="服务劳动 (建议≥200字)" value="SERVICE" />
              <el-option label="专业劳动 / 实习故事 (建议≥1500字)" value="PRO" />
            </el-select>
          </el-form-item>
          <el-form-item label="实践日期" required>
            <el-date-picker
              v-model="logForm.occurDate"
              type="date"
              value-format="YYYY-MM-DD"
              style="width: 100%"
            />
          </el-form-item>
        </div>

        <el-form-item label="实践记录标题（专业劳动将作为实习故事初稿题目）" required>
          <el-input v-model="logForm.title" placeholder="请输入实践主题或自拟题目" />
        </el-form-item>

        <div class="two-col">
          <el-form-item label="实践地点">
            <el-input v-model="logForm.location" placeholder="如 明德楼 / 历下区法律援助中心" />
          </el-form-item>
          <el-form-item label="关联我报名的校内活动（可选）">
            <el-select v-model="logForm.linkedEventId" clearable placeholder="可不关联" style="width: 100%">
              <el-option
                v-for="s in mySignups"
                :key="s.eventId"
                :label="s.eventTitle"
                :value="s.eventId"
              />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item required>
          <template #label>
            <div class="content-label-row">
              <span>实践过程阐述与感悟</span>
              <span class="live-wc tabular-nums">字数：<strong>{{ livePureWordCount }}</strong></span>
            </div>
          </template>
          <el-input
            v-model="logForm.content"
            type="textarea"
            :rows="6"
            placeholder="记录本次劳动的具体内容、协作分工、收获体会..."
          />
        </el-form-item>

        <el-form-item label="现场佐证照片">
          <SmartImageUploader
            v-model="logForm.imageUrls"
            biz-type="practice_img"
            :max-count="9"
          />
        </el-form-item>
      </el-form>

      <div class="drawer-footer">
        <el-button @click="logDrawerVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingLog" @click="saveLog">保存实践记录</el-button>
      </div>
    </el-drawer>

    <!-- 追加阶段动态抽屉 -->
    <el-drawer
      v-model="stageDrawerVisible"
      :title="`追加阶段动态 — ${stageTargetLog?.title || ''}`"
      :size="isMobile ? '96%' : '560px'"
    >
      <el-form label-position="top">
        <el-form-item label="本阶段实践进展随笔" required>
          <el-input
            v-model="stageForm.note"
            type="textarea"
            :rows="4"
            placeholder="记录本周或本阶段的新进展、心得体会..."
          />
        </el-form-item>

        <el-form-item label="本阶段现场照片">
          <SmartImageUploader
            v-model="stageForm.images"
            biz-type="practice_img"
            :max-count="5"
          />
        </el-form-item>

        <el-form-item>
          <el-checkbox v-model="stageForm.appendToMainContent">
            同步追加至主实践正文并合并去重到主照片集（自动重算总字数）
          </el-checkbox>
        </el-form-item>
      </el-form>

      <div class="drawer-footer">
        <el-button @click="stageDrawerVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingStage" @click="submitStageAppend">
          发布本阶段动态
        </el-button>
      </div>
    </el-drawer>

    <!-- PC 端大图查看器 -->
    <el-image-viewer
      v-if="pcViewerVisible"
      :url-list="viewerUrls"
      :initial-index="viewerIndex"
      @close="pcViewerVisible = false"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { showImagePreview } from 'vant'
import { internalEventApi, practiceLogApi } from '@/api/sdupslApi'
import SmartImageUploader from '@/components/SmartImageUploader.vue'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import type {
  LaborType,
  PracticeLogItem,
  StudentLogOverview,
  StudentSignupRecord
} from '@/types/api'
import { notifySuccess } from '@/utils/http'
import LucianGlowGrid from '@/components/LucianGlowGrid.vue'

const { isMobile } = useViewport()
const authStore = useAuthStore()
const route = useRoute()
const router = useRouter()

const selectedSemester = ref('')
const activeFilterType = ref<LaborType | ''>('')
const loading = ref(false)
const overview = ref<StudentLogOverview | null>(null)
const mySignups = ref<StudentSignupRecord[]>([])
const expandedStageIds = ref<Set<number>>(new Set())

const logDrawerVisible = ref(false)
const savingLog = ref(false)
const logForm = reactive({
  id: 0,
  laborType: 'DAILY' as LaborType,
  title: '',
  content: '',
  occurDate: new Date().toISOString().slice(0, 10),
  location: '',
  linkedEventId: undefined as number | undefined,
  imageUrls: [] as string[]
})

const stageDrawerVisible = ref(false)
const savingStage = ref(false)
const stageTargetLog = ref<PracticeLogItem | null>(null)
const stageForm = reactive({
  note: '',
  images: [] as string[],
  appendToMainContent: true
})

const pcViewerVisible = ref(false)
const viewerUrls = ref<string[]>([])
const viewerIndex = ref(0)

const semesters = computed(() => authStore.profile?.allSemesters || [])
const logs = computed(() => overview.value?.logs || [])
const livePureWordCount = computed(() => (logForm.content || '').replace(/\s+/g, '').length)

const laborTypeCards: Array<{
  type: LaborType
  label: string
  tagType: 'success' | 'warning' | 'primary'
  benchmark: string
}> = [
  { type: 'DAILY', label: '日常劳动', tagType: 'success', benchmark: '≥ 200字 + 1~5张实拍图' },
  { type: 'SERVICE', label: '服务劳动', tagType: 'warning', benchmark: '≥ 200字 + 1~5张实拍图' },
  { type: 'PRO', label: '专业劳动（实习故事）', tagType: 'primary', benchmark: '≥ 1500字 + 1~5张实拍图' }
]

onMounted(async () => {
  selectedSemester.value =
    authStore.currentSemester?.semesterCode || semesters.value[0]?.semesterCode || '2026-2027-1'
  await Promise.all([loadLogs(), loadMySignups()])

  // 支持从【我的报名】携带活动信息一键跳转并预填新建表单
  if (route.query.create === '1') {
    openLogDrawer()
    if (route.query.eventId) {
      logForm.linkedEventId = Number(route.query.eventId)
    }
    if (typeof route.query.title === 'string') {
      logForm.title = `${route.query.title} — 实践体会记录`
    }
    if (
      route.query.laborType === 'DAILY' ||
      route.query.laborType === 'SERVICE' ||
      route.query.laborType === 'PRO'
    ) {
      logForm.laborType = route.query.laborType
    }
    if (typeof route.query.location === 'string') {
      logForm.location = route.query.location
    }
    router.replace({ path: route.path })
  }
})

async function loadLogs() {
  loading.value = true
  try {
    overview.value = await practiceLogApi.listStudentLogs({
      semesterCode: selectedSemester.value,
      laborType: activeFilterType.value || undefined
    })
  } finally {
    loading.value = false
  }
}

async function loadMySignups() {
  try {
    const all = await internalEventApi.listMySignups()
    mySignups.value = all.filter((s) => s.signupStatus === 1)
  } catch {
    mySignups.value = []
  }
}

function toggleTypeFilter(t: LaborType) {
  activeFilterType.value = activeFilterType.value === t ? '' : t
  loadLogs()
}

function toggleStages(id: number) {
  const next = new Set(expandedStageIds.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  expandedStageIds.value = next
}

function openLogDrawer(item?: PracticeLogItem) {
  logForm.id = item?.id || 0
  logForm.laborType = item?.laborType || 'DAILY'
  logForm.title = item?.title || ''
  logForm.content = item?.content || ''
  logForm.occurDate = item?.occurDate || new Date().toISOString().slice(0, 10)
  logForm.location = item?.location || ''
  logForm.linkedEventId = item?.linkedEventId ?? undefined
  logForm.imageUrls = [...(item?.imageUrls || [])]
  logDrawerVisible.value = true
}

async function saveLog() {
  savingLog.value = true
  try {
    const payload = {
      semesterCode: selectedSemester.value,
      linkedEventId: logForm.linkedEventId || null,
      laborType: logForm.laborType,
      title: logForm.title,
      content: logForm.content,
      occurDate: logForm.occurDate,
      location: logForm.location || null,
      imageUrls: logForm.imageUrls
    }
    if (logForm.id) {
      await practiceLogApi.updateLog(logForm.id, payload)
      notifySuccess('实践记录已更新')
    } else {
      await practiceLogApi.createLog(payload)
      notifySuccess('新的图文实践记录已保存')
    }
    logDrawerVisible.value = false
    await loadLogs()
  } finally {
    savingLog.value = false
  }
}

function openStageDrawer(item: PracticeLogItem) {
  stageTargetLog.value = item
  stageForm.note = ''
  stageForm.images = []
  stageForm.appendToMainContent = true
  stageDrawerVisible.value = true
}

async function submitStageAppend() {
  if (!stageTargetLog.value) return
  savingStage.value = true
  try {
    await practiceLogApi.appendStage(stageTargetLog.value.id, {
      note: stageForm.note,
      images: stageForm.images,
      appendToMainContent: stageForm.appendToMainContent
    })
    notifySuccess('阶段图文动态已追加')
    stageDrawerVisible.value = false
    expandedStageIds.value.add(stageTargetLog.value.id)
    await loadLogs()
  } finally {
    savingStage.value = false
  }
}

async function handleDeleteLog(item: PracticeLogItem) {
  await ElMessageBox.confirm(`确认删除实践记录【${item.title}】吗？`, '删除确认', {
    type: 'warning'
  })
  await practiceLogApi.deleteLog(item.id)
  notifySuccess('实践记录已删除')
  await loadLogs()
}

function openPreview(urls: string[], index: number) {
  if (!urls.length) return
  if (isMobile.value) {
    showImagePreview({ images: urls, startPosition: index })
  } else {
    viewerUrls.value = urls
    viewerIndex.value = index
    pcViewerVisible.value = true
  }
}

function isBenchmarkReached(item: PracticeLogItem) {
  const minWords = item.laborType === 'PRO' ? 1500 : 200
  return item.wordCount >= minWords && item.imageUrls.length >= 1
}

function laborTagType(t: LaborType): 'success' | 'warning' | 'primary' {
  if (t === 'DAILY') return 'success'
  if (t === 'SERVICE') return 'warning'
  return 'primary'
}

function laborLabel(t: LaborType) {
  if (t === 'DAILY') return '日常劳动'
  if (t === 'SERVICE') return '服务劳动'
  return '专业劳动'
}
</script>

<style scoped>
.logbook-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 14px 18px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-left .lbl {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-primary);
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}

.stat-card {
  height: 100%;
  border-radius: 15.5px;
  padding: 15px 16px;
  cursor: pointer;
  transition: background-color 0.18s ease;
}

.stat-card:hover,
.stat-card.active {
  border-color: var(--aura-primary) !important;
  background: var(--surface-tint) !important;
}

.stat-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.stat-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
}

.stat-nums {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  color: var(--text-muted);
  margin-bottom: 8px;
}

.stat-nums strong {
  color: var(--text-primary);
}

.stat-benchmark {
  font-size: 11.5px;
  color: var(--aura-primary);
  background: var(--surface-tint);
  border: 1px solid var(--surface-tint-border);
  padding: 4px 10px;
  border-radius: 8px;
  font-weight: 500;
}

.timeline-wrap {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 18px;
}

.filter-chip-row {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 12px;
}

.log-cards {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.log-card {
  border: 1px solid var(--border-outer);
  border-radius: 14px;
  padding: 16px 18px;
  background: var(--surface-elevated) !important;
}

.log-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
}

.log-badges {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.occur-date,
.loc-tag {
  font-size: 12.5px;
  color: var(--text-muted);
}

.word-pill {
  font-size: 12px;
  font-weight: 600;
  padding: 3px 11px;
  border-radius: 999px;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  color: var(--text-secondary);
}

.word-pill.reached {
  background: var(--status-ok-bg);
  border-color: var(--status-ok-border);
  color: var(--status-ok-text);
}

.log-title {
  margin: 0 0 6px;
  font-size: 16.5px;
  color: var(--text-primary);
}

.linked-event {
  font-size: 12px;
  color: var(--aura-primary);
  margin-bottom: 8px;
  font-weight: 500;
}

.log-content {
  margin: 0 0 12px;
  font-size: 14px;
  color: var(--text-secondary);
  line-height: 1.75;
  white-space: pre-wrap;
}

.photo-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(96px, 1fr));
  gap: 8px;
  margin-bottom: 12px;
}

.photo-tile {
  aspect-ratio: 1 / 1;
  border-radius: 8px;
  overflow: hidden;
  cursor: zoom-in;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
}

.photo-tile img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.stages-box {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 10px 12px;
  margin-bottom: 12px;
}

.stages-toggle {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--aura-primary);
  cursor: pointer;
}

.stage-timeline {
  margin-top: 10px;
  border-left: 2px solid var(--aura-primary);
  padding-left: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.stage-time {
  font-size: 11.5px;
  color: var(--text-muted);
}

.stage-note {
  font-size: 13px;
  color: var(--text-primary);
  margin-top: 2px;
  line-height: 1.6;
}

.stage-imgs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 6px;
}

.stage-imgs img {
  width: 64px;
  height: 64px;
  object-fit: cover;
  border-radius: 6px;
  cursor: zoom-in;
}

.log-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding-top: 10px;
  border-top: 1px dashed var(--border-dashed);
}

.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

@media (max-width: 600px) {
  .two-col {
    grid-template-columns: 1fr;
  }
}

.content-label-row {
  display: flex;
  justify-content: space-between;
  width: 100%;
}

.live-wc {
  font-size: 12px;
  color: var(--aura-primary);
}

.drawer-footer {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
