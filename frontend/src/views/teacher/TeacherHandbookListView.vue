<template>
  <div class="teacher-handbook-page">
    <!-- 顶部筛选与全班打包操作栏 -->
    <div class="filter-card">
      <div class="filter-left">
        <el-select v-model="query.semesterCode" style="width: 210px" @change="onSemesterChange">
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
            v-for="c in myClasses"
            :key="c.classId"
            :label="`${c.className} (${c.studentCount}人)`"
            :value="c.classId"
          />
        </el-select>

        <el-select
          v-model="query.submitStatus"
          placeholder="全部提交状态"
          clearable
          style="width: 135px"
          @change="reloadFirst"
        >
          <el-option label="未开始" :value="-1" />
          <el-option label="草稿中" :value="0" />
          <el-option label="待批阅" :value="1" />
          <el-option label="退回修改" :value="2" />
          <el-option label="已评分" :value="3" />
          <el-option label="毕业封存" :value="4" />
        </el-select>

        <el-input
          v-model="query.keyword"
          placeholder="搜索学号或姓名..."
          clearable
          style="width: 185px"
          @keyup.enter="reloadFirst"
          @clear="reloadFirst"
        />

        <el-button type="primary" @click="reloadFirst">查询</el-button>
      </div>

      <div class="filter-right">
        <el-button
          type="primary"
          plain
          :loading="batchExporting"
          @click="handleBatchExportZipClick"
        >
          批量导出全班归档包 (.zip)
        </el-button>
      </div>
    </div>

    <!-- 班级手册状态分布统计卡（#228 跨卡片光标联动发光边框） -->
    <LucianGlowGrid class="kpi-grid">
      <div class="u228-c">
        <div class="u228-in kpi-card">
          <span class="k-lbl">所辖学生总数</span>
          <strong class="k-val">{{ summary.total ?? 0 }}</strong>
        </div>
      </div>
      <div class="u228-c">
        <div class="u228-in kpi-card gray">
          <span class="k-lbl">未开始</span>
          <strong class="k-val">{{ summary.notStarted ?? 0 }}</strong>
        </div>
      </div>
      <div class="u228-c">
        <div class="u228-in kpi-card blue">
          <span class="k-lbl">草稿中</span>
          <strong class="k-val">{{ summary.draft ?? 0 }}</strong>
        </div>
      </div>
      <div class="u228-c">
        <div class="u228-in kpi-card amber">
          <span class="k-lbl">待批阅</span>
          <strong class="k-val">{{ summary.pendingReview ?? 0 }}</strong>
        </div>
      </div>
      <div class="u228-c">
        <div class="u228-in kpi-card rose">
          <span class="k-lbl">退回修改</span>
          <strong class="k-val">{{ summary.returned ?? 0 }}</strong>
        </div>
      </div>
      <div class="u228-c">
        <div class="u228-in kpi-card green">
          <span class="k-lbl">已评分</span>
          <strong class="k-val">{{ summary.graded ?? 0 }}</strong>
        </div>
      </div>
    </LucianGlowGrid>

    <!-- 学生手册进度与评分列表 -->
    <div class="panel-card" v-loading="loading">
      <el-table v-if="!isMobile" :data="rows" stripe border>
        <el-table-column prop="username" label="学号" width="125" />
        <el-table-column prop="realName" label="姓名" width="95" />
        <el-table-column prop="className" label="行政班级" min-width="140" />
        <el-table-column label="状态" width="96" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.submitStatus)" size="small">
              {{ row.submitStatusLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="总评得分" width="102" align="center">
          <template #default="{ row }">
            <span v-if="row.scoreTotal != null" class="score-pill">{{ Number(row.scoreTotal).toFixed(1) }} 分</span>
            <span v-else class="muted">未评分</span>
          </template>
        </el-table-column>
        <el-table-column label="四板块字数与增值项概览" min-width="245">
          <template #default="{ row }">
            <div v-if="row.handbookId" class="wc-chips">
              <span :class="{ ok: row.theoryWordCount >= 200 }">理论 {{ row.theoryWordCount }}字</span>
              <span :class="{ ok: row.dailyWordCount >= 200 }">日常 {{ row.dailyWordCount }}字</span>
              <span :class="{ ok: row.serviceWordCount >= 200 }">服务 {{ row.serviceWordCount }}字</span>
              <span :class="{ ok: row.proWordCount >= 1500 }">专业 {{ row.proWordCount }}字</span>
              <span>增值 {{ row.valueAddedCount }}项</span>
            </div>
            <span v-else class="muted">学生尚未创建本学期手册</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="215" align="center" fixed="right">
          <template #default="{ row }">
            <template v-if="row.handbookId">
              <el-button
                link
                :type="row.submitStatus === 1 ? 'warning' : 'primary'"
                @click="openSplitGradingDrawer(row.handbookId)"
              >
                {{ row.submitStatus === 1 ? '批阅评分' : row.submitStatus === 3 ? '修改评分' : '查看详情' }}
              </el-button>
              <el-button
                link
                type="success"
                :loading="downloadingId === row.handbookId"
                @click="downloadStudentDocx(row)"
              >
                下载 Word
              </el-button>
            </template>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- H5 移动端卡片流 -->
      <div v-else class="h5-list">
        <div v-for="r in rows" :key="r.studentId" class="h5-card">
          <div class="h5-top">
            <div>
              <strong>{{ r.realName }}</strong>
              <span class="muted"> ({{ r.username }} · {{ r.className }})</span>
            </div>
            <div class="h5-badges">
              <span v-if="r.scoreTotal != null" class="score-pill">{{ Number(r.scoreTotal).toFixed(1) }}分</span>
              <el-tag :type="statusTagType(r.submitStatus)" size="small">{{ r.submitStatusLabel }}</el-tag>
            </div>
          </div>
          <div v-if="r.handbookId" class="h5-wc">
            理论{{ r.theoryWordCount }}字 · 日常{{ r.dailyWordCount }}字 · 服务{{ r.serviceWordCount }}字 · 专业{{ r.proWordCount }}字 · 增值{{ r.valueAddedCount }}项
          </div>
          <div v-if="r.handbookId" class="h5-btns">
            <el-button size="small" type="primary" @click="openSplitGradingDrawer(r.handbookId)">
              {{ r.submitStatus === 1 ? '开始批阅打分' : '审阅 / 改分' }}
            </el-button>
            <el-button size="small" type="success" plain @click="downloadStudentDocx(r)">
              下载 Word
            </el-button>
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
          @current-change="loadHandbooks"
        />
      </div>
    </div>

    <!-- ==================== 左右分屏极速批阅与实时评分抽屉 ==================== -->
    <el-drawer
      v-model="gradingVisible"
      :title="`分屏批阅工作台 — ${activeDetail?.realName || ''} (${activeDetail?.username || ''})`"
      :size="isMobile ? '100%' : '95%'"
      destroy-on-close
      class="split-grading-drawer"
    >
      <div v-if="activeDetail" v-loading="loadingDetail" class="split-layout" :class="{ mobile: isMobile }">
        <!-- 左侧 65%：整本评价手册图文高清审阅区 -->
        <div class="left-review-pane">
          <div class="preview-top-bar">
            <div>
              <strong>{{ activeDetail.deptName }} · {{ activeDetail.className }}</strong>
              <span class="muted" style="margin-left: 8px">{{ activeDetail.semesterName }}</span>
              <el-tag :type="statusTagType(activeDetail.submitStatus)" size="small" style="margin-left: 8px">
                {{ activeDetail.submitStatusLabel }}
              </el-tag>
            </div>
            <el-button
              size="small"
              type="primary"
              plain
              :loading="downloadingId === activeDetail.id"
              @click="downloadDetailDocx"
            >
              导出 Word 手册
            </el-button>
          </div>

          <el-alert
            v-if="activeDetail.submitStatus === 2 && activeDetail.returnReason"
            type="warning"
            show-icon
            :closable="false"
            style="margin-bottom: 12px"
            :title="`上次退回修改原因：${activeDetail.returnReason}`"
          />

          <!-- 一、理论学习 -->
          <div class="sec-box">
            <div class="sec-head">
              <h4>一、理论学习评价（权重 30 分）</h4>
              <el-tag :type="activeDetail.theoryWordCount >= 200 ? 'success' : 'warning'" size="small">
                纯文字 {{ activeDetail.theoryWordCount }} / 200 字
              </el-tag>
            </div>
            <p class="sec-meta">
              智慧树视频完成情况：
              <strong>{{ activeDetail.theoryFinished === 1 ? '已完成 (已√)' : '未完成 (未√)' }}</strong>
            </p>
            <img
              v-if="activeDetail.theoryScreenshotUrl"
              :src="activeDetail.theoryScreenshotUrl"
              alt="学习进度截图"
              class="single-img"
              @click="openImageViewer([activeDetail.theoryScreenshotUrl], 0)"
            />
            <p class="essay-text">{{ activeDetail.theoryEssay || '（暂未填写）' }}</p>
          </div>

          <!-- 二、（一）日常劳动 -->
          <div class="sec-box">
            <div class="sec-head">
              <h4>二、（一）日常劳动（权重 10 分）</h4>
              <el-tag :type="activeDetail.dailyWordCount >= 200 ? 'success' : 'warning'" size="small">
                {{ activeDetail.dailyWordCount }} 字 · {{ activeDetail.dailyImages.length }} 图
              </el-tag>
            </div>
            <div v-if="activeDetail.dailyTitle" class="sub-t">{{ activeDetail.dailyTitle }}</div>
            <p class="essay-text">{{ activeDetail.dailyEssay || '（暂未填写）' }}</p>
            <div v-if="activeDetail.dailyImages.length" class="photo-strip">
              <img
                v-for="(u, i) in activeDetail.dailyImages"
                :key="u"
                :src="u"
                alt="日常劳动实拍"
                @click="openImageViewer(activeDetail.dailyImages, i)"
              />
            </div>
          </div>

          <!-- 二、（二）服务劳动 -->
          <div class="sec-box">
            <div class="sec-head">
              <h4>二、（二）服务劳动（权重 10 分）</h4>
              <el-tag :type="activeDetail.serviceWordCount >= 200 ? 'success' : 'warning'" size="small">
                {{ activeDetail.serviceWordCount }} 字 · {{ activeDetail.serviceImages.length }} 图
              </el-tag>
            </div>
            <div v-if="activeDetail.serviceTitle" class="sub-t">{{ activeDetail.serviceTitle }}</div>
            <p class="essay-text">{{ activeDetail.serviceEssay || '（暂未填写）' }}</p>
            <div v-if="activeDetail.serviceImages.length" class="photo-strip">
              <img
                v-for="(u, i) in activeDetail.serviceImages"
                :key="u"
                :src="u"
                alt="服务劳动实拍"
                @click="openImageViewer(activeDetail.serviceImages, i)"
              />
            </div>
          </div>

          <!-- 二、（三）专业劳动 -->
          <div class="sec-box">
            <div class="sec-head">
              <h4>二、（三）专业劳动——我的实习故事（权重 30 分）</h4>
              <el-tag :type="activeDetail.proWordCount >= 1500 ? 'success' : 'warning'" size="small">
                {{ activeDetail.proWordCount }} / 1500 字 · {{ activeDetail.proImages.length }} 图
              </el-tag>
            </div>
            <div v-if="activeDetail.proStoryTitle" class="story-t">{{ activeDetail.proStoryTitle }}</div>
            <p class="essay-text">{{ activeDetail.proStoryEssay || '（暂未填写）' }}</p>
            <div v-if="activeDetail.proImages.length" class="photo-strip">
              <img
                v-for="(item, i) in activeDetail.proImages"
                :key="item.url"
                :src="item.url"
                alt="专业实习实拍"
                @click="openImageViewer(activeDetail.proImages.map(p => p.url), i)"
              />
            </div>
          </div>

          <!-- 三、个人增值评价明细表与证明扫描件 -->
          <div class="sec-box">
            <div class="sec-head">
              <h4>三、个人增值评价（权重 20 分 · 上限 10 项）</h4>
              <el-tag type="info" size="small">共 {{ activeDetail.valueAddedCounts?.TOTAL ?? 0 }} / 10 项</el-tag>
            </div>
            <table class="va-summary-tbl">
              <thead>
                <tr>
                  <th>个人增值评价模块</th>
                  <th>数量</th>
                  <th>总计</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td>荣誉奖项类</td>
                  <td>{{ activeDetail.valueAddedCounts?.HONOR ?? 0 }} 项</td>
                  <td rowspan="3" class="va-total-cell">{{ activeDetail.valueAddedCounts?.TOTAL ?? 0 }} 项</td>
                </tr>
                <tr>
                  <td>资格证书类</td>
                  <td>{{ activeDetail.valueAddedCounts?.CERT ?? 0 }} 项</td>
                </tr>
                <tr>
                  <td>作品论文类</td>
                  <td>{{ activeDetail.valueAddedCounts?.WORK ?? 0 }} 项</td>
                </tr>
              </tbody>
            </table>

            <div v-if="activeDetail.valueAddedItems.length === 0" class="muted" style="margin-top: 8px">
              学生本学期暂无个人增值申报项
            </div>
            <div v-for="(va, idx) in activeDetail.valueAddedItems" :key="idx" class="va-preview-row">
              <div>
                <el-tag size="small" effect="plain">{{ vaCatLabel(va.category) }}</el-tag>
                <strong style="margin-left: 6px">{{ va.itemTitle }}</strong>
                <span v-if="va.remark" class="muted">（{{ va.remark }}）</span>
              </div>
              <div v-if="va.proofImages.length" class="photo-strip" style="margin-top: 6px">
                <img
                  v-for="(pu, pi) in va.proofImages"
                  :key="pu"
                  :src="pu"
                  alt="证明件"
                  @click="openImageViewer(va.proofImages, pi)"
                />
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧 35%：五维实时评分与评语工作卡 -->
        <div class="right-grade-pane">
          <div class="grade-card">
            <div class="grade-banner">
              <div class="gb-item">
                <span class="gb-lbl">劳动实践小计</span>
                <strong class="gb-num">{{ practiceSum.toFixed(1) }} <small>/ 50</small></strong>
              </div>
              <div class="gb-divider" />
              <div class="gb-item primary">
                <span class="gb-lbl">课程总评得分</span>
                <strong class="gb-total">{{ totalScore.toFixed(1) }} <small>/ 100</small></strong>
              </div>
            </div>

            <el-alert
              v-if="!canGradeCurrent"
              type="warning"
              :closable="false"
              show-icon
              style="margin-bottom: 12px"
              :title="gradeDisabledReason"
            />

            <div class="score-sliders">
              <div class="slider-row">
                <div class="sr-top">
                  <span>一、理论学习评价（0~30）</span>
                  <el-input-number
                    v-model="gradeForm.scoreTheory"
                    :min="0"
                    :max="30"
                    :step="0.5"
                    :precision="1"
                    size="small"
                    :disabled="!canGradeCurrent"
                  />
                </div>
                <el-slider
                  v-model="gradeForm.scoreTheory"
                  :min="0"
                  :max="30"
                  :step="0.5"
                  :disabled="!canGradeCurrent"
                />
              </div>

              <div class="slider-row">
                <div class="sr-top">
                  <span>二(一) 日常劳动（0~10）</span>
                  <el-input-number
                    v-model="gradeForm.scoreDaily"
                    :min="0"
                    :max="10"
                    :step="0.5"
                    :precision="1"
                    size="small"
                    :disabled="!canGradeCurrent"
                  />
                </div>
                <el-slider
                  v-model="gradeForm.scoreDaily"
                  :min="0"
                  :max="10"
                  :step="0.5"
                  :disabled="!canGradeCurrent"
                />
              </div>

              <div class="slider-row">
                <div class="sr-top">
                  <span>二(二) 服务劳动（0~10）</span>
                  <el-input-number
                    v-model="gradeForm.scoreService"
                    :min="0"
                    :max="10"
                    :step="0.5"
                    :precision="1"
                    size="small"
                    :disabled="!canGradeCurrent"
                  />
                </div>
                <el-slider
                  v-model="gradeForm.scoreService"
                  :min="0"
                  :max="10"
                  :step="0.5"
                  :disabled="!canGradeCurrent"
                />
              </div>

              <div class="slider-row">
                <div class="sr-top">
                  <span>二(三) 专业劳动实习故事（0~30）</span>
                  <el-input-number
                    v-model="gradeForm.scorePro"
                    :min="0"
                    :max="30"
                    :step="0.5"
                    :precision="1"
                    size="small"
                    :disabled="!canGradeCurrent"
                  />
                </div>
                <el-slider
                  v-model="gradeForm.scorePro"
                  :min="0"
                  :max="30"
                  :step="0.5"
                  :disabled="!canGradeCurrent"
                />
              </div>

              <div class="slider-row">
                <div class="sr-top">
                  <span>三、个人增值评价（0~20）</span>
                  <el-input-number
                    v-model="gradeForm.scoreValueAdded"
                    :min="0"
                    :max="20"
                    :step="0.5"
                    :precision="1"
                    size="small"
                    :disabled="!canGradeCurrent"
                  />
                </div>
                <el-slider
                  v-model="gradeForm.scoreValueAdded"
                  :min="0"
                  :max="20"
                  :step="0.5"
                  :disabled="!canGradeCurrent"
                />
              </div>
            </div>

            <!-- 常用评语快捷标签 -->
            <div class="comment-block">
              <div class="cb-label">教师总评寄语（将同步回填至定版 Word 成绩总表及学生年度报告）</div>
              <div class="quick-tags">
                <button
                  v-for="(tpl, i) in quickCommentTemplates"
                  :key="i"
                  type="button"
                  class="q-tag"
                  :disabled="!canGradeCurrent"
                  @click="appendQuickComment(tpl)"
                >
                  + {{ tpl.label }}
                </button>
              </div>
              <el-input
                v-model="gradeForm.overallComment"
                type="textarea"
                :rows="4"
                maxlength="1000"
                show-word-limit
                :disabled="!canGradeCurrent"
                placeholder="请输入对本学期劳动修养表现的总评寄语与指导建议..."
              />
            </div>

            <div class="grade-actions">
              <el-button
                type="danger"
                plain
                :disabled="!canGradeCurrent || submittingGrade"
                @click="openReturnDialog"
              >
                退回修改
              </el-button>
              <el-button
                type="primary"
                plain
                :disabled="!canGradeCurrent"
                :loading="submittingGrade"
                @click="submitGrade(false)"
              >
                保存评分
              </el-button>
              <el-button
                type="primary"
                :disabled="!canGradeCurrent"
                :loading="submittingGrade"
                @click="submitGrade(true)"
              >
                保存并批阅下一份 →
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </el-drawer>

    <!-- 退回补充修改原因弹窗 -->
    <el-dialog v-model="returnDialogVisible" title="退回学生补充修改" :width="isMobile ? '94%' : '480px'">
      <el-form label-position="top">
        <el-form-item label="退回原因（将醒目展示在学生手册工作台顶部）" required>
          <el-input
            v-model="returnReasonInput"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="例如：智慧树进度截图未清晰露出本人姓名与学号，请重新截图上传后再提交。"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="returnDialogVisible = false">取消</el-button>
        <el-button type="danger" :loading="submittingReturn" @click="confirmReturnHandbook">确认退回</el-button>
      </template>
    </el-dialog>

    <!-- 批量打包班级选择弹窗（当教师管理多班且未筛选单班时弹出） -->
    <el-dialog v-model="batchClassDialogVisible" title="选择要打包导出的授课班级" :width="isMobile ? '92%' : '420px'">
      <el-form label-position="top">
        <el-form-item label="目标班级（将打包该班全体成绩单 .xlsx + 所有学生标准 .docx 手册）">
          <el-select v-model="selectedBatchClassId" style="width: 100%">
            <el-option
              v-for="c in myClasses"
              :key="c.classId"
              :label="`${c.className} (${c.studentCount}人)`"
              :value="c.classId"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchClassDialogVisible = false">取消</el-button>
        <el-button type="success" :loading="batchExporting" @click="confirmBatchExportZip">立即打包下载</el-button>
      </template>
    </el-dialog>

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
import { ElMessage } from 'element-plus'
import { showImagePreview } from 'vant'
import { handbookApi, teacherApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import type {
  HandbookDetail,
  TeacherClassCard,
  TeacherHandbookListData,
  TeacherStudentHandbookRow
} from '@/types/api'
import { notifySuccess } from '@/utils/http'
import LucianGlowGrid from '@/components/LucianGlowGrid.vue'

const { isMobile } = useViewport()
const authStore = useAuthStore()

const loading = ref(false)
const myClasses = ref<TeacherClassCard[]>([])
const listData = ref<TeacherHandbookListData | null>(null)
const downloadingId = ref<number | null>(null)
const batchExporting = ref(false)

const gradingVisible = ref(false)
const loadingDetail = ref(false)
const submittingGrade = ref(false)
const activeDetail = ref<HandbookDetail | null>(null)

const returnDialogVisible = ref(false)
const returnReasonInput = ref('')
const submittingReturn = ref(false)

const batchClassDialogVisible = ref(false)
const selectedBatchClassId = ref<number | undefined>(undefined)

const pcViewerVisible = ref(false)
const viewerUrls = ref<string[]>([])
const viewerIndex = ref(0)

const query = reactive({
  semesterCode: '',
  classId: undefined as number | undefined,
  submitStatus: undefined as number | undefined,
  keyword: '',
  page: 1,
  size: 15
})

const gradeForm = reactive({
  scoreTheory: 26.0,
  scoreDaily: 8.5,
  scoreService: 8.5,
  scorePro: 26.0,
  scoreValueAdded: 15.0,
  overallComment: ''
})

const quickCommentTemplates = [
  { label: '优秀范例', text: '本学期劳动实践态度认真扎实，图文佐证规范清晰，专业实习故事有温度、有深度，表现优异！' },
  { label: '普法突出', text: '能够将法学专业素养与社区公益服务劳动有机融合，展现出良好的山政学子责任担当。' },
  { label: '记录勤勉', text: '日常与服务劳动过程记录详实，反思真切，个人增值成果丰富，望继续保持。' },
  { label: '深化思考', text: '各模块材料齐全规范，建议今后在专业劳动总结中进一步提炼实务方法与法治感悟。' }
]

const semesters = computed(() => authStore.profile?.allSemesters || [])
const summary = computed(() => listData.value?.statusSummary || {})
const rows = computed(() => listData.value?.students.records || [])
const total = computed(() => listData.value?.students.total || 0)

const practiceSum = computed(
  () => Number(gradeForm.scoreDaily || 0) + Number(gradeForm.scoreService || 0) + Number(gradeForm.scorePro || 0)
)
const totalScore = computed(
  () => Number(gradeForm.scoreTheory || 0) + practiceSum.value + Number(gradeForm.scoreValueAdded || 0)
)

const canGradeCurrent = computed(() => {
  if (!activeDetail.value) return false
  if (activeDetail.value.classLifecycleStatus !== 1) return false
  return activeDetail.value.submitStatus === 1 || activeDetail.value.submitStatus === 3
})

const gradeDisabledReason = computed(() => {
  if (!activeDetail.value) return ''
  if (activeDetail.value.classLifecycleStatus !== 1) {
    return '该班级档案已毕业封存，仅支持只读审阅与 Word 导出，禁止修改历史成绩。'
  }
  if (activeDetail.value.submitStatus === 0) {
    return '该生手册仍处于“草稿中”，须待学生正式提交后再开展评分或退回。'
  }
  if (activeDetail.value.submitStatus === 2) {
    return '该生手册已处于“退回修改”状态，请等待学生完善并重新提交后再批阅。'
  }
  return '当前状态不可修改评分。'
})

onMounted(async () => {
  query.semesterCode =
    authStore.currentSemester?.semesterCode || semesters.value[0]?.semesterCode || '2026-2027-1'
  await loadMyClasses()
  await loadHandbooks()
})

async function onSemesterChange() {
  query.classId = undefined
  await loadMyClasses()
  reloadFirst()
}

async function loadMyClasses() {
  try {
    myClasses.value = await teacherApi.getMyClasses(query.semesterCode)
  } catch {
    myClasses.value = []
  }
}

function reloadFirst() {
  query.page = 1
  loadHandbooks()
}

async function loadHandbooks() {
  loading.value = true
  try {
    listData.value = await handbookApi.pageTeacherHandbooks({
      semesterCode: query.semesterCode,
      classId: query.classId,
      submitStatus: query.submitStatus,
      keyword: query.keyword || undefined,
      page: query.page,
      size: query.size
    })
  } finally {
    loading.value = false
  }
}

async function openSplitGradingDrawer(handbookId: number) {
  gradingVisible.value = true
  loadingDetail.value = true
  try {
    const detail = await handbookApi.getTeacherHandbookDetail(handbookId)
    activeDetail.value = detail
    populateGradeForm(detail)
  } finally {
    loadingDetail.value = false
  }
}

function populateGradeForm(detail: HandbookDetail) {
  if (detail.grade) {
    gradeForm.scoreTheory = Number(detail.grade.scoreTheory)
    gradeForm.scoreDaily = Number(detail.grade.scoreDaily)
    gradeForm.scoreService = Number(detail.grade.scoreService)
    gradeForm.scorePro = Number(detail.grade.scorePro)
    gradeForm.scoreValueAdded = Number(detail.grade.scoreValueAdded)
    gradeForm.overallComment = detail.grade.overallComment || ''
  } else {
    // 依据达标情况给出合理起始建议分值，教师可一键滑块精调
    gradeForm.scoreTheory = detail.theoryFinished === 1 && detail.theoryWordCount >= 200 ? 27.0 : 18.0
    gradeForm.scoreDaily = detail.dailyWordCount >= 200 ? 8.5 : 6.0
    gradeForm.scoreService = detail.serviceWordCount >= 200 ? 8.5 : 6.0
    gradeForm.scorePro = detail.proWordCount >= 1500 ? 26.5 : 18.0
    const vaCount = detail.valueAddedCounts?.TOTAL ?? 0
    gradeForm.scoreValueAdded = Math.min(20, vaCount * 3.0)
    gradeForm.overallComment = ''
  }
}

function appendQuickComment(tpl: { label: string; text: string }) {
  if (!gradeForm.overallComment.trim()) {
    gradeForm.overallComment = tpl.text
  } else if (!gradeForm.overallComment.includes(tpl.text)) {
    gradeForm.overallComment = `${gradeForm.overallComment.trim()} ${tpl.text}`
  }
}

async function submitGrade(jumpNext: boolean) {
  if (!activeDetail.value?.id) return
  submittingGrade.value = true
  try {
    const updated = await handbookApi.gradeHandbook(activeDetail.value.id, {
      scoreTheory: gradeForm.scoreTheory,
      scoreDaily: gradeForm.scoreDaily,
      scoreService: gradeForm.scoreService,
      scorePro: gradeForm.scorePro,
      scoreValueAdded: gradeForm.scoreValueAdded,
      overallComment: gradeForm.overallComment
    })
    activeDetail.value = updated
    notifySuccess(`已保存评分：总分 ${totalScore.value.toFixed(1)} 分`)
    await loadHandbooks()

    if (jumpNext) {
      const nextPending = rows.value.find(
        (r) => r.handbookId && r.handbookId !== updated.id && r.submitStatus === 1
      )
      if (nextPending?.handbookId) {
        await openSplitGradingDrawer(nextPending.handbookId)
      } else {
        ElMessage.success('当前页所有“待批阅”评价手册已全部批阅完成！')
        gradingVisible.value = false
      }
    }
  } finally {
    submittingGrade.value = false
  }
}

function openReturnDialog() {
  returnReasonInput.value = ''
  returnDialogVisible.value = true
}

async function confirmReturnHandbook() {
  if (!activeDetail.value?.id) return
  if (!returnReasonInput.value.trim()) {
    ElMessage.warning('请填写明确的退回修改原因')
    return
  }
  submittingReturn.value = true
  try {
    const updated = await handbookApi.returnHandbook(activeDetail.value.id, returnReasonInput.value.trim())
    activeDetail.value = updated
    returnDialogVisible.value = false
    notifySuccess('手册已退回，学生端已解锁修改权限')
    await loadHandbooks()
  } finally {
    submittingReturn.value = false
  }
}

async function handleBatchExportZipClick() {
  if (query.classId) {
    const cls = myClasses.value.find((c) => c.classId === query.classId)
    await doBatchExportZip(query.classId, cls?.className || `班级${query.classId}`)
    return
  }
  if (myClasses.value.length === 1) {
    await doBatchExportZip(myClasses.value[0].classId, myClasses.value[0].className)
    return
  }
  if (myClasses.value.length === 0) {
    ElMessage.warning('当前学期暂无绑定的授课班级')
    return
  }
  selectedBatchClassId.value = myClasses.value[0].classId
  batchClassDialogVisible.value = true
}

async function confirmBatchExportZip() {
  if (!selectedBatchClassId.value) return
  const cls = myClasses.value.find((c) => c.classId === selectedBatchClassId.value)
  await doBatchExportZip(selectedBatchClassId.value, cls?.className || `班级${selectedBatchClassId.value}`)
  batchClassDialogVisible.value = false
}

async function doBatchExportZip(classId: number, className: string) {
  batchExporting.value = true
  try {
    await handbookApi.exportClassBatchZip(classId, query.semesterCode, className)
    notifySuccess(`已开始下载【${className}】全班手册与成绩单归档 ZIP 包`)
  } finally {
    batchExporting.value = false
  }
}

async function downloadStudentDocx(row: TeacherStudentHandbookRow) {
  if (!row.handbookId) return
  downloadingId.value = row.handbookId
  try {
    await handbookApi.downloadDocx(row.handbookId, `${row.username}_${row.realName}_劳动修养评价手册.docx`)
    notifySuccess(`已下载 ${row.realName} 的标准 Word 评价手册`)
  } finally {
    downloadingId.value = null
  }
}

async function downloadDetailDocx() {
  if (!activeDetail.value?.id) return
  downloadingId.value = activeDetail.value.id
  try {
    await handbookApi.downloadDocx(
      activeDetail.value.id,
      `${activeDetail.value.username}_${activeDetail.value.realName}_劳动修养评价手册.docx`
    )
    notifySuccess('已开始下载标准 Word 评价手册 (.docx)')
  } finally {
    downloadingId.value = null
  }
}

function openImageViewer(urls: string[], index: number) {
  if (!urls.length) return
  if (isMobile.value) {
    showImagePreview({ images: urls, startPosition: index, closeable: true })
  } else {
    viewerUrls.value = urls
    viewerIndex.value = index
    pcViewerVisible.value = true
  }
}

function statusTagType(status: number) {
  if (status === 3) return 'success'
  if (status === 1) return 'warning'
  if (status === 2) return 'danger'
  if (status === 0) return 'primary'
  return 'info'
}

function vaCatLabel(cat: string) {
  if (cat === 'HONOR') return '荣誉奖项'
  if (cat === 'CERT') return '资格证书'
  return '作品论文'
}
</script>

<style scoped>
.teacher-handbook-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.filter-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 14px 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.filter-left {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 10px;
}

.kpi-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 14px;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.kpi-card.amber {
  border-left: 4px solid #f59e0b !important;
}
.kpi-card.blue {
  border-left: 4px solid #3b82f6 !important;
}
.kpi-card.rose {
  border-left: 4px solid #ef4444 !important;
}
.kpi-card.green {
  border-left: 4px solid #10b981 !important;
}
.kpi-card.gray {
  border-left: 4px solid #94a3b8 !important;
}

.k-lbl {
  font-size: 12px;
  color: var(--text-muted);
}

.k-val {
  font-size: 22px;
  color: var(--text-primary);
}

.panel-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 16px;
}

.score-pill {
  display: inline-block;
  padding: 2px 9px;
  border-radius: 999px;
  background: var(--surface-tint);
  border: 1px solid var(--surface-tint-border);
  color: var(--aura-primary);
  font-weight: 700;
  font-size: 13px;
}

.wc-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  font-size: 12px;
}

.wc-chips span {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  color: var(--text-secondary);
  padding: 2px 8px;
  border-radius: 999px;
}

.wc-chips span.ok {
  background: var(--status-ok-bg);
  border-color: var(--status-ok-border);
  color: var(--status-ok-text);
}

.muted {
  color: var(--text-muted);
  font-size: 12px;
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
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.h5-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 6px;
}

.h5-badges {
  display: flex;
  align-items: center;
  gap: 6px;
}

.h5-wc {
  font-size: 12px;
  color: var(--text-secondary);
}

.h5-btns {
  display: flex;
  gap: 8px;
}

.pager-wrap {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}

/* ===== 左右分屏批阅布局 ===== */
.split-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.85fr) minmax(340px, 1fr);
  gap: 18px;
  height: calc(100vh - 96px);
  overflow: hidden;
}

