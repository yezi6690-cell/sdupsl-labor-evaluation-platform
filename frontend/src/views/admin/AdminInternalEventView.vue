<template>
  <div class="admin-events-page">
    <div class="panel-card">
      <div class="filter-bar">
        <el-select
          v-model="query.semesterCode"
          placeholder="全部学期"
          clearable
          style="width: 170px"
          @change="reloadFirst"
        >
          <el-option
            v-for="s in semesters"
            :key="s.semesterCode"
            :label="s.semesterName"
            :value="s.semesterCode"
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
          placeholder="搜索活动标题/地点..."
          clearable
          style="width: 220px"
          @keyup.enter="reloadFirst"
          @clear="reloadFirst"
        />

        <div class="filter-right">
          <el-button @click="loadEvents">刷新</el-button>
          <el-button type="primary" @click="openEventDialog()">+ 发布校内实践活动</el-button>
        </div>
      </div>

      <!-- PC 表格视图 -->
      <el-table v-if="!isMobile" v-loading="loading" :data="events" stripe border>
        <el-table-column prop="title" label="活动名称" min-width="210" />
        <el-table-column label="劳动分类" width="105" align="center">
          <template #default="{ row }">
            <el-tag :type="laborTagType(row.laborType)" size="small">{{ row.laborTypeLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="报名人数 / 上限" width="140" align="center">
          <template #default="{ row }">
            <strong>{{ row.currentCount }}</strong> / {{ row.maxQuota === 0 ? '不限' : row.maxQuota }}
          </template>
        </el-table-column>
        <el-table-column label="开放范围" min-width="150">
          <template #default="{ row }">
            <span v-if="!row.scopeClassNames?.length" class="muted">全校开放</span>
            <span v-else>{{ row.scopeClassNames.join('、') }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="signupDeadline" label="报名截止时间" width="165" />
        <el-table-column label="状态" width="95" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : row.status === 0 ? 'info' : 'danger'" size="small">
              {{ row.status === 1 ? '已发布' : row.status === 0 ? '草稿' : '已下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="275" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="success" @click="openStatsDrawer(row)">统计与打包</el-button>
            <el-button link type="primary" @click="openEventDialog(row)">编辑</el-button>
            <el-button
              link
              type="warning"
              @click="toggleEventStatus(row, row.status === 1 ? 2 : 1)"
            >
              {{ row.status === 1 ? '下架' : '发布' }}
            </el-button>
            <el-button link type="danger" @click="handleDeleteEvent(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- H5 卡片视图 -->
      <div v-else class="h5-list">
        <div v-for="ev in events" :key="ev.id" class="h5-card">
          <div class="h5-top">
            <span class="h5-title">{{ ev.title }}</span>
            <el-tag :type="laborTagType(ev.laborType)" size="small">{{ ev.laborTypeLabel }}</el-tag>
          </div>
          <div class="h5-row">
            已报 {{ ev.currentCount }} / {{ ev.maxQuota === 0 ? '不限' : ev.maxQuota }} 人 · 截止 {{ ev.signupDeadline }}
          </div>
          <div class="h5-row">
            开放范围：{{ ev.scopeClassNames?.length ? ev.scopeClassNames.join('、') : '全校开放' }}
          </div>
          <div class="h5-btns">
            <el-button size="small" type="success" plain @click="openStatsDrawer(ev)">统计/ZIP打包</el-button>
            <el-button size="small" @click="openEventDialog(ev)">编辑</el-button>
            <el-button size="small" type="danger" plain @click="handleDeleteEvent(ev)">删除</el-button>
          </div>
        </div>
      </div>

      <div class="pager-wrap">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :small="isMobile"
          layout="total, prev, pager, next"
          @current-change="loadEvents"
        />
      </div>
    </div>

    <!-- 发布/编辑内部实践活动弹窗（内置可视化动态表单配置器） -->
    <el-dialog
      v-model="eventDialogVisible"
      :title="eventForm.id ? '编辑校内实践活动' : '发布校内实践活动'"
      :width="isMobile ? '96%' : '760px'"
      top="4vh"
    >
      <el-form label-position="top">
        <el-form-item label="活动标题" required>
          <el-input v-model="eventForm.title" placeholder="请输入实践活动名称" />
        </el-form-item>

        <div class="three-col">
          <el-form-item label="所属学期" required>
            <el-select v-model="eventForm.semesterCode" style="width: 100%">
              <el-option
                v-for="s in semesters"
                :key="s.semesterCode"
                :label="s.semesterName"
                :value="s.semesterCode"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="劳动分类" required>
            <el-select v-model="eventForm.laborType" style="width: 100%">
              <el-option label="日常劳动 (DAILY)" value="DAILY" />
              <el-option label="服务劳动 (SERVICE)" value="SERVICE" />
              <el-option label="专业劳动 (PRO)" value="PRO" />
            </el-select>
          </el-form-item>
          <el-form-item label="人数上限（0 表示不限）" required>
            <el-input-number v-model="eventForm.maxQuota" :min="0" :max="9999" style="width: 100%" />
          </el-form-item>
        </div>

        <div class="two-col">
          <el-form-item label="活动集合 / 开展地点" required>
            <el-input v-model="eventForm.location" placeholder="如 明德楼前广场 / 历下区社区" />
          </el-form-item>
          <el-form-item label="限定可报名班级（留空表示全校开放）">
            <el-select
              v-model="eventForm.scopeClassIds"
              multiple
              filterable
              clearable
              placeholder="留空 = 全校所有在校活跃班级"
              style="width: 100%"
            >
              <el-option
                v-for="c in allClasses"
                :key="c.id"
                :label="`${c.className} (${c.deptName})`"
                :value="c.id"
              />
            </el-select>
          </el-form-item>
        </div>

        <div class="three-col">
          <el-form-item label="活动开始时间" required>
            <el-date-picker
              v-model="eventForm.eventStartTime"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="活动结束时间" required>
            <el-date-picker
              v-model="eventForm.eventEndTime"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="报名截止时间" required>
            <el-date-picker
              v-model="eventForm.signupDeadline"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
            />
          </el-form-item>
        </div>

        <el-form-item label="活动详情与要求说明" required>
          <el-input v-model="eventForm.description" type="textarea" :rows="3" />
        </el-form-item>

        <!-- 可视化动态报名字段配置器 -->
        <div class="schema-builder">
          <div class="schema-head">
            <div>
              <strong>可视化动态扩展报名字段配置</strong>
              <span class="schema-hint">（学号/姓名/学院/班级/手机号系统已默认自动采集，此处配置额外字段）</span>
            </div>
            <el-button size="small" type="primary" plain @click="addSchemaField">
              + 添加扩展字段
            </el-button>
          </div>

          <div v-if="schemaRows.length === 0" class="schema-empty">
            未配置额外字段，学生仅需确认联系电话即可一键报名。
          </div>

          <div v-for="(row, idx) in schemaRows" :key="idx" class="schema-row">
            <el-input v-model="row.fieldKey" placeholder="英文键如 clothSize" style="width: 130px" />
            <el-input v-model="row.label" placeholder="显示名称如 服装尺码" style="width: 150px" />
            <el-select v-model="row.fieldType" style="width: 120px">
              <el-option label="单行文本" value="TEXT" />
              <el-option label="下拉单选" value="SELECT" />
              <el-option label="附件上传" value="FILE" />
            </el-select>
            <el-input
              v-if="row.fieldType === 'SELECT'"
              v-model="row.optionsText"
              placeholder="逗号分隔选项如 S,M,L,XL"
              style="flex: 1; min-width: 140px"
            />
            <span v-else class="opt-placeholder">—</span>
            <el-checkbox v-model="row.required">必填</el-checkbox>
            <el-button link type="danger" @click="schemaRows.splice(idx, 1)">删除</el-button>
          </div>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="eventDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingEvent" @click="saveEvent">保存并发布</el-button>
      </template>
    </el-dialog>

    <!-- 报名统计（ECharts 5 看板）与一键 ZIP 打包下载抽屉 -->
    <el-drawer
      v-model="statsDrawerVisible"
      :title="`报名统计与资料打包 — ${statsTargetEvent?.title || ''}`"
      :size="isMobile ? '98%' : '860px'"
    >
      <div v-loading="loadingStats" class="stats-drawer-body">
        <div class="stats-top-bar">
          <div class="kpi-chips">
            <div class="kpi-box">
              <span class="k-lbl">有效报名人数</span>
              <strong class="k-val">{{ statsData?.validSignupCount ?? 0 }}</strong>
            </div>
            <div class="kpi-box">
              <span class="k-lbl">剩余名额</span>
              <strong class="k-val">
                {{ statsData?.maxQuota === 0 ? '不限' : (statsData?.remainingQuota ?? 0) }}
              </strong>
            </div>
          </div>

          <el-button
            type="primary"
            :loading="exportingZip"
            @click="handleExportZip"
          >
            📦 一键打包下载报名资料 (.zip)
          </el-button>
        </div>

        <!-- ECharts 5 学院/班级报名分布图 -->
        <div class="chart-card">
          <div class="chart-head">
            <span>各学院 / 班级实时报名分布（ECharts 5）</span>
            <el-radio-group v-model="chartMode" size="small" @change="renderChart">
              <el-radio-button value="class">按行政班级</el-radio-button>
              <el-radio-button value="dept">按二级学院</el-radio-button>
            </el-radio-group>
          </div>
          <div ref="chartRef" class="echarts-canvas"></div>
        </div>

        <!-- 报名学生明细检索与驳回表 -->
        <div class="signup-filter-row">
          <el-select
            v-model="statsQuery.signupStatus"
            placeholder="全部报名状态"
            clearable
            style="width: 145px"
            @change="loadEventStats"
          >
            <el-option label="有效已报名" :value="1" />
            <el-option label="已取消" :value="2" />
            <el-option label="已驳回" :value="3" />
          </el-select>
          <el-input
            v-model="statsQuery.keyword"
            placeholder="搜索学号 / 姓名 / 手机号"
            clearable
            style="width: 210px"
            @keyup.enter="loadEventStats"
            @clear="loadEventStats"
          />
          <el-button @click="loadEventStats">筛选</el-button>
        </div>

        <el-table :data="statsData?.signups.records || []" size="small" border stripe>
          <el-table-column prop="username" label="学号" width="115" />
          <el-table-column prop="realName" label="姓名" width="90" />
          <el-table-column prop="className" label="行政班级" min-width="135" />
          <el-table-column prop="contactPhone" label="联系电话" width="115" />
          <el-table-column
            v-for="field in statsData?.event.extFormSchema || []"
            :key="field.fieldKey"
            :label="field.label"
            min-width="125"
          >
            <template #default="{ row }">
              <template v-if="field.fieldType === 'FILE'">
                <a
                  v-for="att in row.attachments.filter((a: any) => a.fieldKey === field.fieldKey)"
                  :key="att.url"
                  :href="att.url"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="att-link"
                >
                  📎 {{ att.originalName }}
                </a>
              </template>
              <span v-else>{{ row.extFormData?.[field.fieldKey] || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="95" align="center">
            <template #default="{ row }">
              <el-tag
                :type="row.signupStatus === 1 ? 'success' : row.signupStatus === 3 ? 'danger' : 'info'"
                size="small"
              >
                {{ row.signupStatus === 1 ? '已报名' : row.signupStatus === 2 ? '已取消' : '已驳回' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90" align="center" fixed="right">
            <template #default="{ row }">
              <el-button
                v-if="row.signupStatus === 1"
                link
                type="danger"
                size="small"
                @click="handleRejectSignup(row.id, row.realName)"
              >
                驳回
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { ElMessageBox } from 'element-plus'

echarts.use([BarChart, GridComponent, TooltipComponent, CanvasRenderer])
import { adminApi, internalEventApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import type {
  ClassItem,
  EventStatsData,
  ExtFormFieldItem,
  InternalEventItem,
  LaborType,
  SemesterItem
} from '@/types/api'
import { notifySuccess } from '@/utils/http'

const { isMobile } = useViewport()

const loading = ref(false)
const events = ref<InternalEventItem[]>([])
const total = ref(0)
const semesters = ref<SemesterItem[]>([])
const allClasses = ref<ClassItem[]>([])

const query = reactive({
  page: 1,
  size: 10,
  semesterCode: '',
  laborType: '',
  keyword: ''
})

// 活动发布/编辑弹窗
const eventDialogVisible = ref(false)
const savingEvent = ref(false)
const eventForm = reactive({
  id: 0,
  semesterCode: '',
  title: '',
  laborType: 'DAILY' as LaborType,
  description: '',
  location: '',
  eventStartTime: '',
  eventEndTime: '',
  signupDeadline: '',
  maxQuota: 30,
  scopeClassIds: [] as number[],
  status: 1
})

interface EditableSchemaRow {
  fieldKey: string
  label: string
  fieldType: 'TEXT' | 'SELECT' | 'FILE'
  required: boolean
  optionsText: string
}
const schemaRows = ref<EditableSchemaRow[]>([])

// 统计与 ZIP 打包抽屉
const statsDrawerVisible = ref(false)
const loadingStats = ref(false)
const exportingZip = ref(false)
const statsTargetEvent = ref<InternalEventItem | null>(null)
const statsData = ref<EventStatsData | null>(null)
const chartMode = ref<'class' | 'dept'>('class')
const chartRef = ref<HTMLElement | null>(null)
let chartInst: echarts.ECharts | null = null

const statsQuery = reactive({
  signupStatus: undefined as number | undefined,
  keyword: '',
  page: 1,
  size: 50
})

onMounted(async () => {
  const [semRes, clsRes] = await Promise.all([adminApi.listSemesters(), adminApi.listClasses()])
  semesters.value = semRes
  allClasses.value = clsRes
  await loadEvents()
})

onBeforeUnmount(() => {
  chartInst?.dispose()
})

function reloadFirst() {
  query.page = 1
  loadEvents()
}

async function loadEvents() {
  loading.value = true
  try {
    const res = await internalEventApi.pageAdminEvents({
      page: query.page,
      size: query.size,
      semesterCode: query.semesterCode || undefined,
      laborType: query.laborType || undefined,
      keyword: query.keyword || undefined
    })
    events.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function openEventDialog(row?: InternalEventItem) {
  const curSem = semesters.value.find((s) => s.isCurrent === 1)?.semesterCode || '2026-2027-1'
  eventForm.id = row?.id || 0
  eventForm.semesterCode = row?.semesterCode || curSem
  eventForm.title = row?.title || ''
  eventForm.laborType = row?.laborType || 'DAILY'
  eventForm.description = row?.description || ''
  eventForm.location = row?.location || ''
  eventForm.eventStartTime = row?.eventStartTime || '2027-03-20 09:00:00'
  eventForm.eventEndTime = row?.eventEndTime || '2027-03-20 12:00:00'
  eventForm.signupDeadline = row?.signupDeadline || '2027-03-18 23:59:59'
  eventForm.maxQuota = row?.maxQuota ?? 30
  eventForm.scopeClassIds = [...(row?.scopeClassIds || [])]
  eventForm.status = row?.status ?? 1

  schemaRows.value = (row?.extFormSchema || []).map((f) => ({
    fieldKey: f.fieldKey,
    label: f.label,
    fieldType: f.fieldType,
    required: Boolean(f.required),
    optionsText: (f.options || []).join(',')
  }))
  eventDialogVisible.value = true
}

function addSchemaField() {
  schemaRows.value.push({
    fieldKey: `field_${schemaRows.value.length + 1}`,
    label: '',
    fieldType: 'TEXT',
    required: false,
    optionsText: ''
  })
}

async function saveEvent() {
  savingEvent.value = true
  try {
    const extFormSchema: ExtFormFieldItem[] = schemaRows.value.map((r) => ({
      fieldKey: r.fieldKey.trim(),
      label: r.label.trim(),
      fieldType: r.fieldType,
      required: r.required,
      options:
        r.fieldType === 'SELECT'
          ? r.optionsText
              .split(/[,，]+/)
              .map((s) => s.trim())
              .filter(Boolean)
          : undefined
    }))
    const payload = { ...eventForm, extFormSchema }
    if (eventForm.id) {
      await internalEventApi.updateEvent(eventForm.id, payload)
    } else {
      await internalEventApi.createEvent(payload)
    }
    notifySuccess('校内实践活动已保存')
    eventDialogVisible.value = false
    await loadEvents()
  } finally {
    savingEvent.value = false
  }
}

async function toggleEventStatus(row: InternalEventItem, nextStatus: number) {
  await internalEventApi.updateEventStatus(row.id, nextStatus)
  notifySuccess(nextStatus === 1 ? '活动已上架发布' : '活动已关闭下架')
  loadEvents()
}

async function handleDeleteEvent(row: InternalEventItem) {
  await ElMessageBox.confirm(`确认删除活动【${row.title}】吗？`, '删除确认', { type: 'warning' })
  await internalEventApi.deleteEvent(row.id)
  notifySuccess('活动已删除')
  loadEvents()
}

async function openStatsDrawer(ev: InternalEventItem) {
  statsTargetEvent.value = ev
  statsQuery.signupStatus = undefined
  statsQuery.keyword = ''
  statsDrawerVisible.value = true
  await loadEventStats()
}

async function loadEventStats() {
  if (!statsTargetEvent.value) return
  loadingStats.value = true
  try {
    statsData.value = await internalEventApi.getEventStats(statsTargetEvent.value.id, {
      signupStatus: statsQuery.signupStatus,
      keyword: statsQuery.keyword || undefined,
      page: statsQuery.page,
      size: statsQuery.size
    })
    await nextTick()
    renderChart()
  } finally {
    loadingStats.value = false
  }
}

function renderChart() {
  if (!chartRef.value || !statsData.value) return
  if (!chartInst) {
    chartInst = echarts.init(chartRef.value)
  }
  const styles = getComputedStyle(document.documentElement)
  const barColor = styles.getPropertyValue('--aura-primary').trim() || '#2563eb'
  const axisColor = styles.getPropertyValue('--text-secondary').trim() || '#64748b'
  const splitColor = styles.getPropertyValue('--border-outer').trim() || 'rgba(148,163,184,0.2)'

  const list =
    chartMode.value === 'class'
      ? statsData.value.classDistribution
      : statsData.value.deptDistribution

  chartInst.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 48, right: 20, top: 24, bottom: 40 },
    xAxis: {
      type: 'category',
      data: list.length ? list.map((i) => i.name) : ['暂无有效报名'],
      axisLine: { lineStyle: { color: splitColor } },
      axisLabel: {
        interval: 0,
        rotate: list.length > 4 ? 18 : 0,
        fontSize: 11,
        color: axisColor
      }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { color: axisColor },
      splitLine: { lineStyle: { color: splitColor } }
    },
    series: [
      {
        name: '有效报名人数',
        type: 'bar',
        barMaxWidth: 36,
        itemStyle: { color: barColor, borderRadius: [6, 6, 0, 0] },
        data: list.length ? list.map((i) => i.count) : [0]
      }
    ]
  })
  chartInst.resize()
}

async function handleRejectSignup(signupId: number, realName: string) {
  if (!statsTargetEvent.value) return
  const { value } = await ElMessageBox.prompt(
    `请输入驳回学生【${realName}】报名的原因（驳回后将同步释放 1 个活动名额）：`,
    '驳回报名',
    { inputPlaceholder: '如：未按要求上传报名承诺书' }
  )
  await internalEventApi.rejectSignup(statsTargetEvent.value.id, signupId, value)
  notifySuccess('已驳回并释放名额')
  await loadEventStats()
  await loadEvents()
}

async function handleExportZip() {
  if (!statsTargetEvent.value) return
  exportingZip.value = true
  try {
    await internalEventApi.exportEventZip(statsTargetEvent.value.id, statsTargetEvent.value.title)
    notifySuccess('报名资料 ZIP 压缩包已开始下载')
  } finally {
    exportingZip.value = false
  }
}

function laborTagType(t: LaborType): 'success' | 'warning' | 'primary' {
  if (t === 'DAILY') return 'success'
  if (t === 'SERVICE') return 'warning'
  return 'primary'
}
</script>

<style scoped>
.panel-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 18px;
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.filter-right {
  margin-left: auto;
  display: flex;
  gap: 8px;
}

.muted {
  color: var(--text-muted);
  font-size: 12.5px;
}

.pager-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.three-col {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

@media (max-width: 640px) {
  .two-col,
  .three-col {
    grid-template-columns: 1fr;
  }
}

.schema-builder {
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 14px;
  background: var(--bg-subtle);
}

.schema-head {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.schema-hint {
  font-size: 11.5px;
  color: var(--text-muted);
  margin-left: 4px;
}

.schema-empty {
  font-size: 12.5px;
  color: var(--text-muted);
  text-align: center;
  padding: 10px 0;
}

.schema-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.opt-placeholder {
  flex: 1;
  color: var(--text-muted);
  text-align: center;
}

.stats-drawer-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.stats-top-bar {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.kpi-chips {
  display: flex;
  gap: 12px;
}

.kpi-box {
  background: var(--surface-tint);
  border: 1px solid var(--surface-tint-border);
  border-radius: 10px;
  padding: 8px 16px;
  display: flex;
  flex-direction: column;
}

.k-lbl {
  font-size: 11.5px;
  color: var(--aura-primary);
}

.k-val {
  font-size: 20px;
  color: var(--text-primary);
}

.chart-card {
  border: 1px solid var(--border-outer);
  border-radius: 12px;
  padding: 12px 14px;
  background: var(--bg-subtle) !important;
}

.chart-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13.5px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 8px;
}

.echarts-canvas {
  width: 100%;
  height: 220px;
}

.signup-filter-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.att-link {
  display: inline-block;
  color: var(--aura-primary);
  text-decoration: none;
  font-size: 12px;
  margin-right: 6px;
}

.h5-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.h5-card {
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 12px;
  background: var(--bg-subtle);
}

.h5-top {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.h5-title {
  font-weight: 700;
  font-size: 14.5px;
  color: var(--text-primary);
}

.h5-row {
  font-size: 12px;
  color: var(--text-secondary);
  margin-bottom: 4px;
}

.h5-btns {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}
</style>
