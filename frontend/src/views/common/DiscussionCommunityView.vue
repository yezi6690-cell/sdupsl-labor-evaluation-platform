<template>
  <div class="discussion-page">
    <div class="disc-layout" :class="{ mobile: isMobile }">
      <!-- 左侧 / 顶部：心得征集话题列表 -->
      <aside class="topic-sidebar">
        <div class="sidebar-top">
          <el-select v-model="selectedSemester" size="small" style="width: 100%" @change="onSemesterChange">
            <el-option
              v-for="s in semesters"
              :key="s.semesterCode"
              :label="`${s.semesterName}${s.isCurrent === 1 ? ' (当前)' : ''}`"
              :value="s.semesterCode"
            />
          </el-select>
          <div class="search-row">
            <el-input
              v-model="topicKeyword"
              size="small"
              placeholder="搜索话题..."
              clearable
              @keyup.enter="loadTopics"
              @clear="loadTopics"
            />
            <el-button v-if="isTeacherOrAdmin" size="small" type="primary" @click="openCreateTopic">
              + 发起征集
            </el-button>
          </div>
        </div>

        <div v-loading="loadingTopics" class="topic-list">
          <el-empty v-if="!loadingTopics && topics.length === 0" :image-size="60" description="暂无可见讨论话题" />
          <div
            v-for="t in topics"
            :key="t.id"
            class="topic-item"
            :class="{ active: activeTopic?.id === t.id }"
            @click="selectTopic(t)"
          >
            <div class="ti-head">
              <el-tag :type="t.status === 1 && !t.deadlinePassed ? 'success' : 'info'" size="small">
                {{ t.status === 2 ? '已结题' : t.deadlinePassed ? '已截止' : '开放中' }}
              </el-tag>
              <span class="ti-count tabular-nums">{{ t.postCount }} 篇</span>
            </div>
            <div class="ti-title">{{ t.title }}</div>
            <div class="ti-meta">
              <span>{{ t.teacherName }}</span>
              <span>{{ t.laborTypeLabel }}</span>
            </div>
            <div class="ti-classes">{{ t.targetClassNames.join('、') }}</div>
          </div>
        </div>
      </aside>

      <!-- 右侧主区：话题详情、发帖器与帖子流 -->
      <main class="post-main">
        <el-empty
          v-if="!activeTopic"
          description="请从左侧选择一个活动心得征集话题开始互动交流"
        />

        <template v-else>
          <!-- 话题公告引导卡 -->
          <div class="topic-hero-card">
            <div class="th-top">
              <div class="th-badges">
                <el-tag type="primary" effect="dark" size="small">{{ activeTopic.laborTypeLabel }}</el-tag>
                <el-tag v-if="activeTopic.linkedEventTitle" type="warning" size="small" plain>
                  关联活动：{{ activeTopic.linkedEventTitle }}
                </el-tag>
                <el-tag :type="activeTopic.status === 1 && !activeTopic.deadlinePassed ? 'success' : 'info'" size="small">
                  {{ activeTopic.status === 2 ? '已结题锁定' : activeTopic.deadlinePassed ? '已过截止时间' : '心得征集中' }}
                </el-tag>
              </div>
              <div v-if="activeTopic.canManage" class="th-actions">
                <el-button size="small" type="primary" plain @click="openParticipationDrawer">
                  发言率统计
                </el-button>
                <el-button size="small" plain @click="openEditTopic(activeTopic)">编辑 / 结题</el-button>
                <el-button size="small" type="danger" plain @click="handleDeleteTopic(activeTopic)">删除</el-button>
              </div>
            </div>
            <h2 class="th-title">{{ activeTopic.title }}</h2>
            <p class="th-prompt">{{ activeTopic.promptContent }}</p>
            <div class="th-meta">
              <span>发起教师：<strong>{{ activeTopic.teacherName }}</strong></span>
              <span>参与班级：{{ activeTopic.targetClassNames.join('、') }}</span>
              <span>截止时间：{{ activeTopic.deadline || '长期开放' }}</span>
            </div>
          </div>

          <!-- 学生图文心得发帖器 -->
          <div v-if="authStore.roleType === 'STUDENT'" class="composer-card">
            <el-alert
              v-if="!isClassActive"
              type="info"
              show-icon
              :closable="false"
              title="当前班级档案已毕业封存，讨论组已转为只读查阅模式。"
            />
            <el-alert
              v-else-if="activeTopic.status === 2 || activeTopic.deadlinePassed"
              type="warning"
              show-icon
              :closable="false"
              title="该话题已结题或超过发言截止时间，当前仅支持浏览互动。"
            />
            <template v-else>
              <div class="composer-head">
                <strong>发表实践心得</strong>
              </div>
              <el-input
                v-model="postForm.content"
                type="textarea"
                :rows="3"
                maxlength="2000"
                show-word-limit
                placeholder="分享本次劳动实践中的真实经历与思考感悟，发表后可一键同步至个人实践记录..."
              />
              <div class="composer-media">
                <SmartImageUploader
                  v-model="postForm.imageUrls"
                  biz-type="discussion_img"
                  :max-count="6"
                />
              </div>
              <div class="composer-foot">
                <span class="hint-txt tabular-nums">配图 {{ postForm.imageUrls.length }} / 6</span>
                <el-button type="primary" :loading="publishingPost" @click="handlePublishPost">
                  发布心得
                </el-button>
              </div>
            </template>
          </div>

          <!-- 社区主帖列表（置顶 -> 精华 -> 最新） -->
          <div v-loading="loadingPosts" class="post-feed">
            <el-empty v-if="!loadingPosts && posts.length === 0" description="暂无同学发表心得，快来抢占沙发吧！" />

            <article v-for="post in posts" :key="post.id" class="post-card" :class="{ featured: post.isFeatured === 1 }">
              <div class="post-head">
                <div class="author-info">
                  <div class="avatar-badge">{{ (post.studentName || '同').slice(-2) }}</div>
                  <div>
                    <div class="author-line">
                      <strong>{{ post.studentName }}</strong>
                      <span class="author-sub">{{ post.studentUsername }} · {{ post.className }}</span>
                      <el-tag v-if="post.isPinned === 1" type="danger" effect="plain" size="small">置顶</el-tag>
                      <el-tag v-if="post.isFeatured === 1" type="warning" effect="plain" size="small">精华</el-tag>
                    </div>
                    <div class="post-time">{{ post.createdAt }}</div>
                  </div>
                </div>

                <!-- 教师/管理员治理快捷栏 -->
                <div v-if="activeTopic.canManage" class="mod-bar">
                  <el-button link size="small" type="danger" @click="togglePin(post)">
                    {{ post.isPinned === 1 ? '取消置顶' : '置顶' }}
                  </el-button>
                  <el-button link size="small" type="warning" @click="toggleFeature(post)">
                    {{ post.isFeatured === 1 ? '取消精华' : '加精' }}
                  </el-button>
                  <el-button link size="small" type="primary" @click="openTeacherCommentDialog(post)">
                    教师点评
                  </el-button>
                  <el-button link size="small" type="info" @click="handleDeletePost(post)">删除</el-button>
                </div>
                <div v-else-if="post.canDelete && isClassActive">
                  <el-button link size="small" type="info" @click="handleDeletePost(post)">删除</el-button>
                </div>
              </div>

              <p class="post-content">{{ post.content }}</p>

              <!-- 实拍照片网格 -->
              <div v-if="post.imageUrls.length" class="post-photos">
                <img
                  v-for="(u, i) in post.imageUrls"
                  :key="u"
                  :src="u"
                  alt="心得配图"
                  @click="openImageViewer(post.imageUrls, i)"
                />
              </div>

              <!-- 教师专属红章点评框 -->
              <div v-if="post.teacherComment" class="teacher-stamp-box">
                <div class="red-seal">师评</div>
                <div class="ts-body">
                  <div class="ts-head">
                    <strong>任课教师点评</strong>
                    <span v-if="post.teacherCommentAt" class="ts-time">{{ post.teacherCommentAt }}</span>
                  </div>
                  <p class="ts-text">{{ post.teacherComment }}</p>
                </div>
              </div>

              <!-- 底部互动操作栏（#022 粒子迸发滚轮点赞） -->
              <div class="post-footer">
                <div class="pf-left">
                  <LucianHeartLike
                    :liked="Boolean(post.likedByMe)"
                    :count="post.likeCount || 0"
                    :disabled="authStore.roleType === 'STUDENT' && !isClassActive"
                    @toggle="handleToggleLike(post)"
                  />
                  <el-button size="small" plain @click="startReply(post.id, null, null)">
                    评论 ({{ post.replyCount }})
                  </el-button>
                </div>

                <div class="pf-right">
                  <el-button
                    v-if="post.mine && authStore.roleType === 'STUDENT' && isClassActive"
                    size="small"
                    type="success"
                    plain
                    :loading="syncingPostId === post.id"
                    @click="handleSyncToLog(post)"
                  >
                    同步至实践记录
                  </el-button>
                </div>
              </div>

              <!-- 二级楼中楼评论区 -->
              <div v-if="post.replies.length > 0 || activeReplyPostId === post.id" class="replies-box">
                <div v-for="r1 in post.replies" :key="r1.id" class="reply-item">
                  <div class="r-line">
                    <strong class="r-user">{{ r1.userName }}</strong>
                    <el-tag v-if="r1.roleType === 'TEACHER'" size="small" type="danger" effect="plain">教师</el-tag>
                    <span class="r-text">：{{ r1.content }}</span>
                  </div>
                  <div class="r-meta">
                    <span>{{ r1.createdAt }}</span>
                    <button
                      v-if="canInteract"
                      type="button"
                      class="r-btn"
                      @click="startReply(post.id, r1.id, r1.userId, r1.userName)"
                    >
                      回复
                    </button>
                    <button
                      v-if="r1.canDelete && canInteract"
                      type="button"
                      class="r-btn danger"
                      @click="handleDeleteReply(post.id, r1.id)"
                    >
                      删除
                    </button>
                  </div>

                  <!-- 二级子回复 -->
                  <div v-if="r1.children && r1.children.length" class="sub-replies">
                    <div v-for="r2 in r1.children" :key="r2.id" class="sub-reply-item">
                      <div class="r-line">
                        <strong class="r-user">{{ r2.userName }}</strong>
                        <el-tag v-if="r2.roleType === 'TEACHER'" size="small" type="danger" effect="plain">教师</el-tag>
                        <span v-if="r2.replyToUserName" class="r-at"> 回复 @{{ r2.replyToUserName }}</span>
                        <span class="r-text">：{{ r2.content }}</span>
                      </div>
                      <div class="r-meta">
                        <span>{{ r2.createdAt }}</span>
                        <button
                          v-if="canInteract"
                          type="button"
                          class="r-btn"
                          @click="startReply(post.id, r1.id, r2.userId, r2.userName)"
                        >
                          回复
                        </button>
                        <button
                          v-if="r2.canDelete && canInteract"
                          type="button"
                          class="r-btn danger"
                          @click="handleDeleteReply(post.id, r2.id)"
                        >
                          删除
                        </button>
                      </div>
                    </div>
                  </div>
                </div>

                <!-- 行内评论输入框 -->
                <div v-if="activeReplyPostId === post.id && canInteract" class="reply-editor">
                  <div v-if="replyTargetLabel" class="re-target">
                    <span>正在回复 @{{ replyTargetLabel }}</span>
                    <el-button link size="small" @click="clearReplyTarget">取消@</el-button>
                  </div>
                  <div class="re-row">
                    <el-input
                      v-model="replyInputText"
                      size="small"
                      placeholder="写下你的友善交流与评论..."
                      @keyup.enter="submitReply(post.id)"
                    />
                    <el-button size="small" type="primary" :loading="submittingReply" @click="submitReply(post.id)">
                      发送
                    </el-button>
                  </div>
                </div>
              </div>
            </article>
          </div>
        </template>
      </main>
    </div>

    <!-- ==================== 教师发起/编辑讨论话题弹窗 ==================== -->
    <el-dialog
      v-model="topicDialogVisible"
      :title="editingTopicId ? '编辑讨论话题 / 结题设置' : '发起活动心得征集话题'"
      :width="isMobile ? '95%' : '560px'"
    >
      <el-form label-position="top">
        <el-form-item label="话题标题" required>
          <el-input v-model="topicForm.title" placeholder="例如：2026秋季社区民法典普法志愿服务心得征集" />
        </el-form-item>
        <el-form-item label="征集要求与讨论引导语" required>
          <el-input v-model="topicForm.promptContent" type="textarea" :rows="4" placeholder="说明本次发言主题、配图要求及思考方向..." />
        </el-form-item>
        <el-form-item label="参与讨论的授课班级" required>
          <el-select v-model="topicForm.targetClassIds" multiple style="width: 100%">
            <el-option v-for="c in selectableClasses" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <div class="dialog-grid-2">
          <el-form-item label="关联劳动类别">
            <el-select v-model="topicForm.laborType" clearable style="width: 100%">
              <el-option label="日常劳动" value="DAILY" />
              <el-option label="服务劳动" value="SERVICE" />
              <el-option label="专业劳动" value="PRO" />
            </el-select>
          </el-form-item>
          <el-form-item label="发言截止时间（留空则长期开放）">
            <el-date-picker
              v-model="topicForm.deadline"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="可选截止时间"
              style="width: 100%"
            />
          </el-form-item>
        </div>
        <el-form-item v-if="editingTopicId" label="话题状态">
          <el-radio-group v-model="topicForm.status">
            <el-radio :value="1">开放中（允许发言与评论）</el-radio>
            <el-radio :value="2">已结题锁定</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="topicDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingTopic" @click="submitTopicForm">保存话题</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 教师专属红章点评弹窗 ==================== -->
    <el-dialog v-model="commentDialogVisible" title="撰写教师专属红章点评" :width="isMobile ? '94%' : '480px'">
      <el-input
        v-model="teacherCommentInput"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        placeholder="输入精准表扬或实践指导评语（留空提交可清除点评），同时将作为年度成长报告教师寄语候选..."
      />
      <template #footer>
        <el-button @click="commentDialogVisible = false">取消</el-button>
        <el-button type="danger" :loading="savingComment" @click="submitTeacherComment">加盖师评红章</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 教师端：班级发言参与率统计抽屉 ==================== -->
    <el-drawer
      v-model="participationVisible"
      :title="`话题发言率统计 — ${participationData?.topicTitle || ''}`"
      :size="isMobile ? '96%' : '560px'"
    >
      <div v-if="participationData" v-loading="loadingParticipation" class="part-body">
        <div class="part-kpis">
          <div class="pk"><span>总人数</span><strong>{{ participationData.totalStudents }}</strong></div>
          <div class="pk ok"><span>已发言</span><strong>{{ participationData.postedStudents }}</strong></div>
          <div class="pk warn"><span>未发言</span><strong>{{ participationData.unpostedStudents }}</strong></div>
          <div class="pk blue"><span>发言率</span><strong>{{ participationData.participationRate }}%</strong></div>
        </div>

        <div v-for="cs in participationData.classStats" :key="cs.classId" class="cs-item">
          <div class="cs-head">
            <span>{{ cs.className }}</span>
            <strong>{{ cs.postedStudents }} / {{ cs.totalStudents }} ({{ cs.participationRate }}%)</strong>
          </div>
          <el-progress :percentage="cs.participationRate" :stroke-width="6" :show-text="false" />
        </div>

        <h4 style="margin: 12px 0 6px">尚未发言学生名单</h4>
        <el-empty v-if="participationData.unpostedStudentList.length === 0" description="全部学生均已参与发言！" />
        <el-table v-else :data="participationData.unpostedStudentList" size="small" border>
          <el-table-column prop="username" label="学号" width="125" />
          <el-table-column prop="realName" label="姓名" width="95" />
          <el-table-column prop="className" label="班级" />
        </el-table>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { showImagePreview } from 'vant'
