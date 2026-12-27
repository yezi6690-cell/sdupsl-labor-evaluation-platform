import { downloadBlob, requestData } from '@/utils/http'
import type {
  ClassItem,
  CrawlActivityItem,
  CrawlSourceItem,
  CrawlTriggerReport,
  DepartmentItem,
  EventStatsData,
  ExcelImportReport,
  ExportDocxResult,
  FileUploadResult,
  HandbookDetail,
  InternalEventItem,
  LoginPayload,
  LoginResult,
  MeProfile,
  PageResponse,
  PracticeLogItem,
  SemesterItem,
  SignupAttachmentItem,
  StudentLogOverview,
  StudentRosterItem,
  StudentSignupRecord,
  TeacherClassCard,
  TeacherHandbookListData,
  TeacherLogOverview,
  UserItem,
  CourseResourceItem,
  ResourceProgressData,
  DiscTopicItem,
  DiscPostItem,
  DiscReplyItem,
  TopicParticipationData,
  AnnualReportData
} from '@/types/api'

// 1. 认证与个人会话接口 (/api/v1/auth/**)
export const authApi = {
  login: (data: LoginPayload) =>
    requestData<LoginResult>({ method: 'POST', url: '/api/v1/auth/login', data }),

  getMe: () =>
    requestData<MeProfile>({ method: 'GET', url: '/api/v1/auth/me' }),

  changePassword: (data: { oldPassword: string; newPassword: string }) =>
    requestData<void>({ method: 'PUT', url: '/api/v1/auth/password', data }),

  updateProfile: (data: { phone?: string | null; avatarUrl?: string | null }) =>
    requestData<void>({ method: 'PUT', url: '/api/v1/auth/profile', data }),

  logout: () =>
    requestData<void>({ method: 'POST', url: '/api/v1/auth/logout' })
}

