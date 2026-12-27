export type RoleType = 'ADMIN' | 'TEACHER' | 'STUDENT'

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export interface PageResponse<T> {
  total: number
  page: number
  size: number
  records: T[]
}

export interface LoginPayload {
  username: string
  password: string
}

export interface LoginResult {
  tokenName: string
  tokenValue: string
  userId: number
  username: string
  realName: string
  roleType: RoleType
  mustChangePwd: number
}

export interface DepartmentItem {
  id: number
  deptCode: string
  deptName: string
  crawlListUrl: string | null
  sortOrder: number
  createdAt?: string
}

export interface SemesterItem {
  id: number
  semesterCode: string
  semesterName: string
  academicYear: string
  isCurrent: number
  createdAt?: string
}

export interface StudentClassInfo {
  classId: number
  className: string
  majorName: string
  enrollYear: number
  graduationDate: string
  archiveExpireDate: string
  lifecycleStatus: number
  lifecycleStatusLabel: string
}

export interface AllowedClassItem {
  classId: number
  className: string
  majorName: string
  deptId: number
  deptName: string
  enrollYear: number
  lifecycleStatus: number
  lifecycleStatusLabel: string
  semesterCode: string
  currentSemester: boolean
}

export interface MeProfile {
  id: number
  username: string
  realName: string
  roleType: RoleType
  roleLabel: string
  deptId: number | null
  deptName: string | null
  classId: number | null
  className: string | null
  phone: string | null
  avatarUrl: string | null
  mustChangePwd: number
  status: number
  currentSemester: SemesterItem | null
  allSemesters: SemesterItem[]
  studentClass: StudentClassInfo | null
  allowedClasses: AllowedClassItem[] | null
}

export interface ClassItem {
  id: number
  deptId: number
  deptName: string
  majorName: string
  className: string
  enrollYear: number
  graduationDate: string
  archiveExpireDate: string
  lifecycleStatus: number
  lifecycleStatusLabel: string
  studentCount: number
  teacherNames: string[]
  createdAt?: string
}

export interface UserItem {
  id: number
  username: string
  realName: string
  roleType: RoleType
  roleLabel: string
  deptId: number | null
  deptName: string | null
  classId: number | null
  className: string | null
  phone: string | null
  avatarUrl: string | null
  mustChangePwd: number
  status: number
  boundClassIds?: number[]
  boundClassNames?: string[]
  createdAt?: string
}

export interface ExcelImportErrorRow {
  rowNum: number
  username: string
  reason: string
}

export interface ExcelImportReport {
  totalCount: number
  successCount: number
  failCount: number
  createdCount: number
  updatedCount: number
  errorRows: ExcelImportErrorRow[]
}

export interface TeacherClassCard {
  classId: number
  className: string
  majorName: string
  deptId: number
  deptName: string
  enrollYear: number
  graduationDate: string
  archiveExpireDate: string
  lifecycleStatus: number
  lifecycleStatusLabel: string
  semesterCode: string
  studentCount: number
}

export interface StudentRosterItem {
  id: number
  username: string
  realName: string
  classId: number
  className: string
  phone: string | null
  avatarUrl: string | null
  status: number
  createdAt?: string
}

export interface FileUploadResult {
  url: string
  bucket: string
  objectKey: string
  originalFilename: string
  ext: string
  size: number
  contentType: string
  bizType: string
}

// ======================== M2：双模式实践活动与平时记录库 ========================

export type LaborType = 'DAILY' | 'SERVICE' | 'PRO'

export interface CrawlSourceItem {
  id: number
  deptId: number | null
  sourceName: string
  baseUrl: string
  listUrl: string
  itemSelector: string
  titleSelector: string
  dateSelector: string | null
  contentSelector: string | null
  keywordWhitelist: string | null
  defaultAuditStatus: number
  consecutiveEmptyCount: number
  lastCrawlAt: string | null
  lastCrawlMsg: string | null
  isEnabled: number
}

export interface CrawlActivityItem {
  id: number
  sourceId: number | null
  title: string
  sourceDept: string
  originUrl: string
  urlHash: string
  applyUrl: string | null
  publishDate: string | null
  summary: string | null
  isPinned: number
  auditStatus: number
  crawledAt: string
}