import SmartImageUploader from '@/components/SmartImageUploader.vue'
import LucianHeartLike from '@/components/LucianHeartLike.vue'
import { adminApi, discussionApi, teacherApi } from '@/api/sdupslApi'
import { useViewport } from '@/composables/useViewport'
import { useAuthStore } from '@/stores/authStore'
import type { DiscPostItem, DiscTopicItem, LaborType, TopicParticipationData } from '@/types/api'
import { notifySuccess } from '@/utils/http'

const { isMobile } = useViewport()
const authStore = useAuthStore()

const isTeacherOrAdmin = computed(() => authStore.roleType === 'TEACHER' || authStore.roleType === 'ADMIN')
const isClassActive = computed(() => (authStore.profile?.studentClass?.lifecycleStatus ?? 1) === 1)
const canInteract = computed(() => isTeacherOrAdmin.value || isClassActive.value)
const semesters = computed(() => authStore.profile?.allSemesters || [])

const selectedSemester = ref('')
const topicKeyword = ref('')
const loadingTopics = ref(false)
const topics = ref<DiscTopicItem[]>([])
const activeTopic = ref<DiscTopicItem | null>(null)
const selectableClasses = ref<Array<{ id: number; name: string }>>([])

const loadingPosts = ref(false)
const posts = ref<DiscPostItem[]>([])
const publishingPost = ref(false)
const syncingPostId = ref<number | null>(null)