// 2. 管理员组织架构与师生批量导入接口 (/api/v1/admin/**)
export const adminApi = {
  listDepartments: (keyword?: string) =>
    requestData<DepartmentItem[]>({
      method: 'GET',
      url: '/api/v1/admin/departments',
      params: { keyword: keyword || undefined }
    }),

  createDepartment: (data: Partial<DepartmentItem>) =>
    requestData<DepartmentItem>({ method: 'POST', url: '/api/v1/admin/departments', data }),

  updateDepartment: (id: number, data: Partial<DepartmentItem>) =>
    requestData<DepartmentItem>({ method: 'PUT', url: `/api/v1/admin/departments/${id}`, data }),

  deleteDepartment: (id: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/admin/departments/${id}` }),

  listSemesters: () =>
    requestData<SemesterItem[]>({ method: 'GET', url: '/api/v1/admin/semesters' }),

  createSemester: (data: Partial<SemesterItem>) =>
    requestData<SemesterItem>({ method: 'POST', url: '/api/v1/admin/semesters', data }),

  updateSemester: (id: number, data: Partial<SemesterItem>) =>
    requestData<SemesterItem>({ method: 'PUT', url: `/api/v1/admin/semesters/${id}`, data }),

  activateSemester: (id: number) =>
    requestData<SemesterItem>({ method: 'PUT', url: `/api/v1/admin/semesters/${id}/activate` }),

  deleteSemester: (id: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/admin/semesters/${id}` }),

  listClasses: (params?: {
    deptId?: number
    enrollYear?: number
    lifecycleStatus?: number
    keyword?: string
  }) =>
    requestData<ClassItem[]>({ method: 'GET', url: '/api/v1/admin/classes', params }),

  createClass: (data: {
    deptId: number
    majorName: string
    className: string
    enrollYear: number
    graduationDate: string
    lifecycleStatus?: number
  }) => requestData<ClassItem>({ method: 'POST', url: '/api/v1/admin/classes', data }),

  updateClass: (
    id: number,
    data: {
      deptId: number
      majorName: string
      className: string
      enrollYear: number
      graduationDate: string
      lifecycleStatus?: number
    }
  ) => requestData<ClassItem>({ method: 'PUT', url: `/api/v1/admin/classes/${id}`, data }),

  deleteClass: (id: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/admin/classes/${id}` }),

  pageUsers: (params: {
    page: number
    size: number
    roleType?: string
    deptId?: number
    classId?: number
    status?: number
    keyword?: string
  }) => requestData<PageResponse<UserItem>>({ method: 'GET', url: '/api/v1/admin/users', params }),

  createUser: (data: Record<string, unknown>) =>
    requestData<UserItem>({ method: 'POST', url: '/api/v1/admin/users', data }),

  updateUser: (id: number, data: Record<string, unknown>) =>
    requestData<UserItem>({ method: 'PUT', url: `/api/v1/admin/users/${id}`, data }),

  toggleUserStatus: (id: number, status: number) =>
    requestData<void>({ method: 'PUT', url: `/api/v1/admin/users/${id}/status`, data: { status } }),

  resetUserPassword: (id: number) =>
    requestData<{ initialPassword: string }>({
      method: 'PUT',
      url: `/api/v1/admin/users/${id}/reset-password`
    }),

  getTeacherClasses: (teacherId: number, semesterCode?: string) =>
    requestData<number[]>({
      method: 'GET',
      url: `/api/v1/admin/teachers/${teacherId}/classes`,
      params: { semesterCode }
    }),

  bindTeacherClasses: (teacherId: number, semesterCode: string, classIds: number[]) =>
    requestData<number[]>({
      method: 'PUT',
      url: `/api/v1/admin/teachers/${teacherId}/classes`,
      data: { semesterCode, classIds }
    }),

  downloadTemplate: (type: 'STUDENT' | 'TEACHER_BIND') => {
    const fallback =
      type === 'STUDENT'
        ? '山东政法学院_学生批量导入模板.xlsx'
        : '山东政法学院_教师及授课班级绑定导入模板.xlsx'
    return downloadBlob(`/api/v1/admin/org/template?type=${type}`, fallback)
  },

  importStudents: (file: File, overwriteExisting = true) => {
    const form = new FormData()
    form.append('file', file)
    form.append('overwriteExisting', String(overwriteExisting))
    return requestData<ExcelImportReport>({
      method: 'POST',
      url: '/api/v1/admin/org/import-students',
      data: form
    })
  },

  importTeacherBindings: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return requestData<ExcelImportReport>({
      method: 'POST',
      url: '/api/v1/admin/org/import-teacher-bindings',
      data: form
    })
  }
}

// 3. 教师端授课班级与花名册接口 (/api/v1/teacher/**)
export const teacherApi = {
  getMyClasses: (semesterCode?: string) =>
    requestData<TeacherClassCard[]>({
      method: 'GET',
      url: '/api/v1/teacher/my-classes',
      params: { semesterCode: semesterCode || undefined }
    }),

  pageClassStudents: (
    classId: number,
    params: { semesterCode?: string; page: number; size: number; keyword?: string }
  ) =>
    requestData<PageResponse<StudentRosterItem>>({
      method: 'GET',
      url: `/api/v1/teacher/classes/${classId}/students`,
      params
    })
}

// 4. MinIO 通用文件上传接口 (/api/v1/files/**)
export const fileApi = {
  upload: (file: File, bizType = 'practice_img') => {
    const form = new FormData()
    form.append('file', file)
    form.append('bizType', bizType)
    return requestData<FileUploadResult>({
      method: 'POST',
      url: '/api/v1/files/upload',
      data: form
    })
  }
}

// 5. M2 模式A：山政官网公开实践活动与爬虫管理接口
export const crawlerApi = {
  pagePublicActivities: (params: {
    page: number
    size: number
    sourceDept?: string
    keyword?: string
  }) =>
    requestData<PageResponse<CrawlActivityItem>>({
      method: 'GET',
      url: '/api/v1/activities/crawled',
      params
    }),

  listPublicDepts: () =>
    requestData<string[]>({ method: 'GET', url: '/api/v1/activities/crawled/depts' }),

  listSources: () =>
    requestData<CrawlSourceItem[]>({ method: 'GET', url: '/api/v1/admin/crawler/sources' }),

  createSource: (data: Record<string, unknown>) =>
    requestData<CrawlSourceItem>({ method: 'POST', url: '/api/v1/admin/crawler/sources', data }),

  updateSource: (id: number, data: Record<string, unknown>) =>
    requestData<CrawlSourceItem>({
      method: 'PUT',
      url: `/api/v1/admin/crawler/sources/${id}`,
      data
    }),

  deleteSource: (id: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/admin/crawler/sources/${id}` }),

  triggerCrawl: (sourceId?: number) =>
    requestData<CrawlTriggerReport>({
      method: 'POST',
      url: '/api/v1/admin/crawler/trigger',
      params: sourceId ? { sourceId } : undefined
    }),

  pageAdminActivities: (params: {
    page: number
    size: number
    auditStatus?: number
    sourceDept?: string
    keyword?: string
  }) =>
    requestData<PageResponse<CrawlActivityItem>>({
      method: 'GET',
      url: '/api/v1/admin/crawler/activities',
      params
    }),

  createManualActivity: (data: Record<string, unknown>) =>
    requestData<CrawlActivityItem>({
      method: 'POST',
      url: '/api/v1/admin/crawler/activities',
      data
    }),

  updateActivity: (id: number, data: Record<string, unknown>) =>
    requestData<CrawlActivityItem>({
      method: 'PUT',
      url: `/api/v1/admin/crawler/activities/${id}`,
      data
    }),

  patchActivityFlags: (id: number, data: { auditStatus?: number; isPinned?: number }) =>
    requestData<CrawlActivityItem>({
      method: 'PUT',
      url: `/api/v1/admin/crawler/activities/${id}/flags`,
      data
    }),

  deleteActivity: (id: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/admin/crawler/activities/${id}` })
}

// 6. M2 模式B：校内内部活动发布、统计打包与学生并发报名接口
export const internalEventApi = {
  pageAdminEvents: (params: {
    page: number
    size: number
    semesterCode?: string
    laborType?: string
    status?: number
    keyword?: string
  }) =>
    requestData<PageResponse<InternalEventItem>>({
      method: 'GET',
      url: '/api/v1/admin/events',
      params
    }),

  createEvent: (data: Record<string, unknown>) =>
    requestData<InternalEventItem>({ method: 'POST', url: '/api/v1/admin/events', data }),

  updateEvent: (id: number, data: Record<string, unknown>) =>
    requestData<InternalEventItem>({ method: 'PUT', url: `/api/v1/admin/events/${id}`, data }),

  updateEventStatus: (id: number, status: number) =>
    requestData<void>({ method: 'PUT', url: `/api/v1/admin/events/${id}/status`, data: { status } }),

  deleteEvent: (id: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/admin/events/${id}` }),

  getEventStats: (
    eventId: number,
    params: {
      classId?: number
      signupStatus?: number
      keyword?: string
      page: number
      size: number
    }
  ) =>
    requestData<EventStatsData>({
      method: 'GET',
      url: `/api/v1/admin/events/${eventId}/stats`,
      params
    }),

  rejectSignup: (eventId: number, signupId: number, rejectReason: string) =>
    requestData<void>({
      method: 'PUT',
      url: `/api/v1/admin/events/${eventId}/signups/${signupId}/reject`,
      data: { rejectReason }
    }),

  exportEventZip: (eventId: number, eventTitle: string) =>
    downloadBlob(`/api/v1/admin/events/${eventId}/export-zip`, `${eventTitle}_报名资料包.zip`),

  listStudentEvents: (params?: { semesterCode?: string; laborType?: string; keyword?: string }) =>
    requestData<InternalEventItem[]>({ method: 'GET', url: '/api/v1/student/events', params }),

  signupEvent: (
    eventId: number,
    data: {
      contactPhone: string
      extFormData: Record<string, string>
      attachments: SignupAttachmentItem[]
    }
  ) =>
    requestData<StudentSignupRecord>({
      method: 'POST',
      url: `/api/v1/student/events/${eventId}/signup`,
      data
    }),

  cancelSignup: (eventId: number) =>
    requestData<void>({ method: 'POST', url: `/api/v1/student/events/${eventId}/cancel` }),

  listMySignups: () =>
    requestData<StudentSignupRecord[]>({ method: 'GET', url: '/api/v1/student/events/my-signups' })
}