export interface CrawlTriggerReport {
  sourcesExecuted: number
  totalFoundItems: number
  matchedKeywords: number
  newlyInserted: number
  skippedDuplicates: number
  details: Array<{
    sourceId: number
    sourceName: string
    success: boolean
    parsedNodes: number
    insertedCount: number
    duplicateCount: number
    consecutiveEmptyCount: number
    message: string
  }>
}

export interface ExtFormFieldItem {
  fieldKey: string
  label: string
  fieldType: 'TEXT' | 'SELECT' | 'FILE'
  required: boolean
  options?: string[]
}

export interface SignupAttachmentItem {
  fieldKey: string
  originalName: string
  objectKey: string
  url: string
}

export interface InternalEventItem {
  id: number
  publisherId: number
  semesterCode: string
  title: string
  coverImageUrl: string | null
  laborType: LaborType
  laborTypeLabel: string
  description: string
  location: string
  eventStartTime: string
  eventEndTime: string
  signupDeadline: string
  maxQuota: number
  currentCount: number
  remainingQuota: number | null
  deadlinePassed: boolean
  scopeClassIds: number[]
  scopeClassNames: string[]
  extFormSchema: ExtFormFieldItem[]
  status: number
  createdAt?: string
  mySignupId?: number | null
  mySignupStatus?: number | null
  myRejectReason?: string | null
  myContactPhone?: string | null
  myExtFormData?: Record<string, string>
  myAttachments?: SignupAttachmentItem[]
}

export interface EventSignupDetailItem {
  id: number
  eventId: number
  studentId: number
  username: string
  realName: string
  deptId: number | null
  deptName: string
  classId: number
  className: string
  majorName: string
  contactPhone: string
  extFormData: Record<string, string>
  attachments: SignupAttachmentItem[]
  signupStatus: number
  rejectReason: string | null
  createdAt: string
}

export interface EventStatsData {
  event: InternalEventItem
  validSignupCount: number
  maxQuota: number
  remainingQuota: number | null
  deptDistribution: Array<{ name: string; count: number }>
  classDistribution: Array<{ name: string; count: number }>
  signups: PageResponse<EventSignupDetailItem>
}

export interface StudentSignupRecord {
  signupId: number
  eventId: number
  eventTitle: string
  semesterCode: string
  laborType: LaborType
  laborTypeLabel: string
  location: string
  eventStartTime: string
  eventEndTime: string
  signupDeadline: string
  deadlinePassed: boolean
  contactPhone: string
  extFormData: Record<string, string>
  attachments: SignupAttachmentItem[]
  signupStatus: number
  rejectReason: string | null
  signupTime: string
}

export interface StageUpdateItem {
  stageId: string
  createdAt: string
  note: string
  images: string[]
}

export interface PracticeLogItem {
  id: number
  studentId: number
  studentUsername: string
  studentName: string
  classId: number
  className: string
  academicYear: string
  semesterCode: string
  linkedEventId: number | null
  linkedEventTitle: string | null
  laborType: LaborType
  laborTypeLabel: string
  title: string
  content: string
  stageUpdates: StageUpdateItem[]
  wordCount: number
  imageUrls: string[]
  occurDate: string
  location: string | null
  createdAt: string
  updatedAt: string
}

export interface StudentLogOverview {
  semesterCode: string
  summaryByType: Record<
    LaborType,
    {
      laborType: LaborType
      laborTypeLabel: string
      logCount: number
      maxWordCount: number
      totalImageCount: number
    }
  >
  logs: PracticeLogItem[]
}

export interface TeacherLogOverview {
  semesterCode: string
  classStats: Array<{
    classId: number
    className: string
    totalStudents: number
    participatedStudents: number
    participationRate: number
    totalLogs: number
  }>
  logs: PageResponse<PracticeLogItem>
}

// ======================== M3：《劳动修养评价手册》与标准 Word 导出 ========================

export type ValueAddedCategory = 'HONOR' | 'CERT' | 'WORK'

export interface ProImageAnchorItem {
  url: string
  afterParagraph: number
  caption: string
}

export interface ValueAddedItem {
  id?: number
  category: ValueAddedCategory
  itemTitle: string
  proofImages: string[]
  remark?: string | null
  sortNo?: number
}

