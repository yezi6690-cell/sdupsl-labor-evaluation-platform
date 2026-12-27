<template>
  <div class="classes-page">
    <div class="panel-card">
      <div class="filter-bar">
        <el-select
          v-model="filters.deptId"
          placeholder="全部二级学院"
          clearable
          style="width: 170px"
          @change="loadClasses"
        >
          <el-option v-for="d in departments" :key="d.id" :label="d.deptName" :value="d.id" />
        </el-select>

        <el-input-number
          v-model="filters.enrollYear"
          :min="2018"
          :max="2035"
          placeholder="入学年级"
          controls-position="right"
          style="width: 140px"
          @change="loadClasses"
        />

        <el-select
          v-model="filters.lifecycleStatus"
          placeholder="归档生命周期"
          clearable
          style="width: 170px"
          @change="loadClasses"
        >
          <el-option label="1 - 在校活跃期" :value="1" />
          <el-option label="2 - 毕业封存只读期" :value="2" />
          <el-option label="3 - 到期已清理" :value="3" />
        </el-select>

        <el-input
          v-model="filters.keyword"
          placeholder="班级名称/专业关键词"
          clearable
          style="width: 200px"
          @keyup.enter="loadClasses"
          @clear="loadClasses"
        />

        <div class="filter-right">
          <el-button @click="resetFilters">重置</el-button>
          <el-button type="primary" @click="openClassDialog()">+ 新增行政班级</el-button>
        </div>
      </div>

      <div class="archive-rule-banner">
        <strong>档案保留周期说明：</strong>
        本科在校活跃期 4 年 + 毕业封存只读期 3 年。设置预计毕业日期后，系统自动计算档案保留截止日（毕业后满 3 年），进入封存期的班级仅允许只读查阅与档案下载。
      </div>

      <!-- PC 表格 -->
      <el-table v-if="!isMobile" v-loading="loading" :data="classList" stripe border>
        <el-table-column prop="className" label="行政班级全称" min-width="170" />
        <el-table-column prop="deptName" label="所属学院" width="140" />
        <el-table-column prop="majorName" label="专业名称" min-width="140" />
        <el-table-column prop="enrollYear" label="入学年份" width="95" align="center" />
        <el-table-column prop="studentCount" label="在册学生" width="95" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.studentCount }} 人</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="graduationDate" label="预计毕业日期" width="130" align="center" />
        <el-table-column label="档案保留到期日(毕业+3年)" width="195" align="center">
          <template #default="{ row }">
            <span class="expire-date">{{ row.archiveExpireDate }}</span>
          </template>
        </el-table-column>
        <el-table-column label="生命周期状态" width="155" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.lifecycleStatus)" effect="light">
              {{ row.lifecycleStatusLabel }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="当前学期任课教师" min-width="140">
          <template #default="{ row }">
            <span v-if="row.teacherNames?.length">{{ row.teacherNames.join('、') }}</span>
            <span v-else class="muted">未分配</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="145" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openClassDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- H5 卡片列表 -->
      <div v-else class="h5-cards">
        <div v-for="c in classList" :key="c.id" class="h5-class-card">
          <div class="h5-top">
            <span class="cname">{{ c.className }}</span>
            <el-tag size="small" :type="statusTagType(c.lifecycleStatus)">
              {{ c.lifecycleStatusLabel }}
            </el-tag>
          </div>
          <div class="h5-line">{{ c.deptName }} · {{ c.majorName }}（{{ c.enrollYear }}级）</div>
          <div class="h5-line">在册学生：{{ c.studentCount }} 人 | 任课教师：{{ c.teacherNames?.join('、') || '未分配' }}</div>
          <div class="h5-dates">
            <span>预计毕业：{{ c.graduationDate }}</span>
            <span class="exp">档案到期：{{ c.archiveExpireDate }}</span>
          </div>
          <div class="h5-btns">
            <el-button size="small" @click="openClassDialog(c)">编辑/切换周期</el-button>
            <el-button size="small" type="danger" plain @click="handleDelete(c)">删除</el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 新增/编辑班级弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? '编辑行政班级与归档状态' : '新增行政班级'"
      :width="isMobile ? '94%' : '520px'"
    >
      <el-form label-position="top">
        <el-form-item label="所属二级学院" required>
          <el-select v-model="form.deptId" placeholder="请选择所属学院" style="width: 100%">
            <el-option v-for="d in departments" :key="d.id" :label="d.deptName" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="专业名称" required>
          <el-input v-model="form.majorName" placeholder="如 法学、民商法学" />
        </el-form-item>
        <el-form-item label="班级全称（唯一）" required>
          <el-input v-model="form.className" placeholder="如 2024级法学1班" />
        </el-form-item>
        <div class="two-col">
          <el-form-item label="入学年份" required>
            <el-input-number v-model="form.enrollYear" :min="2018" :max="2035" style="width: 100%" />
          </el-form-item>
          <el-form-item label="预计毕业日期" required>
            <el-date-picker
              v-model="form.graduationDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择毕业日期"
              style="width: 100%"
            />
          </el-form-item>
        </div>

        <div v-if="previewExpireDate" class="auto-expire-preview">
          后端将自动计算档案保留截止日（毕业+3年）：<strong>{{ previewExpireDate }}</strong>
        </div>

        <el-form-item label="档案生命周期状态" style="margin-top: 12px">
          <el-radio-group v-model="form.lifecycleStatus">
            <el-radio :value="1">1-在校活跃期</el-radio>
            <el-radio :value="2">2-毕业封存只读期</el-radio>
            <el-radio :value="3">3-到期已清理</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveClass">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import { adminApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import type { ClassItem, DepartmentItem } from '@/types/api'
import { notifySuccess } from '@/utils/http'

const { isMobile } = useViewport()

const loading = ref(false)
const saving = ref(false)
const departments = ref<DepartmentItem[]>([])
const classList = ref<ClassItem[]>([])

const filters = reactive<{
  deptId?: number
  enrollYear?: number
  lifecycleStatus?: number
  keyword: string
}>({
  deptId: undefined,
  enrollYear: undefined,
  lifecycleStatus: undefined,
  keyword: ''
})

const dialogVisible = ref(false)
const form = reactive({
  id: 0,
  deptId: undefined as number | undefined,
  majorName: '',
  className: '',
  enrollYear: 2024,
  graduationDate: '2028-07-01',
  lifecycleStatus: 1
})

const previewExpireDate = computed(() => {
  if (!form.graduationDate) return ''
  const parts = form.graduationDate.split('-')
  if (parts.length !== 3) return ''
  const year = Number(parts[0]) + 3
  return `${year}-${parts[1]}-${parts[2]}`
})

onMounted(async () => {
  departments.value = await adminApi.listDepartments()
  await loadClasses()
})

async function loadClasses() {
  loading.value = true
  try {
    classList.value = await adminApi.listClasses({
      deptId: filters.deptId,
      enrollYear: filters.enrollYear,
      lifecycleStatus: filters.lifecycleStatus,
      keyword: filters.keyword || undefined
    })
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.deptId = undefined
  filters.enrollYear = undefined
  filters.lifecycleStatus = undefined
  filters.keyword = ''
  loadClasses()
}

function statusTagType(status: number): 'success' | 'warning' | 'info' {
  if (status === 1) return 'success'
  if (status === 2) return 'warning'
  return 'info'
}

function openClassDialog(row?: ClassItem) {
  form.id = row?.id || 0
  form.deptId = row?.deptId ?? departments.value[0]?.id
  form.majorName = row?.majorName || ''
  form.className = row?.className || ''
  form.enrollYear = row?.enrollYear || 2024
  form.graduationDate = row?.graduationDate || '2028-07-01'
  form.lifecycleStatus = row?.lifecycleStatus ?? 1
  dialogVisible.value = true
}

async function saveClass() {
  if (!form.deptId) return
  saving.value = true
  try {
    const payload = {
      deptId: form.deptId,
      majorName: form.majorName,
      className: form.className,
      enrollYear: form.enrollYear,
      graduationDate: form.graduationDate,
      lifecycleStatus: form.lifecycleStatus
    }
    if (form.id) {
      await adminApi.updateClass(form.id, payload)
    } else {
      await adminApi.createClass(payload)
    }
    notifySuccess('行政班级与归档周期已更新')
    dialogVisible.value = false
    loadClasses()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row: ClassItem) {
  await ElMessageBox.confirm(`确认删除班级【${row.className}】吗？`, '删除确认', {
    type: 'warning'
  })
  await adminApi.deleteClass(row.id)
  notifySuccess('班级已删除')
  loadClasses()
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
  align-items: center;
  margin-bottom: 14px;
}

.filter-right {
  margin-left: auto;
  display: flex;
  gap: 8px;
}

.archive-rule-banner {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-left: 4px solid var(--aura-primary);
  padding: 10px 14px;
  border-radius: 8px;
  font-size: 12.5px;
  color: var(--text-secondary);
  margin-bottom: 16px;
  line-height: 1.6;
}

.expire-date {
  font-weight: 700;
  color: var(--aura-primary);
}

.muted {
  color: var(--text-muted);
  font-size: 12px;
}

.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.auto-expire-preview {
  background: var(--surface-tint);
  border: 1px dashed var(--surface-tint-border);
  padding: 8px 12px;
  border-radius: 8px;
  font-size: 12.5px;
  color: var(--text-primary);
}

.h5-cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.h5-class-card {
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 12px;
  background: var(--bg-subtle);
}

.h5-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.cname {
  font-weight: 700;
  font-size: 15px;
  color: var(--text-primary);
}

.h5-line {
  font-size: 12.5px;
  color: var(--text-secondary);
  margin-bottom: 4px;
}

.h5-dates {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  padding: 6px 8px;
  border-radius: 6px;
  margin-top: 6px;
}

.h5-dates .exp {
  color: var(--aura-primary);
  font-weight: 600;
}

.h5-btns {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
}
</style>