const postForm = reactive({
  content: '',
  imageUrls: [] as string[]
})

// 二级楼中楼评论状态
const activeReplyPostId = ref<number | null>(null)
const replyParentId = ref<number | null>(null)
const replyToUserId = ref<number | null>(null)
const replyTargetLabel = ref('')
const replyInputText = ref('')
const submittingReply = ref(false)

// 话题新建/编辑弹窗
const topicDialogVisible = ref(false)
const editingTopicId = ref<number | null>(null)
const savingTopic = ref(false)
const topicForm = reactive({
  title: '',
  promptContent: '',
  targetClassIds: [] as number[],
  laborType: 'SERVICE' as LaborType | '',
  deadline: '' as string | null,
  status: 1
})

// 教师红章点评弹窗
const commentDialogVisible = ref(false)
const commentingPostId = ref<number | null>(null)
const teacherCommentInput = ref('')
const savingComment = ref(false)

// 发言统计抽屉
const participationVisible = ref(false)
const loadingParticipation = ref(false)
const participationData = ref<TopicParticipationData | null>(null)

const pcViewerVisible = ref(false)
const viewerUrls = ref<string[]>([])
const viewerIndex = ref(0)

onMounted(async () => {
  selectedSemester.value =
    authStore.currentSemester?.semesterCode || semesters.value[0]?.semesterCode || '2026-2027-1'
  await loadSelectableClasses()
  await loadTopics()
})

