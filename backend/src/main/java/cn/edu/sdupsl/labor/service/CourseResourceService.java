package cn.edu.sdupsl.labor.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.common.exception.ForbiddenException;
import cn.edu.sdupsl.labor.dto.resource.ResourceSaveRequest;
import cn.edu.sdupsl.labor.entity.EduResource;
import cn.edu.sdupsl.labor.entity.EduResourceProgress;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.EduResourceMapper;
import cn.edu.sdupsl.labor.mapper.EduResourceProgressMapper;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.security.context.UserSessionContext;
import cn.edu.sdupsl.labor.vo.resource.CourseResourceVO;
import cn.edu.sdupsl.labor.vo.resource.ResourceProgressVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CourseResourceService {

    private static final Set<String> ALLOWED_FILE_EXTS = Set.of("pdf", "doc", "docx", "ppt", "pptx");
    private static final Set<String> FORBIDDEN_VIDEO_EXTS = Set.of(
            ".mp4", ".mov", ".avi", ".mkv", ".webm", ".flv", ".wmv", ".m4v", ".3gp", ".ts", ".rmvb"
    );

    private final EduResourceMapper resourceMapper;
    private final EduResourceProgressMapper progressMapper;
    private final SysClassMapper classMapper;
    private final SysUserMapper userMapper;
    private final ClassScopeHelper classScopeHelper;
    private final AdminOrgService adminOrgService;
    private final ObjectMapper objectMapper;

    public CourseResourceService(
            EduResourceMapper resourceMapper,
            EduResourceProgressMapper progressMapper,
            SysClassMapper classMapper,
            SysUserMapper userMapper,
            ClassScopeHelper classScopeHelper,
            AdminOrgService adminOrgService,
            ObjectMapper objectMapper) {
        this.resourceMapper = resourceMapper;
        this.progressMapper = progressMapper;
        this.classMapper = classMapper;
        this.userMapper = userMapper;
        this.classScopeHelper = classScopeHelper;
        this.adminOrgService = adminOrgService;
        this.objectMapper = objectMapper;
    }

    // =========================================================================
    // 1. 教师/管理员端：教学资源发布、维护与班级学习进度统计
    // =========================================================================

    public List<CourseResourceVO> listTeacherResources(String semesterCode, Long classId, String resType) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        String sem = resolveSemester(semesterCode);

        boolean isAdmin = RoleType.ADMIN.name().equals(ctx.getRoleType());
        Set<Long> allowedClassIds = null;
        if (!isAdmin) {
            allowedClassIds = new LinkedHashSet<>(classScopeHelper.getTeacherAllowedClassIds(ctx, sem));
            if (classId != null) {
                classScopeHelper.assertCanAccessClass(ctx, classId, sem);
            }
            if (allowedClassIds.isEmpty()) {
                return Collections.emptyList();
            }
        }

        LambdaQueryWrapper<EduResource> wrapper = new LambdaQueryWrapper<EduResource>()
                .eq(EduResource::getSemesterCode, sem)
                .orderByDesc(EduResource::getIsRequired)
                .orderByDesc(EduResource::getCreatedAt)
                .orderByDesc(EduResource::getId);
        if (StringUtils.hasText(resType)) {
            wrapper.eq(EduResource::getResType, resType.trim().toUpperCase(Locale.ROOT));
        }

        List<EduResource> all = resourceMapper.selectList(wrapper);
        List<EduResource> filtered = new ArrayList<>();
        for (EduResource r : all) {
            List<Long> targetIds = parseLongList(r.getTargetClassIds());
            if (!isAdmin) {
                boolean isOwner = Objects.equals(r.getTeacherId(), ctx.getUserId());
                boolean overlaps = targetIds.stream().anyMatch(allowedClassIds::contains);
                if (!isOwner && !overlaps) {
                    continue;
                }
            }
            if (classId != null && !targetIds.contains(classId)) {
                continue;
            }
            filtered.add(r);
        }
        return assembleResourceVOs(filtered, null, true);
    }

    @Transactional(rollbackFor = Exception.class)
    public CourseResourceVO createResource(ResourceSaveRequest req) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        String sem = resolveSemester(req.getSemesterCode());
        List<Long> targetClassIds = validateAndSanitizeClasses(ctx, req.getTargetClassIds(), sem);
        ValidatedMedia media = validateAndNormalizeMedia(req);

        EduResource entity = new EduResource();
        entity.setTeacherId(ctx.getUserId());
        entity.setSemesterCode(sem);
        entity.setResType(media.resType());
        entity.setTitle(req.getTitle().trim());
        entity.setDescription(trimOrNull(req.getDescription()));
        entity.setUrl(media.url());
        entity.setFileExt(media.fileExt());
        entity.setFileSize(media.fileSize());
        entity.setTargetClassIds(toJson(targetClassIds));
        entity.setIsRequired(Integer.valueOf(0).equals(req.getIsRequired()) ? 0 : 1);
        entity.setViewCount(0);
        entity.setStatus(Integer.valueOf(0).equals(req.getStatus()) ? 0 : 1);

        resourceMapper.insert(entity);
        return assembleResourceVOs(List.of(resourceMapper.selectById(entity.getId())), null, true).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public CourseResourceVO updateResource(Long id, ResourceSaveRequest req) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        EduResource existing = resourceMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "教学资源不存在");
        }
        assertCanManageResource(ctx, existing);

        String sem = StringUtils.hasText(req.getSemesterCode()) ? req.getSemesterCode().trim() : existing.getSemesterCode();
        List<Long> targetClassIds = validateAndSanitizeClasses(ctx, req.getTargetClassIds(), sem);
        ValidatedMedia media = validateAndNormalizeMedia(req);

        existing.setSemesterCode(sem);
        existing.setResType(media.resType());
        existing.setTitle(req.getTitle().trim());
        existing.setDescription(trimOrNull(req.getDescription()));
        existing.setUrl(media.url());
        existing.setFileExt(media.fileExt());
        existing.setFileSize(media.fileSize());
        existing.setTargetClassIds(toJson(targetClassIds));
        if (req.getIsRequired() != null) {
            existing.setIsRequired(req.getIsRequired() == 0 ? 0 : 1);
        }
        if (req.getStatus() != null) {
            existing.setStatus(req.getStatus() == 0 ? 0 : 1);
        }

        resourceMapper.updateById(existing);
        return assembleResourceVOs(List.of(resourceMapper.selectById(id)), null, true).get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteResource(Long id) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        EduResource existing = resourceMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "教学资源不存在");
        }
        assertCanManageResource(ctx, existing);

        progressMapper.delete(
                new LambdaQueryWrapper<EduResourceProgress>().eq(EduResourceProgress::getResourceId, id)
        );
        resourceMapper.deleteById(id);
    }

    public ResourceProgressVO getResourceProgress(Long id) {
        UserSessionContext ctx = classScopeHelper.getCurrentUserContext();
        EduResource resource = resourceMapper.selectById(id);
        if (resource == null) {
            throw new BusinessException(404, "教学资源不存在");
        }

        List<Long> targetClassIds = parseLongList(resource.getTargetClassIds());
        boolean isAdmin = RoleType.ADMIN.name().equals(ctx.getRoleType());
        List<Long> visibleClassIds;
        if (isAdmin) {
            visibleClassIds = targetClassIds;
        } else {
            List<Long> allowed = classScopeHelper.getTeacherAllowedClassIds(ctx, resource.getSemesterCode());
            visibleClassIds = targetClassIds.stream().filter(allowed::contains).toList();
            if (visibleClassIds.isEmpty() && !Objects.equals(resource.getTeacherId(), ctx.getUserId())) {
                throw new ForbiddenException("无权查看非本人授课班级的教学资源学习统计");
            }
        }

        ResourceProgressVO vo = new ResourceProgressVO();
        vo.setResourceId(resource.getId());
        vo.setResourceTitle(resource.getTitle());

        if (visibleClassIds.isEmpty()) {
            vo.setClassStats(Collections.emptyList());
            vo.setLearnedStudents(Collections.emptyList());
            vo.setUnlearnedStudents(Collections.emptyList());
            return vo;
        }

        Map<Long, String> classNameMap = classMapper.selectBatchIds(visibleClassIds).stream()
                .collect(Collectors.toMap(SysClass::getId, SysClass::getClassName, (a, b) -> a));

        List<SysUser> students = userMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                        .eq(SysUser::getStatus, 1)
                        .in(SysUser::getClassId, visibleClassIds)
                        .orderByAsc(SysUser::getClassId)
                        .orderByAsc(SysUser::getUsername)
        );

        Map<Long, EduResourceProgress> progByStuId = progressMapper.selectList(
                new LambdaQueryWrapper<EduResourceProgress>()
                        .eq(EduResourceProgress::getResourceId, id)
                        .in(EduResourceProgress::getClassId, visibleClassIds)
        ).stream().collect(Collectors.toMap(EduResourceProgress::getStudentId, Function.identity(), (a, b) -> a));

        List<ResourceProgressVO.StudentProgressItem> learnedList = new ArrayList<>();
        List<ResourceProgressVO.StudentProgressItem> unlearnedList = new ArrayList<>();
        Map<Long, Integer> totalByClass = new HashMap<>();
        Map<Long, Integer> learnedByClass = new HashMap<>();

        for (SysUser stu : students) {
            Long cid = stu.getClassId();
            totalByClass.merge(cid, 1, Integer::sum);

            ResourceProgressVO.StudentProgressItem item = new ResourceProgressVO.StudentProgressItem();
            item.setStudentId(stu.getId());
            item.setUsername(stu.getUsername());
            item.setRealName(stu.getRealName());
            item.setClassId(cid);
            item.setClassName(classNameMap.getOrDefault(cid, ""));

            EduResourceProgress prog = progByStuId.get(stu.getId());
            if (prog != null) {
                item.setViewTimes(prog.getViewTimes() != null ? prog.getViewTimes() : 1);
                item.setFirstLearnedAt(prog.getFirstLearnedAt());
                item.setLastLearnedAt(prog.getLastLearnedAt());
                learnedList.add(item);
                learnedByClass.merge(cid, 1, Integer::sum);
            } else {
                item.setViewTimes(0);
                unlearnedList.add(item);
            }
        }

        List<ResourceProgressVO.ClassProgressItem> classStats = new ArrayList<>();
        for (Long cid : visibleClassIds) {
            int tot = totalByClass.getOrDefault(cid, 0);
            int lrn = learnedByClass.getOrDefault(cid, 0);
            ResourceProgressVO.ClassProgressItem cs = new ResourceProgressVO.ClassProgressItem();
            cs.setClassId(cid);
            cs.setClassName(classNameMap.getOrDefault(cid, "班级#" + cid));
            cs.setTotalStudents(tot);
            cs.setLearnedStudents(lrn);
            cs.setCompletionRate(tot > 0 ? Math.round(lrn * 1000.0 / tot) / 10.0 : 0.0);
            classStats.add(cs);
        }

        int total = students.size();
        int learned = learnedList.size();
        vo.setTotalTargetStudents(total);
        vo.setLearnedCount(learned);
        vo.setUnlearnedCount(total - learned);
        vo.setCompletionRate(total > 0 ? Math.round(learned * 1000.0 / total) / 10.0 : 0.0);
        vo.setClassStats(classStats);
        vo.setLearnedStudents(learnedList);
        vo.setUnlearnedStudents(unlearnedList);
        return vo;
    }

    // =========================================================================
    // 2. 学生端：查看本班教学资源与学习打卡
    // =========================================================================

    public List<CourseResourceVO> listStudentResources(String semesterCode, String resType) {
        Long studentId = StpUtil.getLoginIdAsLong();
        SysUser student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            return Collections.emptyList();
        }
        String sem = resolveSemester(semesterCode);

        LambdaQueryWrapper<EduResource> wrapper = new LambdaQueryWrapper<EduResource>()
                .eq(EduResource::getSemesterCode, sem)
                .eq(EduResource::getStatus, 1)
                .orderByDesc(EduResource::getIsRequired)
                .orderByDesc(EduResource::getCreatedAt)
                .orderByDesc(EduResource::getId);
        if (StringUtils.hasText(resType)) {
            wrapper.eq(EduResource::getResType, resType.trim().toUpperCase(Locale.ROOT));
        }

        List<EduResource> matched = new ArrayList<>();
        for (EduResource r : resourceMapper.selectList(wrapper)) {
            if (parseLongList(r.getTargetClassIds()).contains(student.getClassId())) {
                matched.add(r);
            }
        }
        return assembleResourceVOs(matched, studentId, false);
    }

    @Transactional(rollbackFor = Exception.class)
    public CourseResourceVO recordStudentLearn(Long resourceId) {
        Long studentId = StpUtil.getLoginIdAsLong();
        SysUser student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            throw new BusinessException("学生账号缺少班级信息");
        }
        EduResource resource = resourceMapper.selectById(resourceId);
        if (resource == null || !Integer.valueOf(1).equals(resource.getStatus())) {
            throw new BusinessException(404, "教学资源不存在或已下架");
        }
        List<Long> targetClassIds = parseLongList(resource.getTargetClassIds());
        if (!targetClassIds.contains(student.getClassId())) {
            throw new ForbiddenException("无权访问非本人所在班级的教学资源");
        }

        LocalDateTime now = LocalDateTime.now();
        EduResourceProgress existing = progressMapper.selectOne(
                new LambdaQueryWrapper<EduResourceProgress>()
                        .eq(EduResourceProgress::getResourceId, resourceId)
                        .eq(EduResourceProgress::getStudentId, studentId)
        );
        if (existing == null) {
            EduResourceProgress prog = new EduResourceProgress();
            prog.setResourceId(resourceId);
            prog.setStudentId(studentId);
            prog.setClassId(student.getClassId());
            prog.setViewTimes(1);
            prog.setFirstLearnedAt(now);
            prog.setLastLearnedAt(now);
            progressMapper.insert(prog);
        } else {
            existing.setViewTimes((existing.getViewTimes() != null ? existing.getViewTimes() : 0) + 1);
            existing.setLastLearnedAt(now);
            progressMapper.updateById(existing);
        }

        resource.setViewCount((resource.getViewCount() != null ? resource.getViewCount() : 0) + 1);
        resourceMapper.updateById(resource);

        return assembleResourceVOs(List.of(resourceMapper.selectById(resourceId)), studentId, false).get(0);
    }

    // =========================================================================
    // 3. 媒体零视频校验、班级权限校验与 VO 聚合
    // =========================================================================

    private record ValidatedMedia(String resType, String url, String fileExt, long fileSize) {}

    private ValidatedMedia validateAndNormalizeMedia(ResourceSaveRequest req) {
        String type = req.getResType() != null ? req.getResType().trim().toUpperCase(Locale.ROOT) : "";
        String url = req.getUrl() != null ? req.getUrl().trim() : "";
        if (!StringUtils.hasText(url)) {
            throw new BusinessException("资源 URL 不能为空");
        }

        String lowerUrl = url.toLowerCase(Locale.ROOT);
        int qIdx = lowerUrl.indexOf('?');
        String cleanPath = qIdx >= 0 ? lowerUrl.substring(0, qIdx) : lowerUrl;
        for (String vExt : FORBIDDEN_VIDEO_EXTS) {
            if (cleanPath.endsWith(vExt)) {
                throw new BusinessException("平台严禁上传、存储或直链原始视频文件（" + vExt + "），教学视频仅支持外部课程平台网页链接");
            }
        }

        if ("VIDEO_LINK".equals(type)) {
            if (!lowerUrl.startsWith("http://") && !lowerUrl.startsWith("https://")) {
                throw new BusinessException("外部教学视频链接必须以 http:// 或 https:// 开头");
            }
            return new ValidatedMedia("VIDEO_LINK", url, null, 0L);
        }

        if ("FILE".equals(type)) {
            String ext = StringUtils.hasText(req.getFileExt())
                    ? req.getFileExt().trim().toLowerCase(Locale.ROOT).replace(".", "")
                    : extractExtFromPath(cleanPath);
            if (!ALLOWED_FILE_EXTS.contains(ext)) {
                throw new BusinessException("课件文档仅支持 pdf / doc / docx / ppt / pptx 格式，当前格式不合规");
            }
            long size = req.getFileSize() != null && req.getFileSize() >= 0 ? req.getFileSize() : 0L;
            return new ValidatedMedia("FILE", url, ext, size);
        }

        throw new BusinessException("资源类型仅支持 VIDEO_LINK（外部视频链接）或 FILE（文档课件）");
    }

    private List<Long> validateAndSanitizeClasses(UserSessionContext ctx, List<Long> rawIds, String semesterCode) {
        if (rawIds == null || rawIds.isEmpty()) {
            throw new BusinessException("请至少选择一个目标授课班级");
        }
        Set<Long> unique = new LinkedHashSet<>();
        for (Long cid : rawIds) {
            if (cid == null) continue;
            classScopeHelper.assertCanAccessClass(ctx, cid, semesterCode);
            unique.add(cid);
        }
        if (unique.isEmpty()) {
            throw new BusinessException("目标授课班级列表不能为空");
        }
        return new ArrayList<>(unique);
    }

    private void assertCanManageResource(UserSessionContext ctx, EduResource resource) {
        if (RoleType.ADMIN.name().equals(ctx.getRoleType())) {
            return;
        }
        if (!Objects.equals(resource.getTeacherId(), ctx.getUserId())) {
            throw new ForbiddenException("仅允许操作本人发布的教学资源");
        }
    }

    private List<CourseResourceVO> assembleResourceVOs(
            List<EduResource> list, Long studentId, boolean includeClassProgressStats) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> teacherIds = list.stream().map(EduResource::getTeacherId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> teacherNameMap = teacherIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(teacherIds).stream()
                .collect(Collectors.toMap(SysUser::getId, SysUser::getRealName, (a, b) -> a));

        Set<Long> allClassIds = new LinkedHashSet<>();
        Map<Long, List<Long>> targetIdsByRes = new HashMap<>();
        for (EduResource r : list) {
            List<Long> cids = parseLongList(r.getTargetClassIds());
            targetIdsByRes.put(r.getId(), cids);
            allClassIds.addAll(cids);
        }
        Map<Long, String> classNameMap = allClassIds.isEmpty() ? Collections.emptyMap()
                : classMapper.selectBatchIds(allClassIds).stream()
                .collect(Collectors.toMap(SysClass::getId, SysClass::getClassName, (a, b) -> a));

        List<Long> resIds = list.stream().map(EduResource::getId).toList();

        // 学生本人学习状态
        Map<Long, EduResourceProgress> myProgMap = Collections.emptyMap();
        if (studentId != null) {
            myProgMap = progressMapper.selectList(
                    new LambdaQueryWrapper<EduResourceProgress>()
                            .eq(EduResourceProgress::getStudentId, studentId)
                            .in(EduResourceProgress::getResourceId, resIds)
            ).stream().collect(Collectors.toMap(EduResourceProgress::getResourceId, Function.identity(), (a, b) -> a));
        }

        // 教师端班级人数与已学人数统计
        Map<Long, Long> stuCountByClass = Collections.emptyMap();
        Map<Long, Set<Long>> learnedStuIdsByRes = new HashMap<>();
        if (includeClassProgressStats && !allClassIds.isEmpty()) {
            stuCountByClass = userMapper.selectList(
                    new LambdaQueryWrapper<SysUser>()
                            .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                            .eq(SysUser::getStatus, 1)
                            .in(SysUser::getClassId, allClassIds)
                            .select(SysUser::getClassId)
            ).stream().collect(Collectors.groupingBy(SysUser::getClassId, Collectors.counting()));

            List<EduResourceProgress> allProgs = progressMapper.selectList(
                    new LambdaQueryWrapper<EduResourceProgress>()
                            .in(EduResourceProgress::getResourceId, resIds)
            );
            for (EduResourceProgress p : allProgs) {
                learnedStuIdsByRes.computeIfAbsent(p.getResourceId(), k -> new LinkedHashSet<>()).add(p.getStudentId());
            }
        }

        List<CourseResourceVO> vos = new ArrayList<>(list.size());
        for (EduResource r : list) {
            List<Long> cids = targetIdsByRes.getOrDefault(r.getId(), Collections.emptyList());
            CourseResourceVO vo = new CourseResourceVO();
            vo.setId(r.getId());
            vo.setTeacherId(r.getTeacherId());
            vo.setTeacherName(teacherNameMap.getOrDefault(r.getTeacherId(), "任课教师"));
            vo.setSemesterCode(r.getSemesterCode());
            vo.setResType(r.getResType());
            vo.setTitle(r.getTitle());
            vo.setDescription(r.getDescription());
            vo.setUrl(r.getUrl());
            vo.setFileExt(r.getFileExt());
            vo.setFileSize(r.getFileSize());
            vo.setTargetClassIds(cids);
            vo.setTargetClassNames(cids.stream().map(id -> classNameMap.getOrDefault(id, "班级#" + id)).toList());
            vo.setIsRequired(r.getIsRequired());
            vo.setViewCount(r.getViewCount());
            vo.setStatus(r.getStatus());
            vo.setCreatedAt(r.getCreatedAt());
            vo.setUpdatedAt(r.getUpdatedAt());

            if (studentId != null) {
                EduResourceProgress mp = myProgMap.get(r.getId());
                vo.setLearned(mp != null);
                vo.setMyViewTimes(mp != null ? mp.getViewTimes() : 0);
                vo.setLastLearnedAt(mp != null ? mp.getLastLearnedAt() : null);
            }
            if (includeClassProgressStats) {
                int totalStu = 0;
                for (Long cid : cids) {
                    totalStu += stuCountByClass.getOrDefault(cid, 0L).intValue();
                }
                vo.setTotalTargetStudents(totalStu);
                vo.setLearnedStudentCount(learnedStuIdsByRes.getOrDefault(r.getId(), Collections.emptySet()).size());
            }
            vos.add(vo);
        }
        return vos;
    }

    private String resolveSemester(String semesterCode) {
        return StringUtils.hasText(semesterCode) ? semesterCode.trim() : adminOrgService.getCurrentSemesterCode();
    }

    private String extractExtFromPath(String cleanPath) {
        int dot = cleanPath.lastIndexOf('.');
        if (dot < 0 || dot == cleanPath.length() - 1) return "";
        return cleanPath.substring(dot + 1).trim();
    }

    private List<Long> parseLongList(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            throw new BusinessException("JSON 序列化失败: " + e.getMessage());
        }
    }

    private String trimOrNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