.split-layout.mobile {
  grid-template-columns: 1fr;
  height: auto;
  overflow: visible;
}

.left-review-pane {
  overflow-y: auto;
  padding-right: 8px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.right-grade-pane {
  overflow-y: auto;
}

.grade-card {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 14px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.grade-banner {
  background: var(--aura-banner-grad);
  color: #fff;
  border-radius: 12px;
  padding: 14px 16px;
  display: flex;
  align-items: center;
  justify-content: space-around;
}

.gb-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.gb-lbl {
  font-size: 12px;
  opacity: 0.85;
}

.gb-num {
  font-size: 22px;
}

.gb-total {
  font-size: 30px;
  color: #fde68a;
}

.gb-num small,
.gb-total small {
  font-size: 13px;
  opacity: 0.8;
}

.gb-divider {
  width: 1px;
  height: 36px;
  background: rgba(255, 255, 255, 0.28);
}

.score-sliders {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.slider-row {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 8px 12px 2px;
}

.sr-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.comment-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.cb-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary);
}

.quick-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.q-tag {
  border: 1px solid var(--surface-tint-border);
  background: var(--surface-tint);
  color: var(--aura-primary);
  font-size: 12px;
  padding: 3px 9px;
  border-radius: 999px;
  cursor: pointer;
}

.q-tag:hover:not(:disabled) {
  border-color: var(--aura-primary);
}

.q-tag:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.grade-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
  padding-top: 6px;
  border-top: 1px dashed var(--border-dashed);
}