async function onSemesterChange() {
  await loadSelectableClasses()
  await loadTopics()
}

async function loadSelectableClasses() {
  if (!isTeacherOrAdmin.value) return
  try {
    if (authStore.roleType === 'ADMIN') {
      const all = await adminApi.listClasses()
      selectableClasses.value = all.map((c) => ({ id: c.id, name: c.className }))
    } else {
      const mine = await teacherApi.getMyClasses(selectedSemester.value)
      selectableClasses.value = mine.map((c) => ({ id: c.classId, name: `${c.className} (${c.studentCount}人)` }))
    }
  } catch {
    selectableClasses.value = []
  }
}

async function loadTopics() {
  loadingTopics.value = true
  try {
    const res = await discussionApi.listTopics({
      semesterCode: selectedSemester.value,
      keyword: topicKeyword.value || undefined,
      page: 1,
      size: 50
    })
    topics.value = res.records || []
    if (topics.value.length > 0) {
      const keep = activeTopic.value ? topics.value.find((t) => t.id === activeTopic.value?.id) : null
      await selectTopic(keep || topics.value[0])
    } else {
      activeTopic.value = null
      posts.value = []
    }
  } finally {
    loadingTopics.value = false
  }
}

async function selectTopic(topic: DiscTopicItem) {
  activeTopic.value = topic
  activeReplyPostId.value = null
  await loadPosts(topic.id)
}

