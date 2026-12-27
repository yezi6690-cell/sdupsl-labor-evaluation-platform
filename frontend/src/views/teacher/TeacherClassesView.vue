<template>
  <div class="teacher-page">
    <!-- 顶部学期切换与权限范围提示 -->
    <div class="top-bar-card">
      <div class="sem-switcher">
        <span class="lbl">切换授课学期：</span>
        <el-select
          v-model="selectedSemester"
          style="width: 240px"
          @change="loadMyClasses"
        >
          <el-option
            v-for="s in semesters"
            :key="s.semesterCode"
            :label="`${s.semesterName}${s.isCurrent === 1 ? ' (当前激活)' : ''}`"
            :value="s.semesterCode"
          />
        </el-select>
      </div>
      <div class="scope-pill">
        行级数据权限隔离已生效：当前学期您共绑定 <strong>{{ myClasses.length }}</strong> 个行政班级
      </div>
    </div>

    <!-- 绑定的多个班级卡片组 -->
    <div v-if="myClasses.length > 0" class="class-cards-grid">
      <div
        v-for="cls in myClasses"
        :key="cls.classId"
        class="cls-card"
        :class="{ active: activeClassId === cls.classId }"
        @click="selectClass(cls)"
      >
        <div class="cls-top">
          <span class="cls-name">{{ cls.className }}</span>
          <el-tag size="small" :type="cls.lifecycleStatus === 1 ? 'success' : 'warning'">
            {{ cls.lifecycleStatusLabel }}
          </el-tag>
        </div>
        <div class="cls-sub">{{ cls.deptName }} · {{ cls.majorName }}（{{ cls.enrollYear }}级）</div>
        <div class="cls-bottom">
          <span class="stu-count">在册学生：<strong>{{ cls.studentCount }}</strong> 人</span>
          <span class="archive-hint">档案保留至 {{ cls.archiveExpireDate }}</span>
        </div>
      </div>
    </div>

    <div v-else-if="!loadingClasses" class="empty-classes-card">
      <el-empty description="您在当前所选学期暂未绑定任何授课班级（已安全返回空集合）" />
    </div>

    <!-- 所选班级学生花名册面板 -->
    <div v-if="activeClass" class="roster-card">
      <div class="roster-toolbar">
        <div>
          <h3 class="roster-title">{{ activeClass.className }} · 学生花名册</h3>
          <span class="roster-sub">共 {{ rosterTotal }} 名在册学生</span>
        </div>

        <div class="roster-search">
          <el-input
            v-model="keyword"
            placeholder="搜索学号 / 姓名 / 手机号..."
            clearable
            style="width: 230px"
            @keyup.enter="searchRoster"
            @clear="searchRoster"
          />
          <el-button type="primary" @click="searchRoster">查询</el-button>
        </div>
      </div>

      <!-- PC 花名册表格 -->
      <el-table v-if="!isMobile" v-loading="loadingRoster" :data="students" stripe border>
        <el-table-column type="index" label="#" width="60" align="center" />
        <el-table-column prop="username" label="学号" width="150" />
        <el-table-column prop="realName" label="学生姓名" width="140" />
        <el-table-column prop="className" label="所属行政班" min-width="170" />
        <el-table-column prop="phone" label="联系电话" width="150">
          <template #default="{ row }">{{ row.phone || '未登记' }}</template>
        </el-table-column>
        <el-table-column label="账号状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '正常启用' : '已禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="档案建档时间" min-width="170" />
      </el-table>

      <!-- H5 移动端学生名片列表 -->
      <div v-else class="h5-roster-list">
        <div v-for="stu in students" :key="stu.id" class="h5-stu-card">
          <div class="stu-avatar">{{ stu.realName.slice(0, 1) }}</div>
          <div class="stu-info">
            <div class="stu-line1">
              <strong>{{ stu.realName }}</strong>
              <span class="stu-no">{{ stu.username }}</span>
            </div>
            <div class="stu-line2">电话：{{ stu.phone || '未登记' }}</div>
          </div>
          <el-tag :type="stu.status === 1 ? 'success' : 'danger'" size="small">
            {{ stu.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </div>
      </div>

      <div class="pager-wrap">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="rosterTotal"
          :small="isMobile"
          layout="total, prev, pager, next"
          @current-change="loadRoster"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { teacherApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import type { StudentRosterItem, TeacherClassCard } from '@/types/api'

const { isMobile } = useViewport()
const authStore = useAuthStore()

const selectedSemester = ref('')
const loadingClasses = ref(false)
const myClasses = ref<TeacherClassCard[]>([])
const activeClassId = ref<number | null>(null)

const loadingRoster = ref(false)
const students = ref<StudentRosterItem[]>([])
const rosterTotal = ref(0)
const page = ref(1)
const size = ref(15)
const keyword = ref('')

const semesters = computed(() => authStore.profile?.allSemesters || [])
const activeClass = computed(
  () => myClasses.value.find((c) => c.classId === activeClassId.value) || null
)

onMounted(async () => {
  selectedSemester.value =
    authStore.currentSemester?.semesterCode || semesters.value[0]?.semesterCode || '2026-2027-1'
  await loadMyClasses()
})

async function loadMyClasses() {
  loadingClasses.value = true
  try {
    myClasses.value = await teacherApi.getMyClasses(selectedSemester.value)
    if (myClasses.value.length > 0) {
      activeClassId.value = myClasses.value[0].classId
      page.value = 1
      await loadRoster()
    } else {
      activeClassId.value = null
      students.value = []
      rosterTotal.value = 0
    }
  } finally {
    loadingClasses.value = false
  }
}

function selectClass(cls: TeacherClassCard) {
  if (activeClassId.value === cls.classId) return
  activeClassId.value = cls.classId
  keyword.value = ''
  page.value = 1
  loadRoster()
}

function searchRoster() {
  page.value = 1
  loadRoster()
}

async function loadRoster() {
  if (!activeClassId.value) return
  loadingRoster.value = true
  try {
    const res = await teacherApi.pageClassStudents(activeClassId.value, {
      semesterCode: selectedSemester.value,
      page: page.value,
      size: size.value,
      keyword: keyword.value || undefined
    })
    students.value = res.records
    rosterTotal.value = res.total
  } finally {
    loadingRoster.value = false
  }
}
</script>

<style scoped>
.teacher-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.top-bar-card {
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

.sem-switcher {
  display: flex;
  align-items: center;
  gap: 10px;
}

.sem-switcher .lbl {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-primary);
}

.scope-pill {
  font-size: 12.5px;
  color: var(--aura-primary);
  background: var(--surface-tint);
  border: 1px solid var(--surface-tint-border);
  padding: 6px 12px;
  border-radius: 999px;
}

.class-cards-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 14px;
}

.cls-card {
  background: var(--bg-surface);
  border: 1.5px solid var(--border-outer);
  border-radius: 16px;
  padding: 16px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.cls-card:hover {
  border-color: var(--aura-primary);
  transform: translateY(-2px);
}

.cls-card.active {
  border-color: var(--aura-primary) !important;
  background: var(--surface-tint) !important;
  box-shadow: 0 8px 22px -6px var(--border-glow) !important;
}

.cls-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.cls-name {
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
}

.cls-sub {
  font-size: 12.5px;
  color: var(--text-muted);
  margin-bottom: 12px;
}

.cls-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: var(--text-secondary);
  padding-top: 10px;
  border-top: 1px dashed var(--border-dashed);
}

.stu-count strong {
  color: var(--aura-primary);
  font-size: 14px;
}

.empty-classes-card,
.roster-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 18px;
}

.roster-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.roster-title {
  margin: 0;
  font-size: 16px;
  color: var(--text-primary);
}

.roster-sub {
  font-size: 12px;
  color: var(--text-muted);
}

.roster-search {
  display: flex;
  gap: 8px;
}

.h5-roster-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.h5-stu-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  background: var(--bg-subtle);
}

.stu-avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: var(--aura-btn-grad);
  color: var(--aura-btn-text);
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stu-info {
  flex: 1;
  min-width: 0;
}

.stu-line1 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: var(--text-primary);
}

.stu-no {
  font-size: 12px;
  color: var(--text-muted);
}

.stu-line2 {
  font-size: 12px;
  color: var(--text-secondary);
  margin-top: 2px;
}

.pager-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
