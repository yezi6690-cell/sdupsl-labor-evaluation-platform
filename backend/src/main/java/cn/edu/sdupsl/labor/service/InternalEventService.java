package cn.edu.sdupsl.labor.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.common.enums.LaborType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.common.exception.ForbiddenException;
import cn.edu.sdupsl.labor.common.lock.DistributedLockHelper;
import cn.edu.sdupsl.labor.dto.event.ExtFormFieldDTO;
import cn.edu.sdupsl.labor.dto.event.InternalEventSaveRequest;
import cn.edu.sdupsl.labor.dto.event.SignupAttachmentDTO;
import cn.edu.sdupsl.labor.dto.event.StudentSignupRequest;
import cn.edu.sdupsl.labor.entity.ActInternalEvent;
import cn.edu.sdupsl.labor.entity.ActInternalSignup;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysDepartment;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.ActInternalEventMapper;
import cn.edu.sdupsl.labor.mapper.ActInternalSignupMapper;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysDepartmentMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.vo.event.EventStatsVO;
import cn.edu.sdupsl.labor.vo.event.InternalEventVO;
import cn.edu.sdupsl.labor.vo.event.StudentSignupRecordVO;
import cn.idev.excel.FastExcel;
import cn.idev.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class InternalEventService {

    private static final Logger log = LoggerFactory.getLogger(InternalEventService.class);
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Set<String> VALID_FIELD_TYPES = Set.of("TEXT", "SELECT", "FILE");

    private final ActInternalEventMapper eventMapper;
    private final ActInternalSignupMapper signupMapper;
    private final SysUserMapper userMapper;
    private final SysClassMapper classMapper;
    private final SysDepartmentMapper departmentMapper;
    private final AdminOrgService adminOrgService;
    private final MinioFileService minioFileService;
    private final DistributedLockHelper lockHelper;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;

    public InternalEventService(
            ActInternalEventMapper eventMapper,
            ActInternalSignupMapper signupMapper,
            SysUserMapper userMapper,
            SysClassMapper classMapper,
            SysDepartmentMapper departmentMapper,
            AdminOrgService adminOrgService,
            MinioFileService minioFileService,
            DistributedLockHelper lockHelper,
            TransactionTemplate transactionTemplate,
            ObjectMapper objectMapper) {
        this.eventMapper = eventMapper;
        this.signupMapper = signupMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.departmentMapper = departmentMapper;
        this.adminOrgService = adminOrgService;
        this.minioFileService = minioFileService;
        this.lockHelper = lockHelper;
        this.transactionTemplate = transactionTemplate;
        this.objectMapper = objectMapper;
    }

    // =========================================================================
    // 1. 管理员端：内部活动发布、编辑、分页、统计与驳回
    // =========================================================================

    public PageResponse<InternalEventVO> pageAdminEvents(
            long page, long size, String semesterCode, String laborType, Integer status, String keyword) {
        LambdaQueryWrapper<ActInternalEvent> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(semesterCode)) {
            wrapper.eq(ActInternalEvent::getSemesterCode, semesterCode.trim());
        }
        if (StringUtils.hasText(laborType)) {
            wrapper.eq(ActInternalEvent::getLaborType, laborType.trim().toUpperCase(Locale.ROOT));
        }
        if (status != null) {
            wrapper.eq(ActInternalEvent::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(ActInternalEvent::getTitle, kw)
                    .or()
                    .like(ActInternalEvent::getLocation, kw));
        }
        wrapper.orderByDesc(ActInternalEvent::getId);

        Page<ActInternalEvent> mpPage = eventMapper.selectPage(new Page<>(page, size), wrapper);
        Map<Long, String> classNameMap = loadClassNameMap();
        List<InternalEventVO> vos = mpPage.getRecords().stream()
                .map(e -> toEventVO(e, classNameMap, null))
                .toList();
        return new PageResponse<>(mpPage.getTotal(), mpPage.getCurrent(), mpPage.getSize(), vos);
    }

    @Transactional(rollbackFor = Exception.class)
    public InternalEventVO createEvent(InternalEventSaveRequest req) {
        validateEventPayload(req);
        String semCode = StringUtils.hasText(req.getSemesterCode())
                ? req.getSemesterCode().trim()
                : adminOrgService.getCurrentSemesterCode();

        ActInternalEvent entity = new ActInternalEvent();
        entity.setPublisherId(StpUtil.getLoginIdAsLong());
        entity.setSemesterCode(semCode);
        applyEventFields(entity, req);
        entity.setCurrentCount(0);
        eventMapper.insert(entity);
        return toEventVO(eventMapper.selectById(entity.getId()), loadClassNameMap(), null);
    }

    @Transactional(rollbackFor = Exception.class)
    public InternalEventVO updateEvent(Long id, InternalEventSaveRequest req) {
        ActInternalEvent existing = eventMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "校内实践活动不存在");
        }
        validateEventPayload(req);
        if (req.getMaxQuota() != null && req.getMaxQuota() > 0
                && existing.getCurrentCount() != null && req.getMaxQuota() < existing.getCurrentCount()) {
            throw new BusinessException("人数上限不能小于当前已报名人数（" + existing.getCurrentCount() + "）");
        }
        if (StringUtils.hasText(req.getSemesterCode())) {
            existing.setSemesterCode(req.getSemesterCode().trim());
        }
        applyEventFields(existing, req);
        eventMapper.updateById(existing);
        return toEventVO(eventMapper.selectById(id), loadClassNameMap(), null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateEventStatus(Long id, Integer status) {
        ActInternalEvent existing = eventMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "校内实践活动不存在");
        }
        if (status == null || (status != 0 && status != 1 && status != 2)) {
            throw new BusinessException("活动状态非法（仅支持 0-草稿 / 1-已发布 / 2-已关闭）");
        }
        existing.setStatus(status);
        eventMapper.updateById(existing);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteEvent(Long id) {
        ActInternalEvent existing = eventMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "校内实践活动不存在");
        }
        long activeSignups = signupMapper.selectCount(
                new LambdaQueryWrapper<ActInternalSignup>()
                        .eq(ActInternalSignup::getEventId, id)
                        .eq(ActInternalSignup::getSignupStatus, 1)
        );
        if (activeSignups > 0) {
            throw new BusinessException("该活动已有 " + activeSignups + " 名有效报名学生，请先关闭活动或驳回后再删除");
        }
        signupMapper.delete(new LambdaQueryWrapper<ActInternalSignup>().eq(ActInternalSignup::getEventId, id));
        eventMapper.deleteById(id);
    }

    public EventStatsVO getEventStats(
            Long eventId, Long classId, Integer signupStatus, String keyword, long page, long size) {
        ActInternalEvent event = eventMapper.selectById(eventId);
        if (event == null) {
            throw new BusinessException(404, "校内实践活动不存在");
        }

        List<ActInternalSignup> allSignups = signupMapper.selectList(
                new LambdaQueryWrapper<ActInternalSignup>()
                        .eq(ActInternalSignup::getEventId, eventId)
                        .orderByDesc(ActInternalSignup::getId)
        );

        Map<Long, SysDepartment> deptMap = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysDepartment::getId, Function.identity()));
        Map<Long, SysClass> classMap = classMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysClass::getId, Function.identity()));

        Set<Long> studentIds = allSignups.stream().map(ActInternalSignup::getStudentId).collect(Collectors.toSet());
        Map<Long, SysUser> userMap = studentIds.isEmpty()
                ? Collections.emptyMap()
                : userMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));

        // 按学院、班级统计有效报名人数分布（供 ECharts 看板展示）
        Map<String, Long> deptCounts = new LinkedHashMap<>();
        Map<String, Long> classCounts = new LinkedHashMap<>();
        long validCount = 0;

        for (ActInternalSignup s : allSignups) {
            if (!Objects.equals(s.getSignupStatus(), 1)) {
                continue;
            }
            validCount++;
            SysClass sc = classMap.get(s.getClassId());
            String clsName = sc != null ? sc.getClassName() : ("班级#" + s.getClassId());
            String deptName = (sc != null && deptMap.containsKey(sc.getDeptId()))
                    ? deptMap.get(sc.getDeptId()).getDeptName()
                    : "未分配学院";
            deptCounts.merge(deptName, 1L, Long::sum);
            classCounts.merge(clsName, 1L, Long::sum);
        }

        List<EventStatsVO.SignupDetailVO> filtered = new ArrayList<>();
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        for (ActInternalSignup s : allSignups) {
            if (classId != null && !Objects.equals(s.getClassId(), classId)) {
                continue;
            }
            if (signupStatus != null && !Objects.equals(s.getSignupStatus(), signupStatus)) {
                continue;
            }
            SysUser stu = userMap.get(s.getStudentId());
            if (kw != null) {
                String uName = stu != null && stu.getUsername() != null ? stu.getUsername().toLowerCase(Locale.ROOT) : "";
                String rName = stu != null && stu.getRealName() != null ? stu.getRealName().toLowerCase(Locale.ROOT) : "";
                String phone = s.getContactPhone() != null ? s.getContactPhone().toLowerCase(Locale.ROOT) : "";
                if (!uName.contains(kw) && !rName.contains(kw) && !phone.contains(kw)) {
                    continue;
                }
            }
            filtered.add(toSignupDetailVO(s, stu, classMap.get(s.getClassId()), deptMap));
        }

        int fromIdx = (int) Math.min((page - 1) * size, filtered.size());
        int toIdx = (int) Math.min(fromIdx + size, filtered.size());
        List<EventStatsVO.SignupDetailVO> pageSlice = filtered.subList(fromIdx, toIdx);

        Map<Long, String> classNameMap = classMap.values().stream()
                .collect(Collectors.toMap(SysClass::getId, SysClass::getClassName));

        EventStatsVO stats = new EventStatsVO();
        stats.setEvent(toEventVO(event, classNameMap, null));
        stats.setValidSignupCount(validCount);
        int maxQ = event.getMaxQuota() == null ? 0 : event.getMaxQuota();
        stats.setMaxQuota(maxQ);
        stats.setRemainingQuota(maxQ > 0 ? Math.max(0, maxQ - (int) validCount) : null);
        stats.setDeptDistribution(deptCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new EventStatsVO.NameCountItem(e.getKey(), e.getValue()))
                .toList());
        stats.setClassDistribution(classCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new EventStatsVO.NameCountItem(e.getKey(), e.getValue()))
                .toList());
        stats.setSignups(new PageResponse<>(filtered.size(), page, size, pageSlice));
        return stats;
    }

    /**
     * 管理员驳回报名并原子释放 1 个活动名额
     */
    public void rejectSignup(Long eventId, Long signupId, String rejectReason) {
        if (!StringUtils.hasText(rejectReason)) {
            throw new BusinessException("请填写驳回原因");
        }
        String lockKey = "lock:event:signup:" + eventId;
        lockHelper.executeWithLock(lockKey, 10, () -> transactionTemplate.execute(status -> {
            ActInternalSignup signup = signupMapper.selectById(signupId);
            if (signup == null || !Objects.equals(signup.getEventId(), eventId)) {
                throw new BusinessException(404, "报名记录不存在");
            }
            if (!Objects.equals(signup.getSignupStatus(), 1)) {
                throw new BusinessException("该报名记录当前不是有效已报名状态，无法重复驳回");
            }
            signup.setSignupStatus(3);
            signup.setRejectReason(rejectReason.trim());
            signupMapper.updateById(signup);
            eventMapper.decrementQuotaAtomic(eventId);
            return null;
        }));
    }

    // =========================================================================
    // 2. 一键打包导出 ZIP（FastExcel 动态表头汇总表 + 重命名后的 MinIO 附件材料）
    // =========================================================================

    public String getEventZipFilename(Long eventId) {
        ActInternalEvent event = eventMapper.selectById(eventId);
        if (event == null) {
            throw new BusinessException(404, "校内实践活动不存在");
        }
        return sanitizeFilename(event.getTitle()) + "_报名资料包.zip";
    }

    public void exportEventZip(Long eventId, OutputStream outputStream) throws IOException {
        ActInternalEvent event = eventMapper.selectById(eventId);
        if (event == null) {
            throw new BusinessException(404, "校内实践活动不存在");
        }

        List<ExtFormFieldDTO> schema = parseSchema(event.getExtFormSchema());
        Map<String, String> fieldLabelMap = new LinkedHashMap<>();
        for (ExtFormFieldDTO f : schema) {
            fieldLabelMap.put(f.getFieldKey(), f.getLabel());
        }

        List<ActInternalSignup> validSignups = signupMapper.selectList(
                new LambdaQueryWrapper<ActInternalSignup>()
                        .eq(ActInternalSignup::getEventId, eventId)
                        .eq(ActInternalSignup::getSignupStatus, 1)
                        .orderByAsc(ActInternalSignup::getCreatedAt)
                        .orderByAsc(ActInternalSignup::getId)
        );

        Map<Long, SysDepartment> deptMap = departmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysDepartment::getId, Function.identity()));
        Map<Long, SysClass> classMap = classMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysClass::getId, Function.identity()));
        Set<Long> studentIds = validSignups.stream().map(ActInternalSignup::getStudentId).collect(Collectors.toSet());
        Map<Long, SysUser> userMap = studentIds.isEmpty()
                ? Collections.emptyMap()
                : userMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));

        // 1. 使用 FastExcel 构建动态表头报名汇总表
        List<List<String>> headList = new ArrayList<>();
        headList.add(List.of("序号"));
        headList.add(List.of("学号"));
        headList.add(List.of("姓名"));
        headList.add(List.of("学院"));
        headList.add(List.of("专业班级"));
        headList.add(List.of("联系电话"));
        headList.add(List.of("报名时间"));
        for (ExtFormFieldDTO field : schema) {
            headList.add(List.of(field.getLabel()));
        }

        List<List<Object>> excelRows = new ArrayList<>(validSignups.size());
        int seq = 1;
        for (ActInternalSignup signup : validSignups) {
            SysUser stu = userMap.get(signup.getStudentId());
            SysClass sc = classMap.get(signup.getClassId());
            String deptName = (sc != null && deptMap.containsKey(sc.getDeptId()))
                    ? deptMap.get(sc.getDeptId()).getDeptName() : "";
            String majorClass = sc != null ? (sc.getMajorName() + " / " + sc.getClassName()) : "";
            Map<String, String> extMap = parseExtData(signup.getExtFormData());
            List<SignupAttachmentDTO> atts = parseAttachments(signup.getAttachmentUrls());

            List<Object> row = new ArrayList<>();
            row.add(seq++);
            row.add(stu != null ? stu.getUsername() : "");
            row.add(stu != null ? stu.getRealName() : "");
            row.add(deptName);
            row.add(majorClass);
            row.add(signup.getContactPhone() != null ? signup.getContactPhone() : "");
            row.add(signup.getCreatedAt() != null ? signup.getCreatedAt().format(DT_FMT) : "");

            for (ExtFormFieldDTO field : schema) {
                if ("FILE".equalsIgnoreCase(field.getFieldType())) {
                    String names = atts.stream()
                            .filter(a -> Objects.equals(field.getFieldKey(), a.getFieldKey()))
                            .map(SignupAttachmentDTO::getOriginalName)
                            .collect(Collectors.joining("、"));
                    row.add(names);
                } else {
                    row.add(extMap.getOrDefault(field.getFieldKey(), ""));
                }
            }
            excelRows.add(row);
        }

        ByteArrayOutputStream excelBaos = new ByteArrayOutputStream();
        FastExcel.write(excelBaos)
                .head(headList)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .sheet("报名汇总表")
                .doWrite(excelRows);

        String safeTitle = sanitizeFilename(event.getTitle());
        Set<String> usedZipEntries = new HashSet<>();

        try (ZipOutputStream zos = new ZipOutputStream(outputStream)) {
            // 写入根目录 Excel 汇总表
            String excelEntryName = safeTitle + "_报名汇总表.xlsx";
            zos.putNextEntry(new ZipEntry(excelEntryName));
            zos.write(excelBaos.toByteArray());
            zos.closeEntry();
            usedZipEntries.add(excelEntryName);

            // 流式打包所有学生的 MinIO 附件材料
            for (ActInternalSignup signup : validSignups) {
                List<SignupAttachmentDTO> atts = parseAttachments(signup.getAttachmentUrls());
                if (atts.isEmpty()) {
                    continue;
                }
                SysUser stu = userMap.get(signup.getStudentId());
                SysClass sc = classMap.get(signup.getClassId());
                String className = sanitizeFilename(sc != null ? sc.getClassName() : ("班级" + signup.getClassId()));
                String stuNo = sanitizeFilename(stu != null ? stu.getUsername() : String.valueOf(signup.getStudentId()));
                String realName = sanitizeFilename(stu != null ? stu.getRealName() : "未知");

                for (SignupAttachmentDTO att : atts) {
                    String objectKey = minioFileService.resolveObjectKey(att.getObjectKey(), att.getUrl());
                    if (!StringUtils.hasText(objectKey)) {
                        continue;
                    }
                    String fieldLabel = sanitizeFilename(
                            fieldLabelMap.getOrDefault(att.getFieldKey(),
                                    StringUtils.hasText(att.getFieldKey()) ? att.getFieldKey() : "附件"));
                    String origName = sanitizeFilename(
                            StringUtils.hasText(att.getOriginalName()) ? att.getOriginalName() : "attachment.bin");
                    String basePath = "附件材料/" + className + "_" + stuNo + "_" + realName + "_" + fieldLabel + "_" + origName;
                    String uniquePath = deduplicateZipPath(basePath, usedZipEntries);

                    try (InputStream fileIn = minioFileService.readObjectStream(objectKey)) {
                        zos.putNextEntry(new ZipEntry(uniquePath));
                        fileIn.transferTo(zos);
                        zos.closeEntry();
                        usedZipEntries.add(uniquePath);
                    } catch (Exception ex) {
                        log.warn("Skipped unreadable MinIO attachment objectKey={} in event zip: {}",
                                objectKey, ex.getMessage());
                    }
                }
            }
            zos.finish();
        }
    }

    // =========================================================================
    // 3. 学生端：可见活动查询、分布式锁防超卖报名、取消报名与我的报名
    // =========================================================================

    public List<InternalEventVO> listVisibleEventsForStudent(String semesterCode, String laborType, String keyword) {
        Long studentId = StpUtil.getLoginIdAsLong();
        SysUser student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            return Collections.emptyList();
        }
        Long stuClassId = student.getClassId();

        LambdaQueryWrapper<ActInternalEvent> wrapper = new LambdaQueryWrapper<ActInternalEvent>()
                .eq(ActInternalEvent::getStatus, 1);
        if (StringUtils.hasText(semesterCode)) {
            wrapper.eq(ActInternalEvent::getSemesterCode, semesterCode.trim());
        }
        if (StringUtils.hasText(laborType)) {
            wrapper.eq(ActInternalEvent::getLaborType, laborType.trim().toUpperCase(Locale.ROOT));
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(ActInternalEvent::getTitle, kw)
                    .or()
                    .like(ActInternalEvent::getLocation, kw));
        }
        wrapper.orderByDesc(ActInternalEvent::getId);

        List<ActInternalEvent> published = eventMapper.selectList(wrapper);
        Map<Long, ActInternalSignup> mySignupMap = signupMapper.selectList(
                new LambdaQueryWrapper<ActInternalSignup>().eq(ActInternalSignup::getStudentId, studentId)
        ).stream().collect(Collectors.toMap(ActInternalSignup::getEventId, Function.identity(), (a, b) -> a));

        Map<Long, String> classNameMap = loadClassNameMap();
        List<InternalEventVO> visible = new ArrayList<>();
        for (ActInternalEvent e : published) {
            List<Long> scopeIds = parseScopeClassIds(e.getScopeClassIds());
            if (!scopeIds.isEmpty() && !scopeIds.contains(stuClassId)) {
                continue;
            }
            visible.add(toEventVO(e, classNameMap, mySignupMap.get(e.getId())));
        }
        return visible;
    }

    public StudentSignupRecordVO signupEvent(Long eventId, StudentSignupRequest req) {
        Long studentId = StpUtil.getLoginIdAsLong();
        SysUser student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            throw new BusinessException("学生档案缺少所属行政班级，无法报名");
        }

        String lockKey = "lock:event:signup:" + eventId;
        return lockHelper.executeWithLock(lockKey, 10, () -> transactionTemplate.execute(status -> {
            ActInternalEvent event = eventMapper.selectById(eventId);
            if (event == null) {
                throw new BusinessException(404, "目标实践活动不存在");
            }
            if (!Objects.equals(event.getStatus(), 1)) {
                throw new BusinessException("该活动暂未发布或已下架，无法报名");
            }
            if (event.getSignupDeadline() != null && LocalDateTime.now().isAfter(event.getSignupDeadline())) {
                throw new BusinessException("已超过活动报名截止时间");
            }

            List<Long> scopeIds = parseScopeClassIds(event.getScopeClassIds());
            if (!scopeIds.isEmpty() && !scopeIds.contains(student.getClassId())) {
                throw new ForbiddenException("该活动仅面向指定行政班级开放，您所在班级暂不可报名");
            }

            // 校验动态扩展必填字段
            List<ExtFormFieldDTO> schema = parseSchema(event.getExtFormSchema());
            Map<String, String> extData = req.getExtFormData() != null ? req.getExtFormData() : new HashMap<>();
            List<SignupAttachmentDTO> atts = req.getAttachments() != null ? req.getAttachments() : Collections.emptyList();
            validateRequiredExtFields(schema, extData, atts);

            // 检查是否已有记录（兼容取消后重报，避免触发 uk_event_student 冲突）
            ActInternalSignup existing = signupMapper.selectOne(
                    new LambdaQueryWrapper<ActInternalSignup>()
                            .eq(ActInternalSignup::getEventId, eventId)
                            .eq(ActInternalSignup::getStudentId, studentId)
            );
            if (existing != null && Objects.equals(existing.getSignupStatus(), 1)) {
                throw new BusinessException("您已成功报名该活动，请勿重复提交");
            }

            // 数据库条件原子递增名额防超卖
            int updated = eventMapper.incrementQuotaAtomic(eventId);
            if (updated == 0) {
                throw new BusinessException("手慢了，活动名额已满");
            }

            String extDataJson = toJson(extData);
            String attJson = toJson(atts);
            if (existing != null) {
                existing.setClassId(student.getClassId());
                existing.setContactPhone(req.getContactPhone().trim());
                existing.setExtFormData(extDataJson);
                existing.setAttachmentUrls(attJson);
                existing.setSignupStatus(1);
                existing.setRejectReason(null);
                signupMapper.updateById(existing);
                return toStudentSignupRecordVO(signupMapper.selectById(existing.getId()), event);
            } else {
                ActInternalSignup record = new ActInternalSignup();
                record.setEventId(eventId);
                record.setStudentId(studentId);
                record.setClassId(student.getClassId());
                record.setContactPhone(req.getContactPhone().trim());
                record.setExtFormData(extDataJson);
                record.setAttachmentUrls(attJson);
                record.setSignupStatus(1);
                signupMapper.insert(record);
                return toStudentSignupRecordVO(signupMapper.selectById(record.getId()), event);
            }
        }));
    }

    public void cancelSignup(Long eventId) {
        Long studentId = StpUtil.getLoginIdAsLong();
        String lockKey = "lock:event:signup:" + eventId;
        lockHelper.executeWithLock(lockKey, 10, () -> transactionTemplate.execute(status -> {
            ActInternalEvent event = eventMapper.selectById(eventId);
            if (event == null) {
                throw new BusinessException(404, "目标实践活动不存在");
            }
            if (event.getSignupDeadline() != null && LocalDateTime.now().isAfter(event.getSignupDeadline())) {
                throw new BusinessException("已过报名截止时间，不支持自行取消报名");
            }
            ActInternalSignup existing = signupMapper.selectOne(
                    new LambdaQueryWrapper<ActInternalSignup>()
                            .eq(ActInternalSignup::getEventId, eventId)
                            .eq(ActInternalSignup::getStudentId, studentId)
            );
            if (existing == null || !Objects.equals(existing.getSignupStatus(), 1)) {
                throw new BusinessException("您当前没有该活动的有效报名记录");
            }
            existing.setSignupStatus(2);
            signupMapper.updateById(existing);
            eventMapper.decrementQuotaAtomic(eventId);
            return null;
        }));
    }

    public List<StudentSignupRecordVO> listMySignups() {
        Long studentId = StpUtil.getLoginIdAsLong();
        List<ActInternalSignup> signups = signupMapper.selectList(
                new LambdaQueryWrapper<ActInternalSignup>()
                        .eq(ActInternalSignup::getStudentId, studentId)
                        .orderByDesc(ActInternalSignup::getUpdatedAt)
                        .orderByDesc(ActInternalSignup::getId)
        );
        if (signups.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> eventIds = signups.stream().map(ActInternalSignup::getEventId).collect(Collectors.toSet());
        Map<Long, ActInternalEvent> eventMap = eventMapper.selectBatchIds(eventIds).stream()
                .collect(Collectors.toMap(ActInternalEvent::getId, Function.identity()));

        List<StudentSignupRecordVO> list = new ArrayList<>();
        for (ActInternalSignup s : signups) {
            ActInternalEvent e = eventMap.get(s.getEventId());
            if (e != null) {
                list.add(toStudentSignupRecordVO(s, e));
            }
        }
        return list;
    }

    // =========================================================================
    // 4. 校验、JSON 编解码与 VO 映射辅助方法
    // =========================================================================

    private void validateEventPayload(InternalEventSaveRequest req) {
        if (!LaborType.isValid(req.getLaborType())) {
            throw new BusinessException("劳动分类仅支持 DAILY / SERVICE / PRO");
        }
        if (req.getEventEndTime().isBefore(req.getEventStartTime())) {
            throw new BusinessException("活动结束时间不能早于开始时间");
        }
        if (req.getExtFormSchema() != null) {
            Set<String> keys = new HashSet<>();
            for (ExtFormFieldDTO f : req.getExtFormSchema()) {
                if (f == null || !StringUtils.hasText(f.getFieldKey()) || !StringUtils.hasText(f.getLabel())) {
                    throw new BusinessException("动态扩展字段的 fieldKey 与显示名称 label 不能为空");
                }
                String key = f.getFieldKey().trim();
                if (!keys.add(key)) {
                    throw new BusinessException("动态扩展字段存在重复的 fieldKey：" + key);
                }
                String fType = f.getFieldType() == null ? "" : f.getFieldType().trim().toUpperCase(Locale.ROOT);
                if (!VALID_FIELD_TYPES.contains(fType)) {
                    throw new BusinessException("扩展字段[" + f.getLabel() + "]类型仅支持 TEXT / SELECT / FILE");
                }
                f.setFieldKey(key);
                f.setLabel(f.getLabel().trim());
                f.setFieldType(fType);
                if ("SELECT".equals(fType) && (f.getOptions() == null || f.getOptions().isEmpty())) {
                    throw new BusinessException("下拉单选字段[" + f.getLabel() + "]必须配置至少 1 个选项");
                }
            }
        }
    }

    private void validateRequiredExtFields(
            List<ExtFormFieldDTO> schema,
            Map<String, String> extData,
            List<SignupAttachmentDTO> attachments) {
        for (ExtFormFieldDTO field : schema) {
            boolean req = Boolean.TRUE.equals(field.getRequired());
            if ("FILE".equalsIgnoreCase(field.getFieldType())) {
                boolean hasFile = attachments.stream()
                        .anyMatch(a -> Objects.equals(field.getFieldKey(), a.getFieldKey())
                                && (StringUtils.hasText(a.getUrl()) || StringUtils.hasText(a.getObjectKey())));
                if (req && !hasFile) {
                    throw new BusinessException("请上传必填报名附件：" + field.getLabel());
                }
            } else {
                String val = extData.get(field.getFieldKey());
                if (req && !StringUtils.hasText(val)) {
                    throw new BusinessException("请填写必填报名项：" + field.getLabel());
                }
                if ("SELECT".equalsIgnoreCase(field.getFieldType())
                        && StringUtils.hasText(val)
                        && field.getOptions() != null
                        && !field.getOptions().isEmpty()
                        && !field.getOptions().contains(val.trim())) {
                    throw new BusinessException("报名项[" + field.getLabel() + "]选项取值不合法");
                }
            }
        }
    }

    private void applyEventFields(ActInternalEvent entity, InternalEventSaveRequest req) {
        entity.setTitle(req.getTitle().trim());
        entity.setCoverImageUrl(StringUtils.hasText(req.getCoverImageUrl()) ? req.getCoverImageUrl().trim() : null);
        entity.setLaborType(req.getLaborType().trim().toUpperCase(Locale.ROOT));
        entity.setDescription(req.getDescription().trim());
        entity.setLocation(req.getLocation().trim());
        entity.setEventStartTime(req.getEventStartTime());
        entity.setEventEndTime(req.getEventEndTime());
        entity.setSignupDeadline(req.getSignupDeadline());
        entity.setMaxQuota(req.getMaxQuota() != null ? req.getMaxQuota() : 0);
        entity.setScopeClassIds(req.getScopeClassIds() != null && !req.getScopeClassIds().isEmpty()
                ? toJson(req.getScopeClassIds().stream().distinct().toList())
                : null);
        entity.setExtFormSchema(req.getExtFormSchema() != null && !req.getExtFormSchema().isEmpty()
                ? toJson(req.getExtFormSchema())
                : "[]");
        entity.setStatus(req.getStatus() != null ? req.getStatus() : 1);
    }

    private InternalEventVO toEventVO(
            ActInternalEvent e, Map<Long, String> classNameMap, ActInternalSignup mySignup) {
        InternalEventVO vo = new InternalEventVO();
        vo.setId(e.getId());
        vo.setPublisherId(e.getPublisherId());
        vo.setSemesterCode(e.getSemesterCode());
        vo.setTitle(e.getTitle());
        vo.setCoverImageUrl(e.getCoverImageUrl());
        vo.setLaborType(e.getLaborType());
        vo.setLaborTypeLabel(LaborType.labelOf(e.getLaborType()));
        vo.setDescription(e.getDescription());
        vo.setLocation(e.getLocation());
        vo.setEventStartTime(e.getEventStartTime());
        vo.setEventEndTime(e.getEventEndTime());
        vo.setSignupDeadline(e.getSignupDeadline());
        int maxQ = e.getMaxQuota() == null ? 0 : e.getMaxQuota();
        int cur = e.getCurrentCount() == null ? 0 : e.getCurrentCount();
        vo.setMaxQuota(maxQ);
        vo.setCurrentCount(cur);
        vo.setRemainingQuota(maxQ > 0 ? Math.max(0, maxQ - cur) : null);
        vo.setDeadlinePassed(e.getSignupDeadline() != null && LocalDateTime.now().isAfter(e.getSignupDeadline()));

        List<Long> scopeIds = parseScopeClassIds(e.getScopeClassIds());
        vo.setScopeClassIds(scopeIds);
        vo.setScopeClassNames(scopeIds.stream()
                .map(cid -> classNameMap.getOrDefault(cid, "班级#" + cid))
                .toList());
        vo.setExtFormSchema(parseSchema(e.getExtFormSchema()));
        vo.setStatus(e.getStatus());
        vo.setCreatedAt(e.getCreatedAt());

        if (mySignup != null) {
            vo.setMySignupId(mySignup.getId());
            vo.setMySignupStatus(mySignup.getSignupStatus());
            vo.setMyRejectReason(mySignup.getRejectReason());
            vo.setMyContactPhone(mySignup.getContactPhone());
            vo.setMyExtFormData(parseExtData(mySignup.getExtFormData()));
            vo.setMyAttachments(parseAttachments(mySignup.getAttachmentUrls()));
        }
        return vo;
    }

    private EventStatsVO.SignupDetailVO toSignupDetailVO(
            ActInternalSignup s, SysUser stu, SysClass sc, Map<Long, SysDepartment> deptMap) {
        EventStatsVO.SignupDetailVO vo = new EventStatsVO.SignupDetailVO();
        vo.setId(s.getId());
        vo.setEventId(s.getEventId());
        vo.setStudentId(s.getStudentId());
        vo.setUsername(stu != null ? stu.getUsername() : "");
        vo.setRealName(stu != null ? stu.getRealName() : "");
        vo.setClassId(s.getClassId());
        if (sc != null) {
            vo.setClassName(sc.getClassName());
            vo.setMajorName(sc.getMajorName());
            vo.setDeptId(sc.getDeptId());
            SysDepartment d = deptMap.get(sc.getDeptId());
            vo.setDeptName(d != null ? d.getDeptName() : "");
        }
        vo.setContactPhone(s.getContactPhone());
        vo.setExtFormData(parseExtData(s.getExtFormData()));
        vo.setAttachments(parseAttachments(s.getAttachmentUrls()));
        vo.setSignupStatus(s.getSignupStatus());
        vo.setRejectReason(s.getRejectReason());
        vo.setCreatedAt(s.getCreatedAt());
        return vo;
    }

    private StudentSignupRecordVO toStudentSignupRecordVO(ActInternalSignup s, ActInternalEvent e) {
        StudentSignupRecordVO vo = new StudentSignupRecordVO();
        vo.setSignupId(s.getId());
        vo.setEventId(e.getId());
        vo.setEventTitle(e.getTitle());
        vo.setSemesterCode(e.getSemesterCode());
        vo.setLaborType(e.getLaborType());
        vo.setLaborTypeLabel(LaborType.labelOf(e.getLaborType()));
        vo.setLocation(e.getLocation());
        vo.setEventStartTime(e.getEventStartTime());
        vo.setEventEndTime(e.getEventEndTime());
        vo.setSignupDeadline(e.getSignupDeadline());
        vo.setDeadlinePassed(e.getSignupDeadline() != null && LocalDateTime.now().isAfter(e.getSignupDeadline()));
        vo.setContactPhone(s.getContactPhone());
        vo.setExtFormData(parseExtData(s.getExtFormData()));
        vo.setAttachments(parseAttachments(s.getAttachmentUrls()));
        vo.setSignupStatus(s.getSignupStatus());
        vo.setRejectReason(s.getRejectReason());
        vo.setSignupTime(s.getCreatedAt());
        return vo;
    }

    private Map<Long, String> loadClassNameMap() {
        return classMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysClass::getId, SysClass::getClassName));
    }

    private List<Long> parseScopeClassIds(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<ExtFormFieldDTO> parseSchema(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<ExtFormFieldDTO>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private Map<String, String> parseExtData(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyMap();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    private List<SignupAttachmentDTO> parseAttachments(String json) {
        if (!StringUtils.hasText(json)) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<SignupAttachmentDTO>>() {});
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

    private String sanitizeFilename(String raw) {
        if (!StringUtils.hasText(raw)) return "file";
        return raw.trim().replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
    }

    private String deduplicateZipPath(String path, Set<String> used) {
        if (!used.contains(path)) {
            return path;
        }
        int dot = path.lastIndexOf('.');
        String prefix = dot > 0 ? path.substring(0, dot) : path;
        String suffix = dot > 0 ? path.substring(dot) : "";
        int i = 1;
        while (used.contains(prefix + "_" + i + suffix)) {
            i++;
        }
        return prefix + "_" + i + suffix;
    }
}