async function loadPosts(topicId: number) {
  loadingPosts.value = true
  try {
    posts.value = await discussionApi.listPosts(topicId)
  } finally {
    loadingPosts.value = false
  }
}

async function handlePublishPost() {
  if (!activeTopic.value) return
  if (!postForm.content.trim()) {
    ElMessage.warning('请填写您的实践心得正文')
    return
  }
  publishingPost.value = true
  try {
    await discussionApi.createPost(activeTopic.value.id, {
      content: postForm.content.trim(),
      imageUrls: postForm.imageUrls
    })
    postForm.content = ''
    postForm.imageUrls = []
    notifySuccess('图文心得发表成功！')
    activeTopic.value.postCount += 1
    await loadPosts(activeTopic.value.id)
  } finally {
    publishingPost.value = false
  }
}

async function handleToggleLike(post: DiscPostItem) {
  const res = await discussionApi.toggleLike(post.id)
  post.likedByMe = res.liked
  post.likeCount = res.likeCount
}

function startReply(postId: number, parentReplyId: number | null, toUserId: number | null, toUserName = '') {
  activeReplyPostId.value = postId
  replyParentId.value = parentReplyId
  replyToUserId.value = toUserId
  replyTargetLabel.value = toUserName
}

function clearReplyTarget() {
  replyParentId.value = null
  replyToUserId.value = null
  replyTargetLabel.value = ''
}