export interface HandbookGradeItem {
  id: number
  handbookId: number
  teacherId: number
  scoreTheory: number
  scoreDaily: number
  scoreService: number
  scorePro: number
  scoreValueAdded: number
  scorePracticeSum: number
  scoreTotal: number
  sectionComments: string | null
  overallComment: string | null
  gradedAt: string
}

export interface HandbookViolationItem {
  section: string
  stepIndex: number
  field: string
  message: string
}

export interface HandbookDetail {
  id: number | null
  studentId: number
  classId: number
  semesterCode: string
  semesterName: string
  academicYear: string
  semesterTermText: string
  username: string
  realName: string
  deptName: string
  majorName: string
  className: string
  classLifecycleStatus: number
  theoryFinished: number | null
  theoryScreenshotUrl: string | null
  theoryEssay: string | null
  theoryWordCount: number
  dailySourceLogId: number | null
  dailyTitle: string | null
  dailyEssay: string | null
  dailyWordCount: number
  dailyImages: string[]
  serviceSourceLogId: number | null
  serviceTitle: string | null
  serviceEssay: string | null
  serviceWordCount: number
  serviceImages: string[]
  proSourceLogId: number | null
  proStoryTitle: string | null
  proStoryEssay: string | null
  proWordCount: number
  proImages: ProImageAnchorItem[]
  valueAddedItems: ValueAddedItem[]
  valueAddedCounts: Record<string, number>
  grade: HandbookGradeItem | null
  submitStatus: number
  submitStatusLabel: string
  returnReason: string | null
  contentHash: string | null
  exportedDocxUrl: string | null
  docxSha256: string | null
  submittedAt: string | null
  updatedAt: string | null
}

export interface ExportDocxResult {
  handbookId: number
  fileName: string
  downloadUrl: string
  objectKey: string
  contentHash: string
  docxSha256: string
  cacheHit: boolean
  fileSize: number
}

export interface TeacherStudentHandbookRow {
  studentId: number
  username: string
  realName: string
  classId: number
  className: string
  handbookId: number | null
  submitStatus: number
  submitStatusLabel: string
  theoryWordCount: number
  dailyWordCount: number
  serviceWordCount: number
  proWordCount: number
  valueAddedCount: number
  scoreTotal: number | null
  submittedAt: string | null
  updatedAt: string | null
}

export interface TeacherHandbookListData {
  semesterCode: string
  statusSummary: Record<string, number>
  students: PageResponse<TeacherStudentHandbookRow>
}

// ======================== M4：教学资源、分屏评分、互动讨论组与年度成长报告 ========================

export type ResourceType = 'VIDEO_LINK' | 'FILE'

export interface CourseResourceItem {
  id: number
  teacherId: number
  teacherName: string
  semesterCode: string
  resType: ResourceType
  title: string
  description: string | null
  url: string
  fileExt: string | null
  fileSize: number
  targetClassIds: number[]
  targetClassNames: string[]
  isRequired: number
  viewCount: number
  status: number
  learned?: boolean
  myViewTimes?: number
  lastLearnedAt?: string | null
  learnedStudentCount?: number
  totalTargetStudents?: number
  createdAt: string
  updatedAt: string
}

export interface ResourceProgressData {
  resourceId: number
  resourceTitle: string
  totalTargetStudents: number
  learnedCount: number
  unlearnedCount: number
  completionRate: number
  classStats: Array<{
    classId: number
    className: string
    totalStudents: number
    learnedStudents: number
    completionRate: number
  }>
  learnedStudents: Array<{
    studentId: number
    username: string
    realName: string
    classId: number
    className: string
    viewTimes: number
    firstLearnedAt: string | null
    lastLearnedAt: string | null
  }>
  unlearnedStudents: Array<{
    studentId: number
    username: string
    realName: string
    classId: number
    className: string
    viewTimes: number
  }>
}

export interface DiscTopicItem {
  id: number
  teacherId: number
  teacherName: string
  semesterCode: string
  linkedEventId: number | null
  linkedEventTitle: string | null
  laborType: LaborType | null
  laborTypeLabel: string
  title: string
  promptContent: string
  targetClassIds: number[]
  targetClassNames: string[]
  deadline: string | null
  deadlinePassed: boolean
  postCount: number
  status: number
  canManage: boolean
  createdAt: string
  updatedAt: string
}