.preview-top-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--border-outer);
}

.sec-box {
  border: 1px solid var(--border-outer);
  border-radius: 12px;
  padding: 14px;
  background: var(--bg-subtle);
}

.sec-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.sec-box h4 {
  margin: 0;
  font-size: 15px;
  color: var(--aura-primary);
}

.sec-meta {
  font-size: 13px;
  color: var(--text-secondary);
  margin: 0 0 8px;
}

.sub-t {
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 6px;
}

.story-t {
  text-align: center;
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
  margin: 6px 0 10px;
}

.essay-text {
  white-space: pre-wrap;
  line-height: 1.75;
  font-size: 14px;
  color: var(--text-secondary);
  margin: 0;
}

.single-img {
  max-width: 100%;
  max-height: 240px;
  border-radius: 8px;
  border: 1px solid var(--border-outer);
  cursor: pointer;
  margin-bottom: 10px;
}

.photo-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
}

.photo-strip img {
  width: 112px;
  height: 84px;
  object-fit: cover;
  border-radius: 8px;
  border: 1px solid var(--border-outer);
  cursor: pointer;
}

.va-summary-tbl {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
  margin-bottom: 10px;
}

.va-summary-tbl th,
.va-summary-tbl td {
  border: 1px solid var(--border-outer);
  padding: 6px 10px;
  text-align: center;
  color: var(--text-primary);
}

.va-summary-tbl th {
  background: var(--bg-surface);
  color: var(--text-primary);
}

.va-total-cell {
  font-weight: 700;
  color: var(--aura-primary);
  font-size: 15px;
}

.va-preview-row {
  border-top: 1px dashed var(--border-dashed);
  padding-top: 8px;
  margin-top: 8px;
}

@media (max-width: 900px) {
  .kpi-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}
@media (max-width: 600px) {
  .kpi-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