async function submitReply(postId: number) {
  if (!replyInputText.value.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  submittingReply.value = true
  try {
    await discussionApi.createReply(postId, {
      parentReplyId: replyParentId.value,
      replyToUserId: replyToUserId.value,
      content: replyInputText.value.trim()
    })
    replyInputText.value = ''
    clearReplyTarget()
    notifySuccess('评论发表成功')
    if (activeTopic.value) {
      await loadPosts(activeTopic.value.id)
    }
  } finally {
    submittingReply.value = false
  }
}

async function handleDeleteReply(postId: number, replyId: number) {
  await ElMessageBox.confirm('确定删除这条回复吗？', '删除确认', { type: 'warning' })
  await discussionApi.deleteReply(replyId)
  notifySuccess('回复已删除')
  if (activeTopic.value && postId) {
    await loadPosts(activeTopic.value.id)
  }
}

async function togglePin(post: DiscPostItem) {
  const next = post.isPinned === 1 ? 0 : 1
  await discussionApi.moderatePost(post.id, { isPinned: next })
  notifySuccess(next === 1 ? '已置顶该帖' : '已取消置顶')
  if (activeTopic.value) await loadPosts(activeTopic.value.id)
}

async function toggleFeature(post: DiscPostItem) {
  const next = post.isFeatured === 1 ? 0 : 1
  await discussionApi.moderatePost(post.id, { isFeatured: next })
  notifySuccess(next === 1 ? '已设为精华帖' : '已取消精华')
  if (activeTopic.value) await loadPosts(activeTopic.value.id)
}

function openTeacherCommentDialog(post: DiscPostItem) {
  commentingPostId.value = post.id
  teacherCommentInput.value = post.teacherComment || ''
  commentDialogVisible.value = true
}

async function submitTeacherComment() {
  if (!commentingPostId.value) return
  savingComment.value = true
  try {
    await discussionApi.moderatePost(commentingPostId.value, {
      teacherComment: teacherCommentInput.value
    })
    commentDialogVisible.value = false
    notifySuccess('教师红章点评已更新')
    if (activeTopic.value) await loadPosts(activeTopic.value.id)
  } finally {
    savingComment.value = false
  }
}

async function handleDeletePost(post: DiscPostItem) {
  await ElMessageBox.confirm('确定删除该心得帖及其全部回复吗？', '删除确认', { type: 'warning' })
  await discussionApi.deletePost(post.id)
  notifySuccess('帖子已删除')
  if (activeTopic.value) {
    activeTopic.value.postCount = Math.max(0, activeTopic.value.postCount - 1)
    await loadPosts(activeTopic.value.id)
  }
}

async function handleSyncToLog(post: DiscPostItem) {
  syncingPostId.value = post.id
  try {
    const created = await discussionApi.syncPostToLog(post.id)
    notifySuccess(`已同步生成平时实践记录《${created.title}》，后续可直接载入评价手册！`)
  } finally {
    syncingPostId.value = null
  }
}

function openCreateTopic() {
  editingTopicId.value = null
  topicForm.title = ''
  topicForm.promptContent = ''
  topicForm.targetClassIds = selectableClasses.value.map((c) => c.id)
  topicForm.laborType = 'SERVICE'
  topicForm.deadline = null
  topicForm.status = 1
  topicDialogVisible.value = true
}

function openEditTopic(topic: DiscTopicItem) {
  editingTopicId.value = topic.id
  topicForm.title = topic.title
  topicForm.promptContent = topic.promptContent
  topicForm.targetClassIds = [...topic.targetClassIds]
  topicForm.laborType = topic.laborType || ''
  topicForm.deadline = topic.deadline
  topicForm.status = topic.status
  topicDialogVisible.value = true
}

async function submitTopicForm() {
  if (!topicForm.title.trim() || !topicForm.promptContent.trim()) {
    ElMessage.warning('请填写话题标题和征集引导语')
    return
  }
  if (!topicForm.targetClassIds.length) {
    ElMessage.warning('请至少选择一个参与讨论的班级')
    return
  }
  savingTopic.value = true
  try {
    const payload = {
      semesterCode: selectedSemester.value,
      title: topicForm.title.trim(),
      promptContent: topicForm.promptContent.trim(),
      targetClassIds: topicForm.targetClassIds,
      laborType: topicForm.laborType || null,
      deadline: topicForm.deadline || null,
      status: topicForm.status
    }
    if (editingTopicId.value) {
      await discussionApi.updateTopic(editingTopicId.value, payload)
      notifySuccess('话题设置已更新')
    } else {
      await discussionApi.createTopic(payload)
      notifySuccess('活动心得征集话题发布成功')
    }
    topicDialogVisible.value = false
    await loadTopics()
  } finally {
    savingTopic.value = false
  }
}

async function handleDeleteTopic(topic: DiscTopicItem) {
  await ElMessageBox.confirm(`确定删除话题《${topic.title}》及其下全部帖子吗？`, '删除确认', { type: 'warning' })
  await discussionApi.deleteTopic(topic.id)
  notifySuccess('话题已删除')
  activeTopic.value = null
  await loadTopics()
}

async function openParticipationDrawer() {
  if (!activeTopic.value) return
  participationVisible.value = true
  loadingParticipation.value = true
  try {
    participationData.value = await discussionApi.getParticipation(activeTopic.value.id)
  } finally {
    loadingParticipation.value = false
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
</script>

<style scoped>
.disc-layout {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.disc-layout.mobile {
  grid-template-columns: 1fr;
}

.topic-sidebar {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sidebar-top {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.search-row {
  display: flex;
  gap: 8px;
}

.topic-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 70vh;
  overflow-y: auto;
}

.topic-item {
  border: 1px solid var(--border-outer);
  border-radius: 12px;
  padding: 11px 13px;
  cursor: pointer;
  background: var(--bg-subtle);
  transition: all 0.18s ease;
}

.topic-item:hover {
  border-color: var(--aura-primary);
}

.topic-item.active {
  border-color: var(--aura-primary);
  background: var(--surface-tint);
  box-shadow: 0 6px 18px -6px var(--border-glow);
}

.ti-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.ti-count {
  font-size: 12px;
  color: var(--text-muted);
}

.ti-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
  line-height: 1.4;
}

.ti-meta {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--text-secondary);
  margin-top: 6px;
}

.ti-classes {
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 4px;
}

.post-main {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.topic-hero-card {
  background: var(--aura-banner-grad);
  color: #fff;
  border-radius: 16px;
  padding: 18px 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.th-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.th-badges,
.th-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.th-title {
  margin: 0;
  font-size: 19px;
  color: #ffffff;
}

.th-prompt {
  margin: 0;
  font-size: 14px;
  line-height: 1.65;
  color: rgba(241, 245, 249, 0.92);
}

.th-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 12px;
  color: rgba(226, 232, 240, 0.85);
}

.composer-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.composer-head {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
}

.composer-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.hint-txt {
  font-size: 12px;
  color: var(--text-muted);
}

.post-feed {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.post-card {
  background: var(--bg-surface);
  border: 1px solid var(--border-outer);
  border-radius: 16px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.post-card.featured {
  border-color: rgba(245, 158, 11, 0.45) !important;
  box-shadow: 0 6px 22px -6px rgba(245, 158, 11, 0.2) !important;
}

.post-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 10px;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar-badge {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: var(--aura-btn-grad);
  color: var(--aura-btn-text);
  font-size: 13px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.author-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  font-size: 14px;
  color: var(--text-primary);
}

.author-sub {
  font-size: 12px;
  color: var(--text-muted);
}

.post-time {
  font-size: 11px;
  color: var(--text-subtle);
  margin-top: 2px;
}

.mod-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.post-content {
  margin: 0;
  font-size: 14px;
  line-height: 1.75;
  color: var(--text-secondary);
  white-space: pre-wrap;
}

.post-photos {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.post-photos img {
  width: 118px;
  height: 88px;
  object-fit: cover;
  border-radius: 8px;
  border: 1px solid var(--border-outer);
  cursor: pointer;
}

/* 教师专属红章点评框（自适应亮色朱砂宣纸 / 暗色深绯漆印） */
.teacher-stamp-box {
  background: var(--stamp-bg);
  border: 1px solid var(--stamp-border);
  border-left: 4px solid var(--stamp-accent);
  border-radius: 11px;
  padding: 12px 14px;
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.red-seal {
  width: 38px;
  height: 38px;
  border-radius: 6px;
  border: 2px solid var(--stamp-accent);
  color: var(--stamp-accent);
  font-weight: 900;
  font-size: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  transform: rotate(-8deg);
  flex-shrink: 0;
  background: var(--stamp-seal-bg);
}

.ts-body {
  flex: 1;
}

.ts-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  font-weight: 700;
  color: var(--stamp-title);
  margin-bottom: 4px;
}

.ts-head strong {
  color: var(--stamp-title);
}

.ts-time {
  font-size: 11px;
  color: var(--stamp-time);
  opacity: 0.85;
}

.ts-text {
  margin: 0;
  font-size: 13px;
  color: var(--stamp-text);
  line-height: 1.65;
}

.post-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 8px;
  border-top: 1px dashed var(--border-dashed);
}

.pf-left,
.pf-right {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.replies-box {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.reply-item {
  border-bottom: 1px solid var(--border-outer);
  padding-bottom: 8px;
}

.reply-item:last-of-type {
  border-bottom: none;
  padding-bottom: 0;
}

.r-line {
  font-size: 13px;
  line-height: 1.55;
  color: var(--text-secondary);
}

.r-user {
  color: var(--text-primary);
  font-weight: 700;
  margin-right: 4px;
}

.r-at {
  color: var(--aura-primary);
  font-size: 12px;
}

.r-meta {
  display: flex;
  gap: 12px;
  align-items: center;
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 4px;
}

.r-btn {
  border: none;
  background: transparent;
  color: var(--aura-primary);
  font-size: 12px;
  cursor: pointer;
  padding: 0;
}

.r-btn.danger {
  color: #f87171;
}

.sub-replies {
  margin-top: 8px;
  margin-left: 18px;
  padding-left: 10px;
  border-left: 2px solid var(--border-outer);
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.reply-editor {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding-top: 6px;
}

.re-target {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: var(--aura-primary);
}

.re-row {
  display: flex;
  gap: 8px;
}

.dialog-grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.part-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.part-kpis {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}

.pk {
  background: var(--bg-subtle);
  border: 1px solid var(--border-outer);
  border-radius: 10px;
  padding: 10px;
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.pk span {
  font-size: 12px;
  color: var(--text-muted);
}
.pk strong {
  font-size: 20px;
  color: var(--text-primary);
}
.pk.ok strong {
  color: var(--status-ok-text);
}
.pk.warn strong {
  color: var(--status-warn-text);
}
.pk.blue strong {
  color: var(--aura-primary);
}

.cs-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.cs-head {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
}

@media (max-width: 640px) {
  .dialog-grid-2 {
    grid-template-columns: 1fr;
  }
  .part-kpis {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
