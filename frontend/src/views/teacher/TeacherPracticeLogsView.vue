<template>
  <div class="teacher-logs-page">
    <!-- 顶部学期、班级与分类筛选 -->
    <div class="filter-card">
      <el-select v-model="query.semesterCode" style="width: 215px" @change="onSemesterChange">
        <el-option
          v-for="s in semesters"
          :key="s.semesterCode"
          :label="`${s.semesterName}${s.isCurrent === 1 ? ' (当前)' : ''}`"
          :value="s.semesterCode"
        />
      </el-select>

      <el-select
        v-model="query.classId"
        placeholder="全部所教班级"
        clearable
        style="width: 195px"
        @change="reloadFirst"
      >
        <el-option
          v-for="c in overview?.classStats || []"
          :key="c.classId"
          :label="`${c.className} (${c.totalLogs}篇)`"
          :value="c.classId"
        />
      </el-select>

      <el-select
        v-model="query.laborType"
        placeholder="全部劳动分类"
        clearable
        style="width: 145px"
        @change="reloadFirst"
      >
        <el-option label="日常劳动" value="DAILY" />
        <el-option label="服务劳动" value="SERVICE" />
        <el-option label="专业劳动" value="PRO" />
      </el-select>

      <el-input
        v-model="query.keyword"
        placeholder="搜索学生姓名 / 学号 / 日志标题..."
        clearable
        style="width: 230px"
        @keyup.enter="reloadFirst"
        @clear="reloadFirst"
      />

      <el-button type="primary" @click="reloadFirst">查询</el-button>
    </div>

    <!-- 各所教班级平时记录参与率概览卡片 -->
    <div v-if="overview?.classStats?.length" class="class-stat-grid">
      <div
        v-for="stat in overview.classStats"
        :key="stat.classId"
        class="stat-box"
        :class="{ active: query.classId === stat.classId }"
        @click="selectStatClass(stat.classId)"
      >
        <div class="st-top">
          <span class="st-name">{{ stat.className }}</span>
          <el-tag size="small" type="primary">{{ stat.totalLogs }} 篇日志</el-tag>
        </div>
        <div class="st-nums">
          <span>已记录人数：<strong>{{ stat.participatedStudents }}</strong> / {{ stat.totalStudents }} 人</span>
          <span class="rate">{{ stat.participationRate }}%</span>
        </div>
        <el-progress
          :percentage="Math.min(100, Math.round(stat.participationRate))"
          :stroke-width="7"
          :show-text="false"
        />
      </div>
    </div>

    <!-- 班级学生平时图文动态列表 -->
    <div class="logs-panel" v-loading="loading">
      <div v-if="logs.length > 0" class="log-list">
        <article v-for="item in logs" :key="item.id" class="log-row-card">
          <div class="row-top">
            <div class="stu-chip">
              <strong>{{ item.studentName }}</strong>
              <span class="muted">({{ item.studentUsername }} · {{ item.className }})</span>
            </div>
            <div class="meta-right">
              <el-tag :type="laborTagType(item.laborType)" size="small" effect="dark">
                {{ item.laborTypeLabel }}
              </el-tag>
              <span class="muted">{{ item.occurDate }}</span>
              <span class="wc-tag">{{ item.wordCount }} 字 · {{ item.imageUrls.length }} 图</span>
            </div>
          </div>

          <h3 class="row-title">{{ item.title }}</h3>
          <p class="row-excerpt">{{ item.content }}</p>

          <div v-if="item.imageUrls.length > 0" class="thumb-strip">
            <img
              v-for="(img, idx) in item.imageUrls.slice(0, 6)"
              :key="img"
              :src="img"
              alt="实践照片"
              @click="openPreview(item.imageUrls, idx)"
            />
          </div>

          <div class="row-footer">
            <span class="muted">
              {{ item.stageUpdates?.length ? `含 ${item.stageUpdates.length} 条分阶段动态进展` : '单次图文记录' }}
            </span>
            <el-button size="small" type="primary" plain @click="openDetailDrawer(item.id)">
              查看完整详情与时间轴
            </el-button>
          </div>
        </article>
      </div>
      <el-empty v-else description="当前筛选条件下所教班级暂无平时实践日志" />

      <div class="pager-wrap">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :small="isMobile"
          layout="total, prev, pager, next"
          @current-change="loadTeacherLogs"
        />
      </div>
    </div>

    <!-- 学生实践日志详情与阶段时间轴审阅抽屉 -->
    <el-drawer
      v-model="detailVisible"
      title="学生平时图文实践详情审阅"
      :size="isMobile ? '96%' : '620px'"
    >
      <div v-if="activeDetail" v-loading="loadingDetail" class="detail-body">
        <div class="detail-header">
          <el-tag :type="laborTagType(activeDetail.laborType)" effect="dark">
            {{ activeDetail.laborTypeLabel }}
          </el-tag>
          <h3>{{ activeDetail.title }}</h3>
          <div class="detail-meta">
            <span>学生：{{ activeDetail.studentName }}（{{ activeDetail.studentUsername }}）</span>
            <span>班级：{{ activeDetail.className }}</span>
            <span>日期：{{ activeDetail.occurDate }}</span>
            <span>纯文字：{{ activeDetail.wordCount }} 字</span>
          </div>
        </div>

        <div class="detail-section">
          <div class="sec-lbl">实践正文汇总：</div>
          <div class="detail-content">{{ activeDetail.content }}</div>
        </div>

        <div v-if="activeDetail.imageUrls.length" class="detail-section">
          <div class="sec-lbl">汇总实拍照片（共 {{ activeDetail.imageUrls.length }} 张，点击查看大图）：</div>
          <div class="detail-photos">
            <img
              v-for="(u, idx) in activeDetail.imageUrls"
              :key="u"
              :src="u"
              alt="实践照片"
              @click="openPreview(activeDetail.imageUrls, idx)"
            />
          </div>
        </div>

        <div v-if="activeDetail.stageUpdates?.length" class="detail-section">
          <div class="sec-lbl">分阶段动态记录时间轴：</div>
          <div class="stage-timeline">
            <div v-for="st in activeDetail.stageUpdates" :key="st.stageId" class="stage-node">
              <div class="st-time">{{ st.createdAt }}</div>
              <div class="st-note">{{ st.note }}</div>
              <div v-if="st.images?.length" class="stage-imgs">
                <img
                  v-for="(su, sIdx) in st.images"
                  :key="su"
                  :src="su"
                  alt="阶段图"
                  @click="openPreview(st.images, sIdx)"
                />
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-drawer>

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
import { showImagePreview } from 'vant'
import { practiceLogApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import type { LaborType, PracticeLogItem, TeacherLogOverview } from '@/types/api'

const { isMobile } = useViewport()
const authStore = useAuthStore()

const loading = ref(false)
const overview = ref<TeacherLogOverview | null>(null)
const detailVisible = ref(false)
const loadingDetail = ref(false)
const activeDetail = ref<PracticeLogItem | null>(null)

const pcViewerVisible = ref(false)
const viewerUrls = ref<string[]>([])
const viewerIndex = ref(0)

const query = reactive({
  semesterCode: '',
  classId: undefined as number | undefined,
  laborType: '',
  keyword: '',
  page: 1,
  size: 10
})

const semesters = computed(() => authStore.profile?.allSemesters || [])
const logs = computed(() => overview.value?.logs.records || [])
const total = computed(() => overview.value?.logs.total || 0)

onMounted(async () => {
  query.semesterCode =
    authStore.currentSemester?.semesterCode || semesters.value[0]?.semesterCode || '2026-2027-1'
  await loadTeacherLogs()
})

function onSemesterChange() {
  query.classId = undefined
  reloadFirst()
}

function reloadFirst() {
  query.page = 1
  loadTeacherLogs()
}

function selectStatClass(classId: number) {
  query.classId = query.classId === classId ? undefined : classId
  reloadFirst()
}

async function loadTeacherLogs() {
  loading.value = true
  try {
    overview.value = await practiceLogApi.pageTeacherLogs({
      semesterCode: query.semesterCode,
      classId: query.classId,
      laborType: query.laborType || undefined,
      keyword: query.keyword || undefined,
      page: query.page,
      size: query.size
    })
  } finally {
    loading.value = false
  }
}

async function openDetailDrawer(logId: number) {
  detailVisible.value = true
  loadingDetail.value = true
  try {
    activeDetail.value = await practiceLogApi.getTeacherLogDetail(logId)
  } finally {
    loadingDetail.value = false
  }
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

function laborTagType(t: LaborType): 'success' | 'warning' | 'primary' {
  if (t === 'DAILY') return 'success'
  if (t === 'SERVICE') return 'warning'
  return 'primary'
}
</script>

<style scoped>
.teacher-logs-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.filter-card,
.logs-panel {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 16px 18px;
}

.filter-card {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.class-stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 12px;
}

.stat-box {
  background: var(--bg-surface);
  border: 1.5px solid var(--border-outer);
  border-radius: 14px;
  padding: 14px 16px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.stat-box:hover,
.stat-box.active {
  border-color: var(--aura-primary) !important;
  background: var(--surface-tint) !important;
}

.st-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.st-name {
  font-weight: 700;
  font-size: 15px;
  color: var(--text-primary);
}

.st-nums {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  color: var(--text-secondary);
  margin-bottom: 6px;
}

.st-nums .rate {
  font-weight: 700;
  color: var(--aura-primary);
}

.log-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.log-row-card {
  border: 1px solid var(--border-outer);
  border-radius: 14px;
  padding: 15px 16px;
  background: var(--surface-elevated) !important;
}

.row-top {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.stu-chip {
  font-size: 14px;
  color: var(--text-primary);
}

.meta-right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.muted {
  font-size: 12px;
  color: var(--text-muted);
  margin-left: 4px;
}

.wc-tag {
  font-size: 11.5px;
  background: var(--surface-tint);
  border: 1px solid var(--surface-tint-border);
  color: var(--aura-primary);
  padding: 2px 8px;
  border-radius: 999px;
  font-weight: 600;
}

.row-title {
  margin: 0 0 6px;
  font-size: 15.5px;
  color: var(--text-primary);
}

.row-excerpt {
  margin: 0 0 10px;
  font-size: 13.5px;
  color: var(--text-secondary);
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.thumb-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.thumb-strip img {
  width: 72px;
  height: 72px;
  object-fit: cover;
  border-radius: 6px;
  cursor: zoom-in;
}

.row-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 10px;
  border-top: 1px dashed var(--border-dashed);
}

.pager-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.detail-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.detail-header h3 {
  margin: 8px 0;
  font-size: 18px;
  color: var(--text-primary);
}

.detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 12.5px;
  color: var(--text-secondary);
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  padding: 8px 12px;
  border-radius: 8px;
}

.sec-lbl {
  font-size: 13px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 8px;
}

.detail-content {
  font-size: 14px;
  color: var(--text-secondary);
  line-height: 1.8;
  white-space: pre-wrap;
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  padding: 12px;
  border-radius: 8px;
}

.detail-photos {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(110px, 1fr));
  gap: 8px;
}

.detail-photos img {
  width: 100%;
  aspect-ratio: 1 / 1;
  object-fit: cover;
  border-radius: 8px;
  cursor: zoom-in;
}

.stage-timeline {
  border-left: 2px solid var(--aura-primary);
  padding-left: 12px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.st-time {
  font-size: 11.5px;
  color: var(--text-muted);
}

.st-note {
  font-size: 13.5px;
  color: var(--text-primary);
  margin-top: 3px;
}

.stage-imgs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 6px;
}

.stage-imgs img {
  width: 68px;
  height: 68px;
  object-fit: cover;
  border-radius: 6px;
  cursor: zoom-in;
}
</style>