// 7. M2 平时图文实践记录库（学生动态追加 & 教师按班审阅）
export const practiceLogApi = {
  listStudentLogs: (params?: { semesterCode?: string; laborType?: string }) =>
    requestData<StudentLogOverview>({ method: 'GET', url: '/api/v1/student/logs', params }),

  createLog: (data: Record<string, unknown>) =>
    requestData<PracticeLogItem>({ method: 'POST', url: '/api/v1/student/logs', data }),

  appendStage: (
    logId: number,
    data: { note: string; images: string[]; appendToMainContent: boolean }
  ) =>
    requestData<PracticeLogItem>({
      method: 'POST',
      url: `/api/v1/student/logs/${logId}/stages`,
      data
    }),

  updateLog: (logId: number, data: Record<string, unknown>) =>
    requestData<PracticeLogItem>({ method: 'PUT', url: `/api/v1/student/logs/${logId}`, data }),

  deleteLog: (logId: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/student/logs/${logId}` }),

  pageTeacherLogs: (params: {
    classId?: number
    semesterCode?: string
    laborType?: string
    keyword?: string
    page: number
    size: number
  }) =>
    requestData<TeacherLogOverview>({ method: 'GET', url: '/api/v1/teacher/logs', params }),

  getTeacherLogDetail: (logId: number) =>
    requestData<PracticeLogItem>({ method: 'GET', url: `/api/v1/teacher/logs/${logId}` })
}

// 8. M3《劳动修养评价手册》模块化填报与标准 Word 导出接口
export const handbookApi = {
  getMyHandbook: (semesterCode: string) =>
    requestData<HandbookDetail>({
      method: 'GET',
      url: `/api/v1/student/handbooks/${encodeURIComponent(semesterCode)}`
    }),

  saveDraft: (semesterCode: string, data: Record<string, unknown>) =>
    requestData<HandbookDetail>({
      method: 'PUT',
      url: `/api/v1/student/handbooks/${encodeURIComponent(semesterCode)}/draft`,
      data
    }),

  importDailyLog: (
    semesterCode: string,
    data: { logId: number; targetSection: 'DAILY' | 'SERVICE' | 'PRO'; selectedImages?: string[] }
  ) =>
    requestData<HandbookDetail>({
      method: 'POST',
      url: `/api/v1/student/handbooks/${encodeURIComponent(semesterCode)}/import-log`,
      data
    }),

  normalizePunctuation: (text: string) =>
    requestData<{ normalizedText: string; remainingIssues: string[] }>({
      method: 'POST',
      url: '/api/v1/student/handbooks/normalize-punctuation',
      data: { text }
    }),

  submitHandbook: (semesterCode: string) =>
    requestData<HandbookDetail>({
      method: 'POST',
      url: `/api/v1/student/handbooks/${encodeURIComponent(semesterCode)}/submit`
    }),

  withdrawHandbook: (semesterCode: string) =>
    requestData<HandbookDetail>({
      method: 'POST',
      url: `/api/v1/student/handbooks/${encodeURIComponent(semesterCode)}/withdraw`
    }),

  exportDocxMeta: (handbookId: number) =>
    requestData<ExportDocxResult>({
      method: 'POST',
      url: `/api/v1/handbooks/${handbookId}/export-docx`
    }),

  downloadDocx: (handbookId: number, fallbackFilename: string) =>
    downloadBlob(`/api/v1/handbooks/${handbookId}/download-docx`, fallbackFilename),

  pageTeacherHandbooks: (params: {
    classId?: number
    semesterCode?: string
    submitStatus?: number
    keyword?: string
    page: number
    size: number
  }) =>
    requestData<TeacherHandbookListData>({
      method: 'GET',
      url: '/api/v1/teacher/handbooks',
      params
    }),

  getTeacherHandbookDetail: (handbookId: number) =>
    requestData<HandbookDetail>({
      method: 'GET',
      url: `/api/v1/teacher/handbooks/${handbookId}`
    }),

  gradeHandbook: (
    handbookId: number,
    data: {
      scoreTheory: number
      scoreDaily: number
      scoreService: number
      scorePro: number
      scoreValueAdded: number
      sectionComments?: Record<string, string>
      overallComment?: string
    }
  ) =>
    requestData<HandbookDetail>({
      method: 'POST',
      url: `/api/v1/teacher/handbooks/${handbookId}/grade`,
      data
    }),

  returnHandbook: (handbookId: number, returnReason: string) =>
    requestData<HandbookDetail>({
      method: 'POST',
      url: `/api/v1/teacher/handbooks/${handbookId}/return`,
      data: { returnReason }
    }),

  exportClassBatchZip: (classId: number, semesterCode: string, className: string) =>
    downloadBlob(
      `/api/v1/teacher/classes/${classId}/batch-export-zip?semesterCode=${encodeURIComponent(semesterCode)}`,
      `${className}_${semesterCode}_评价手册与成绩归档包.zip`
    )
}

// 9. M4 实践课程资源中心（教学视频外链 + 课件文档）
export const courseResourceApi = {
  listTeacherResources: (params?: { semesterCode?: string; classId?: number; resType?: string }) =>
    requestData<CourseResourceItem[]>({ method: 'GET', url: '/api/v1/teacher/resources', params }),

  createResource: (data: Record<string, unknown>) =>
    requestData<CourseResourceItem>({ method: 'POST', url: '/api/v1/teacher/resources', data }),

  updateResource: (id: number, data: Record<string, unknown>) =>
    requestData<CourseResourceItem>({ method: 'PUT', url: `/api/v1/teacher/resources/${id}`, data }),

  deleteResource: (id: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/teacher/resources/${id}` }),

  getProgress: (id: number) =>
    requestData<ResourceProgressData>({ method: 'GET', url: `/api/v1/teacher/resources/${id}/progress` }),

  listStudentResources: (params?: { semesterCode?: string; resType?: string }) =>
    requestData<CourseResourceItem[]>({ method: 'GET', url: '/api/v1/student/resources', params }),

  recordLearn: (id: number) =>
    requestData<CourseResourceItem>({ method: 'POST', url: `/api/v1/student/resources/${id}/learn` })
}