export interface DiscReplyItem {
  id: number
  postId: number
  userId: number
  userName: string
  roleType: RoleType
  parentReplyId: number | null
  replyToUserId: number | null
  replyToUserName: string | null
  content: string
  canDelete: boolean
  createdAt: string
  children: DiscReplyItem[]
}

export interface DiscPostItem {
  id: number
  topicId: number
  studentId: number
  studentUsername: string
  studentName: string
  classId: number
  className: string
  content: string
  imageUrls: string[]
  isPinned: number
  isFeatured: number
  teacherComment: string | null
  teacherCommentAt: string | null
  likeCount: number
  replyCount: number
  likedByMe: boolean
  mine: boolean
  canDelete: boolean
  replies: DiscReplyItem[]
  createdAt: string
}

export interface TopicParticipationData {
  topicId: number
  topicTitle: string
  totalStudents: number
  postedStudents: number
  unpostedStudents: number
  participationRate: number
  classStats: Array<{
    classId: number
    className: string
    totalStudents: number
    postedStudents: number
    participationRate: number
  }>
  unpostedStudentList: Array<{
    studentId: number
    username: string
    realName: string
    classId: number
    className: string
  }>
}

export interface AnnualReportMetrics {
  yearLabel: string
  enrolledDays: number
  rankTier?: string
  rankTitle?: string
  classPercentile?: number
  classStudentTotal?: number
  classAvgScore?: number
  eventSignupCount: number
  joinedEvents?: Array<{
    eventId: number
    title: string
    laborType: string
    laborTypeLabel: string
    location: string
    eventDate: string
  }>
  dailyLogCount: number
  stageUpdateTotal?: number
  coveredLaborTypeCount?: number
  dailyLogDistribution: { DAILY: number; SERVICE: number; PRO: number }
  totalWordCount: number
  readingMinutesEstimate?: number
  longestPieceTitle?: string
  longestPieceWords?: number
  wordBreakdown?: {
    theory: number
    daily: number
    service: number
    pro: number
    dailyLogs: number
    discussions: number
  }
  signatureStory?: {
    title: string
    wordCount: number
    photoCount: number
    categoryLabel: string
    excerpt: string
  } | null
  totalPhotoCount: number
  learnedResourceCount: number
  totalResourceViews?: number
  scoreSource: 'GRADED' | 'ESTIMATED'
  scoreTheory: number
  scoreDaily: number
  scoreService: number
  scorePro: number
  scoreValueAdded: number
  scoreTotal: number
  radarDimensions: Array<{
    name: string
    percent: number
    classAvgPercent?: number
    score: number
    maxScore: number
  }>
  topDimension: string
  honorTags: string[]
  valueAddedCount: number
  valueAddedBreakdown?: { HONOR: number; CERT: number; WORK: number }
  valueAddedItems: Array<{
    category: ValueAddedCategory
    categoryLabel: string
    itemTitle: string
    remark: string | null
    proofImages?: string[]
  }>
  highlightPhotos: string[]
  discussionPostCount: number
  replySentCount?: number
  discussionLikeTotal: number
  featuredPostCount: number
  featuredHighlights: Array<{
    topicTitle: string
    excerpt: string
    likeCount: number
    replyCount?: number
    isFeatured: boolean
    teacherComment: string | null
  }>
  monthlyTimeline?: Array<{
    month: string
    fullMonth: string
    actionCount: number
    wordCount: number
    photoCount: number
  }>
  activeMonthsCount?: number
  peakMonth?: string
  peakMonthWords?: number
  peakMonthActions?: number
  achievements?: Array<{
    code: string
    title: string
    desc: string
    rarity: 'LEGENDARY' | 'EPIC' | 'RARE'
    unlocked: boolean
    progressText: string
    globalUnlockRate: number
  }>
  unlockedAchievementCount?: number
  totalAchievementCount?: number
  timelineMilestones?: Array<{
    date: string
    type: string
    tag: string
    title: string
    detail: string
  }>
}

export interface AnnualReportData {
  id: number
  studentId: number
  username: string
  realName: string
  deptName: string
  className: string
  classLifecycleStatus: number
  yearLabel: string
  metrics: AnnualReportMetrics
  teacherQuote: string | null
  summaryText: string
  posterImgUrl: string | null
  generatedAt: string
}