// 10. M4 活动心得征集与互动讨论组
export const discussionApi = {
  listTopics: (params: {
    semesterCode?: string
    linkedEventId?: number
    keyword?: string
    page: number
    size: number
  }) =>
    requestData<PageResponse<DiscTopicItem>>({ method: 'GET', url: '/api/v1/discussions/topics', params }),

  createTopic: (data: Record<string, unknown>) =>
    requestData<DiscTopicItem>({ method: 'POST', url: '/api/v1/discussions/topics', data }),

  updateTopic: (id: number, data: Record<string, unknown>) =>
    requestData<DiscTopicItem>({ method: 'PUT', url: `/api/v1/discussions/topics/${id}`, data }),

  deleteTopic: (id: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/discussions/topics/${id}` }),

  getParticipation: (topicId: number) =>
    requestData<TopicParticipationData>({
      method: 'GET',
      url: `/api/v1/discussions/topics/${topicId}/participation`
    }),

  listPosts: (topicId: number) =>
    requestData<DiscPostItem[]>({ method: 'GET', url: `/api/v1/discussions/topics/${topicId}/posts` }),

  createPost: (topicId: number, data: { content: string; imageUrls: string[] }) =>
    requestData<DiscPostItem>({ method: 'POST', url: `/api/v1/discussions/topics/${topicId}/posts`, data }),

  toggleLike: (postId: number) =>
    requestData<{ postId: number; liked: boolean; likeCount: number }>({
      method: 'POST',
      url: `/api/v1/discussions/posts/${postId}/like`
    }),

  createReply: (
    postId: number,
    data: { parentReplyId?: number | null; replyToUserId?: number | null; content: string }
  ) =>
    requestData<DiscReplyItem>({ method: 'POST', url: `/api/v1/discussions/posts/${postId}/replies`, data }),

  moderatePost: (
    postId: number,
    data: { isPinned?: number; isFeatured?: number; teacherComment?: string }
  ) =>
    requestData<DiscPostItem>({ method: 'PUT', url: `/api/v1/discussions/posts/${postId}/moderate`, data }),

  deletePost: (postId: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/discussions/posts/${postId}` }),

  deleteReply: (replyId: number) =>
    requestData<void>({ method: 'DELETE', url: `/api/v1/discussions/replies/${replyId}` }),

  syncPostToLog: (postId: number) =>
    requestData<PracticeLogItem>({
      method: 'POST',
      url: `/api/v1/student/discussions/posts/${postId}/sync-to-log`
    })
}

// 11. M4 学生专属年度劳动成长总结报告
export const annualReportApi = {
  getReport: (academicYear: string) =>
    requestData<AnnualReportData>({
      method: 'GET',
      url: `/api/v1/student/annual-report/${encodeURIComponent(academicYear)}`
    }),

  generateReport: (academicYear: string) =>
    requestData<AnnualReportData>({
      method: 'POST',
      url: `/api/v1/student/annual-report/${encodeURIComponent(academicYear)}/generate`
    }),

  savePoster: (academicYear: string, posterImgUrl: string) =>
    requestData<AnnualReportData>({
      method: 'PUT',
      url: `/api/v1/student/annual-report/${encodeURIComponent(academicYear)}/poster`,
      data: { posterImgUrl }
    })
}
