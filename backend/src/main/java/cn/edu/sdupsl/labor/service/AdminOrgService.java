package cn.edu.sdupsl.labor.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.common.enums.ClassLifecycleStatus;
import cn.edu.sdupsl.labor.common.enums.RoleType;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.dto.admin.ClassSaveRequest;
import cn.edu.sdupsl.labor.dto.admin.DepartmentSaveRequest;
import cn.edu.sdupsl.labor.dto.admin.SemesterSaveRequest;
import cn.edu.sdupsl.labor.dto.admin.TeacherClassBindRequest;
import cn.edu.sdupsl.labor.dto.admin.UserSaveRequest;
import cn.edu.sdupsl.labor.entity.RelTeacherClass;
import cn.edu.sdupsl.labor.entity.SysClass;
import cn.edu.sdupsl.labor.entity.SysDepartment;
import cn.edu.sdupsl.labor.entity.SysSemester;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.mapper.RelTeacherClassMapper;
import cn.edu.sdupsl.labor.mapper.SysClassMapper;
import cn.edu.sdupsl.labor.mapper.SysDepartmentMapper;
import cn.edu.sdupsl.labor.mapper.SysSemesterMapper;
import cn.edu.sdupsl.labor.mapper.SysUserMapper;
import cn.edu.sdupsl.labor.security.ClassScopeHelper;
import cn.edu.sdupsl.labor.vo.admin.ClassVO;
import cn.edu.sdupsl.labor.vo.admin.UserVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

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
public class AdminOrgService {

    private final SysDepartmentMapper sysDepartmentMapper;
    private final SysSemesterMapper sysSemesterMapper;
    private final SysClassMapper sysClassMapper;
    private final SysUserMapper sysUserMapper;
    private final RelTeacherClassMapper relTeacherClassMapper;
    private final PasswordEncoder passwordEncoder;
    private final ClassScopeHelper classScopeHelper;

    public AdminOrgService(
            SysDepartmentMapper sysDepartmentMapper,
            SysSemesterMapper sysSemesterMapper,
            SysClassMapper sysClassMapper,
            SysUserMapper sysUserMapper,
            RelTeacherClassMapper relTeacherClassMapper,
            PasswordEncoder passwordEncoder,
            ClassScopeHelper classScopeHelper) {
        this.sysDepartmentMapper = sysDepartmentMapper;
        this.sysSemesterMapper = sysSemesterMapper;
        this.sysClassMapper = sysClassMapper;
        this.sysUserMapper = sysUserMapper;
        this.relTeacherClassMapper = relTeacherClassMapper;
        this.passwordEncoder = passwordEncoder;
        this.classScopeHelper = classScopeHelper;
    }

    // =========================================================================
    // 1. 学院管理
    // =========================================================================

    public List<SysDepartment> listDepartments(String keyword) {
        LambdaQueryWrapper<SysDepartment> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysDepartment::getDeptName, kw)
                    .or()
                    .like(SysDepartment::getDeptCode, kw));
        }
        wrapper.orderByAsc(SysDepartment::getSortOrder).orderByAsc(SysDepartment::getId);
        return sysDepartmentMapper.selectList(wrapper);
    }

    @Transactional(rollbackFor = Exception.class)
    public SysDepartment createDepartment(DepartmentSaveRequest req) {
        String code = req.getDeptCode().trim().toUpperCase(Locale.ROOT);
        String name = req.getDeptName().trim();
        if (sysDepartmentMapper.selectCount(new LambdaQueryWrapper<SysDepartment>()
                .eq(SysDepartment::getDeptCode, code)) > 0) {
            throw new BusinessException("学院编码已存在：" + code);
        }
        if (sysDepartmentMapper.selectCount(new LambdaQueryWrapper<SysDepartment>()
                .eq(SysDepartment::getDeptName, name)) > 0) {
            throw new BusinessException("学院名称已存在：" + name);
        }
        SysDepartment dept = new SysDepartment();
        dept.setDeptCode(code);
        dept.setDeptName(name);
        dept.setCrawlListUrl(StringUtils.hasText(req.getCrawlListUrl()) ? req.getCrawlListUrl().trim() : null);
        dept.setSortOrder(req.getSortOrder() != null ? req.getSortOrder() : 0);
        sysDepartmentMapper.insert(dept);
        return sysDepartmentMapper.selectById(dept.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public SysDepartment updateDepartment(Long id, DepartmentSaveRequest req) {
        SysDepartment existing = sysDepartmentMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "学院记录不存在");
        }
        String code = req.getDeptCode().trim().toUpperCase(Locale.ROOT);
        String name = req.getDeptName().trim();
        if (sysDepartmentMapper.selectCount(new LambdaQueryWrapper<SysDepartment>()
                .eq(SysDepartment::getDeptCode, code)
                .ne(SysDepartment::getId, id)) > 0) {
            throw new BusinessException("学院编码已被占用：" + code);
        }
        if (sysDepartmentMapper.selectCount(new LambdaQueryWrapper<SysDepartment>()
                .eq(SysDepartment::getDeptName, name)
                .ne(SysDepartment::getId, id)) > 0) {
            throw new BusinessException("学院名称已被占用：" + name);
        }
        existing.setDeptCode(code);
        existing.setDeptName(name);
        existing.setCrawlListUrl(StringUtils.hasText(req.getCrawlListUrl()) ? req.getCrawlListUrl().trim() : null);
        existing.setSortOrder(req.getSortOrder() != null ? req.getSortOrder() : 0);
        sysDepartmentMapper.updateById(existing);
        return sysDepartmentMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteDepartment(Long id) {
        if (sysDepartmentMapper.selectById(id) == null) {
            throw new BusinessException(404, "学院记录不存在");
        }
        long classCount = sysClassMapper.selectCount(new LambdaQueryWrapper<SysClass>().eq(SysClass::getDeptId, id));
        if (classCount > 0) {
            throw new BusinessException("该学院下仍关联有 " + classCount + " 个行政班级，无法直接删除");
        }
        long userCount = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getDeptId, id));
        if (userCount > 0) {
            throw new BusinessException("该学院下仍关联有 " + userCount + " 名师生账号，无法直接删除");
        }
        sysDepartmentMapper.deleteById(id);
    }

    // =========================================================================
    // 2. 学期管理与当前激活学期切换
    // =========================================================================

    public List<SysSemester> listSemesters() {
        return sysSemesterMapper.selectList(
                new LambdaQueryWrapper<SysSemester>()
                        .orderByDesc(SysSemester::getIsCurrent)
                        .orderByDesc(SysSemester::getSemesterCode)
        );
    }

    public String getCurrentSemesterCode() {
        SysSemester current = sysSemesterMapper.selectOne(
                new LambdaQueryWrapper<SysSemester>()
                        .eq(SysSemester::getIsCurrent, 1)
                        .last("LIMIT 1")
        );
        if (current != null) {
            return current.getSemesterCode();
        }
        List<SysSemester> all = listSemesters();
        return all.isEmpty() ? "2026-2027-1" : all.get(0).getSemesterCode();
    }

    @Transactional(rollbackFor = Exception.class)
    public SysSemester createSemester(SemesterSaveRequest req) {
        String code = req.getSemesterCode().trim();
        if (sysSemesterMapper.selectCount(new LambdaQueryWrapper<SysSemester>()
                .eq(SysSemester::getSemesterCode, code)) > 0) {
            throw new BusinessException("学期编码已存在：" + code);
        }
        boolean setCurrent = Objects.equals(req.getIsCurrent(), 1);
        if (setCurrent) {
            resetCurrentSemesterFlag();
        }
        SysSemester semester = new SysSemester();
        semester.setSemesterCode(code);
        semester.setSemesterName(req.getSemesterName().trim());
        semester.setAcademicYear(req.getAcademicYear().trim());
        semester.setIsCurrent(setCurrent ? 1 : 0);
        sysSemesterMapper.insert(semester);
        return sysSemesterMapper.selectById(semester.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public SysSemester updateSemester(Long id, SemesterSaveRequest req) {
        SysSemester existing = sysSemesterMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "学期记录不存在");
        }
        String code = req.getSemesterCode().trim();
        if (sysSemesterMapper.selectCount(new LambdaQueryWrapper<SysSemester>()
                .eq(SysSemester::getSemesterCode, code)
                .ne(SysSemester::getId, id)) > 0) {
            throw new BusinessException("学期编码已存在：" + code);
        }
        boolean setCurrent = Objects.equals(req.getIsCurrent(), 1);
        if (Objects.equals(existing.getIsCurrent(), 1) && !setCurrent) {
            throw new BusinessException("系统必须保留一个当前激活学期，请通过激活其他学期进行切换");
        }
        if (setCurrent && !Objects.equals(existing.getIsCurrent(), 1)) {
            resetCurrentSemesterFlag();
        }
        existing.setSemesterCode(code);
        existing.setSemesterName(req.getSemesterName().trim());
        existing.setAcademicYear(req.getAcademicYear().trim());
        existing.setIsCurrent(setCurrent ? 1 : 0);
        sysSemesterMapper.updateById(existing);
        return sysSemesterMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public SysSemester activateSemester(Long id) {
        SysSemester target = sysSemesterMapper.selectById(id);
        if (target == null) {
            throw new BusinessException(404, "目标学期不存在");
        }
        resetCurrentSemesterFlag();
        target.setIsCurrent(1);
        sysSemesterMapper.updateById(target);
        return sysSemesterMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteSemester(Long id) {
        SysSemester target = sysSemesterMapper.selectById(id);
        if (target == null) {
            throw new BusinessException(404, "学期不存在");
        }
        if (Objects.equals(target.getIsCurrent(), 1)) {
            throw new BusinessException("当前激活学期不允许删除，请先切换其他学期为当前学期");
        }
        long bindCount = relTeacherClassMapper.selectCount(
                new LambdaQueryWrapper<RelTeacherClass>()
                        .eq(RelTeacherClass::getSemesterCode, target.getSemesterCode())
        );
        if (bindCount > 0) {
            throw new BusinessException("该学期已存在教师授课班级绑定记录，无法直接删除");
        }
        sysSemesterMapper.deleteById(id);
    }

    private void resetCurrentSemesterFlag() {
        sysSemesterMapper.update(null,
                new LambdaUpdateWrapper<SysSemester>()
                        .eq(SysSemester::getIsCurrent, 1)
                        .set(SysSemester::getIsCurrent, 0));
    }

    // =========================================================================
    // 3. 行政班级与7年归档周期管理（自动计算 archive_expire_date = graduation_date + 3年）
    // =========================================================================

    public List<ClassVO> listClasses(Long deptId, Integer enrollYear, Integer lifecycleStatus, String keyword) {
        LambdaQueryWrapper<SysClass> wrapper = new LambdaQueryWrapper<>();
        if (deptId != null) {
            wrapper.eq(SysClass::getDeptId, deptId);
        }
        if (enrollYear != null) {
            wrapper.eq(SysClass::getEnrollYear, enrollYear);
        }
        if (lifecycleStatus != null) {
            wrapper.eq(SysClass::getLifecycleStatus, lifecycleStatus);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysClass::getClassName, kw)
                    .or()
                    .like(SysClass::getMajorName, kw));
        }
        wrapper.orderByDesc(SysClass::getEnrollYear)
                .orderByAsc(SysClass::getDeptId)
                .orderByAsc(SysClass::getId);

        List<SysClass> classes = sysClassMapper.selectList(wrapper);
        if (classes.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, String> deptMap = sysDepartmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysDepartment::getId, SysDepartment::getDeptName));

        List<Long> classIds = classes.stream().map(SysClass::getId).toList();
        List<SysUser> students = sysUserMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                        .in(SysUser::getClassId, classIds)
        );
        Map<Long, Long> studentCountMap = students.stream()
                .filter(u -> u.getClassId() != null)
                .collect(Collectors.groupingBy(SysUser::getClassId, Collectors.counting()));

        String currentSem = getCurrentSemesterCode();
        List<RelTeacherClass> rels = relTeacherClassMapper.selectList(
                new LambdaQueryWrapper<RelTeacherClass>()
                        .eq(RelTeacherClass::getSemesterCode, currentSem)
                        .eq(RelTeacherClass::getIsActive, 1)
                        .in(RelTeacherClass::getClassId, classIds)
        );
        Map<Long, List<String>> classTeachersMap = new HashMap<>();
        if (!rels.isEmpty()) {
            List<Long> teacherIds = rels.stream().map(RelTeacherClass::getTeacherId).distinct().toList();
            Map<Long, String> teacherNameMap = sysUserMapper.selectBatchIds(teacherIds).stream()
                    .collect(Collectors.toMap(SysUser::getId, SysUser::getRealName));
            for (RelTeacherClass rel : rels) {
                String tName = teacherNameMap.get(rel.getTeacherId());
                if (tName != null) {
                    classTeachersMap.computeIfAbsent(rel.getClassId(), k -> new ArrayList<>()).add(tName);
                }
            }
        }

        List<ClassVO> result = new ArrayList<>(classes.size());
        for (SysClass c : classes) {
            result.add(toClassVO(c, deptMap.get(c.getDeptId()),
                    studentCountMap.getOrDefault(c.getId(), 0L),
                    classTeachersMap.getOrDefault(c.getId(), Collections.emptyList())));
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public ClassVO createClass(ClassSaveRequest req) {
        SysDepartment dept = sysDepartmentMapper.selectById(req.getDeptId());
        if (dept == null) {
            throw new BusinessException("所属二级学院不存在");
        }
        String className = req.getClassName().trim();
        if (sysClassMapper.selectCount(new LambdaQueryWrapper<SysClass>()
                .eq(SysClass::getClassName, className)) > 0) {
            throw new BusinessException("班级全称已存在：" + className);
        }

        SysClass entity = new SysClass();
        entity.setDeptId(req.getDeptId());
        entity.setMajorName(req.getMajorName().trim());
        entity.setClassName(className);
        entity.setEnrollYear(req.getEnrollYear());
        entity.setGraduationDate(req.getGraduationDate());
        // 核心归档规范：档案保留截止日 = 预计毕业日期 + 3年
        entity.setArchiveExpireDate(req.getGraduationDate().plusYears(3));
        entity.setLifecycleStatus(validateLifecycleStatus(req.getLifecycleStatus()));

        sysClassMapper.insert(entity);
        SysClass saved = sysClassMapper.selectById(entity.getId());
        return toClassVO(saved, dept.getDeptName(), 0L, Collections.emptyList());
    }

    @Transactional(rollbackFor = Exception.class)
    public ClassVO updateClass(Long id, ClassSaveRequest req) {
        SysClass existing = sysClassMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "班级不存在");
        }
        SysDepartment dept = sysDepartmentMapper.selectById(req.getDeptId());
        if (dept == null) {
            throw new BusinessException("所属二级学院不存在");
        }
        String className = req.getClassName().trim();
        if (sysClassMapper.selectCount(new LambdaQueryWrapper<SysClass>()
                .eq(SysClass::getClassName, className)
                .ne(SysClass::getId, id)) > 0) {
            throw new BusinessException("班级全称已存在：" + className);
        }

        existing.setDeptId(req.getDeptId());
        existing.setMajorName(req.getMajorName().trim());
        existing.setClassName(className);
        existing.setEnrollYear(req.getEnrollYear());
        existing.setGraduationDate(req.getGraduationDate());
        // 修改预计毕业日期时自动重算档案保留截止日 = graduationDate + 3年
        existing.setArchiveExpireDate(req.getGraduationDate().plusYears(3));
        existing.setLifecycleStatus(validateLifecycleStatus(req.getLifecycleStatus()));

        sysClassMapper.updateById(existing);
        // 若班级所属学院变更，同步更新该班学生的 deptId
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getClassId, id)
                .eq(SysUser::getRoleType, RoleType.STUDENT.name())
                .set(SysUser::getDeptId, req.getDeptId()));

        long stuCount = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getClassId, id)
                .eq(SysUser::getRoleType, RoleType.STUDENT.name()));
        return toClassVO(sysClassMapper.selectById(id), dept.getDeptName(), stuCount, Collections.emptyList());
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteClass(Long id) {
        if (sysClassMapper.selectById(id) == null) {
            throw new BusinessException(404, "班级不存在");
        }
        long stuCount = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getClassId, id));
        if (stuCount > 0) {
            throw new BusinessException("该班级下仍关联有 " + stuCount + " 名学生，无法删除");
        }
        relTeacherClassMapper.delete(new LambdaQueryWrapper<RelTeacherClass>().eq(RelTeacherClass::getClassId, id));
        sysClassMapper.deleteById(id);
    }

    private Integer validateLifecycleStatus(Integer status) {
        if (status == null) {
            return ClassLifecycleStatus.ACTIVE.getCode();
        }
        if (status != 1 && status != 2 && status != 3) {
            throw new BusinessException("班级生命周期状态取值非法（仅支持 1/2/3）");
        }
        return status;
    }

    private ClassVO toClassVO(SysClass c, String deptName, Long studentCount, List<String> teacherNames) {
        ClassVO vo = new ClassVO();
        vo.setId(c.getId());
        vo.setDeptId(c.getDeptId());
        vo.setDeptName(deptName);
        vo.setMajorName(c.getMajorName());
        vo.setClassName(c.getClassName());
        vo.setEnrollYear(c.getEnrollYear());
        vo.setGraduationDate(c.getGraduationDate());
        vo.setArchiveExpireDate(c.getArchiveExpireDate());
        vo.setLifecycleStatus(c.getLifecycleStatus());
        vo.setLifecycleStatusLabel(ClassLifecycleStatus.labelOf(c.getLifecycleStatus()));
        vo.setStudentCount(studentCount);
        vo.setTeacherNames(teacherNames);
        vo.setCreatedAt(c.getCreatedAt());
        return vo;
    }

    // =========================================================================
    // 4. 师生用户管理与教师多班级可视化绑定
    // =========================================================================

    public PageResponse<UserVO> pageUsers(
            long page, long size, String roleType, Long deptId, Long classId, Integer status, String keyword) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(roleType)) {
            wrapper.eq(SysUser::getRoleType, roleType.trim().toUpperCase(Locale.ROOT));
        }
        if (deptId != null) {
            wrapper.eq(SysUser::getDeptId, deptId);
        }
        if (classId != null) {
            wrapper.eq(SysUser::getClassId, classId);
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, kw)
                    .or()
                    .like(SysUser::getRealName, kw)
                    .or()
                    .like(SysUser::getPhone, kw));
        }
        wrapper.orderByAsc(SysUser::getRoleType).orderByAsc(SysUser::getId);

        Page<SysUser> mpPage = sysUserMapper.selectPage(new Page<>(page, size), wrapper);
        List<SysUser> records = mpPage.getRecords();
        if (records.isEmpty()) {
            return PageResponse.empty(page, size);
        }

        Map<Long, String> deptMap = sysDepartmentMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysDepartment::getId, SysDepartment::getDeptName));
        Map<Long, SysClass> classMap = sysClassMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysClass::getId, Function.identity()));

        String currentSem = getCurrentSemesterCode();
        List<Long> teacherIds = records.stream()
                .filter(u -> RoleType.TEACHER.name().equals(u.getRoleType()))
                .map(SysUser::getId)
                .toList();
        Map<Long, List<Long>> teacherBoundMap = new HashMap<>();
        if (!teacherIds.isEmpty()) {
            List<RelTeacherClass> rels = relTeacherClassMapper.selectList(
                    new LambdaQueryWrapper<RelTeacherClass>()
                            .in(RelTeacherClass::getTeacherId, teacherIds)
                            .eq(RelTeacherClass::getSemesterCode, currentSem)
                            .eq(RelTeacherClass::getIsActive, 1)
                            .orderByAsc(RelTeacherClass::getClassId)
            );
            for (RelTeacherClass rel : rels) {
                teacherBoundMap.computeIfAbsent(rel.getTeacherId(), k -> new ArrayList<>()).add(rel.getClassId());
            }
        }

        List<UserVO> voList = new ArrayList<>(records.size());
        for (SysUser u : records) {
            UserVO vo = new UserVO();
            vo.setId(u.getId());
            vo.setUsername(u.getUsername());
            vo.setRealName(u.getRealName());
            vo.setRoleType(u.getRoleType());
            vo.setRoleLabel(RoleType.isValid(u.getRoleType())
                    ? RoleType.valueOf(u.getRoleType()).getLabel()
                    : u.getRoleType());
            vo.setDeptId(u.getDeptId());
            vo.setDeptName(u.getDeptId() != null ? deptMap.get(u.getDeptId()) : null);
            vo.setClassId(u.getClassId());
            if (u.getClassId() != null && classMap.containsKey(u.getClassId())) {
                vo.setClassName(classMap.get(u.getClassId()).getClassName());
            }
            vo.setPhone(u.getPhone());
            vo.setAvatarUrl(u.getAvatarUrl());
            vo.setMustChangePwd(u.getMustChangePwd());
            vo.setStatus(u.getStatus());
            vo.setCreatedAt(u.getCreatedAt());

            if (RoleType.TEACHER.name().equals(u.getRoleType())) {
                List<Long> cids = teacherBoundMap.getOrDefault(u.getId(), Collections.emptyList());
                vo.setBoundClassIds(cids);
                vo.setBoundClassNames(cids.stream()
                        .map(cid -> classMap.containsKey(cid) ? classMap.get(cid).getClassName() : ("#" + cid))
                        .toList());
            }
            voList.add(vo);
        }

        return new PageResponse<>(mpPage.getTotal(), mpPage.getCurrent(), mpPage.getSize(), voList);
    }

    @Transactional(rollbackFor = Exception.class)
    public SysUser createUser(UserSaveRequest req) {
        String username = req.getUsername().trim();
        String role = req.getRoleType().trim().toUpperCase(Locale.ROOT);
        if (!RoleType.isValid(role)) {
            throw new BusinessException("角色枚举非法，仅支持 ADMIN / TEACHER / STUDENT");
        }
        if (sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)) > 0) {
            throw new BusinessException("登录账号已存在：" + username);
        }

        Long deptId = req.getDeptId();
        Long classId = req.getClassId();
        if (RoleType.STUDENT.name().equals(role)) {
            if (classId == null) {
                throw new BusinessException("学生角色必须指定所属行政班级");
            }
            SysClass sysClass = sysClassMapper.selectById(classId);
            if (sysClass == null) {
                throw new BusinessException("指定的行政班级不存在");
            }
            deptId = sysClass.getDeptId();
        } else {
            classId = null;
            if (deptId != null && sysDepartmentMapper.selectById(deptId) == null) {
                throw new BusinessException("指定的所属学院不存在");
            }
        }

        String rawPwd = StringUtils.hasText(req.getInitialPassword())
                ? req.getInitialPassword().trim()
                : buildInitialPassword(role, username);

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(rawPwd));
        user.setRealName(req.getRealName().trim());
        user.setRoleType(role);
        user.setDeptId(deptId);
        user.setClassId(classId);
        user.setPhone(StringUtils.hasText(req.getPhone()) ? req.getPhone().trim() : null);
        user.setMustChangePwd(1);
        user.setStatus(req.getStatus() != null && req.getStatus() == 0 ? 0 : 1);
        sysUserMapper.insert(user);
        return sysUserMapper.selectById(user.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public SysUser updateUser(Long id, UserSaveRequest req) {
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "用户不存在");
        }
        String username = req.getUsername().trim();
        String role = req.getRoleType().trim().toUpperCase(Locale.ROOT);
        if (!RoleType.isValid(role)) {
            throw new BusinessException("角色枚举非法，仅支持 ADMIN / TEACHER / STUDENT");
        }
        if (sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .ne(SysUser::getId, id)) > 0) {
            throw new BusinessException("登录账号已被占用：" + username);
        }

        Long deptId = req.getDeptId();
        Long classId = req.getClassId();
        if (RoleType.STUDENT.name().equals(role)) {
            if (classId == null) {
                throw new BusinessException("学生角色必须指定所属行政班级");
            }
            SysClass sysClass = sysClassMapper.selectById(classId);
            if (sysClass == null) {
                throw new BusinessException("指定的行政班级不存在");
            }
            deptId = sysClass.getDeptId();
        } else {
            classId = null;
            if (deptId != null && sysDepartmentMapper.selectById(deptId) == null) {
                throw new BusinessException("指定的所属学院不存在");
            }
        }

        Integer newStatus = req.getStatus() != null && req.getStatus() == 0 ? 0 : 1;
        if (newStatus == 0 && StpUtil.isLogin() && Objects.equals(StpUtil.getLoginIdAsLong(), id)) {
            throw new BusinessException("不能禁用当前登录的管理员自身账号");
        }

        existing.setUsername(username);
        existing.setRealName(req.getRealName().trim());
        existing.setRoleType(role);
        existing.setDeptId(deptId);
        existing.setClassId(classId);
        existing.setPhone(StringUtils.hasText(req.getPhone()) ? req.getPhone().trim() : null);
        existing.setStatus(newStatus);
        sysUserMapper.updateById(existing);

        if (newStatus == 0) {
            StpUtil.kickout(id);
        } else if (RoleType.TEACHER.name().equals(role)) {
            classScopeHelper.refreshTeacherSessionCache(id);
        }
        return sysUserMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateUserStatus(Long id, Integer status) {
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态值仅允许 1（启用）或 0（禁用）");
        }
        if (status == 0 && StpUtil.isLogin() && Objects.equals(StpUtil.getLoginIdAsLong(), id)) {
            throw new BusinessException("不能禁用当前登录的管理员自身账号");
        }
        existing.setStatus(status);
        sysUserMapper.updateById(existing);
        if (status == 0) {
            StpUtil.kickout(id);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public String resetUserPassword(Long id) {
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "用户不存在");
        }
        String rawPwd = buildInitialPassword(existing.getRoleType(), existing.getUsername());
        existing.setPasswordHash(passwordEncoder.encode(rawPwd));
        existing.setMustChangePwd(1);
        sysUserMapper.updateById(existing);
        return rawPwd;
    }

    public List<Long> getTeacherBoundClassIds(Long teacherId, String semesterCode) {
        SysUser teacher = sysUserMapper.selectById(teacherId);
        if (teacher == null || !RoleType.TEACHER.name().equals(teacher.getRoleType())) {
            throw new BusinessException(404, "目标教师账号不存在");
        }
        String sem = StringUtils.hasText(semesterCode) ? semesterCode.trim() : getCurrentSemesterCode();
        return relTeacherClassMapper.selectList(
                new LambdaQueryWrapper<RelTeacherClass>()
                        .eq(RelTeacherClass::getTeacherId, teacherId)
                        .eq(RelTeacherClass::getSemesterCode, sem)
                        .eq(RelTeacherClass::getIsActive, 1)
                        .orderByAsc(RelTeacherClass::getClassId)
        ).stream().map(RelTeacherClass::getClassId).toList();
    }

    /**
     * 按学期幂等覆盖更新某教师管理的多个班级
     */
    @Transactional(rollbackFor = Exception.class)
    public List<Long> updateTeacherClasses(Long teacherId, TeacherClassBindRequest req) {
        SysUser teacher = sysUserMapper.selectById(teacherId);
        if (teacher == null || !RoleType.TEACHER.name().equals(teacher.getRoleType())) {
            throw new BusinessException(404, "目标用户不存在或角色不是教师");
        }
        String semCode = req.getSemesterCode().trim();
        if (sysSemesterMapper.selectCount(new LambdaQueryWrapper<SysSemester>()
                .eq(SysSemester::getSemesterCode, semCode)) == 0) {
            throw new BusinessException("指定的学期编码不存在：" + semCode);
        }

        Set<Long> targetSet = new LinkedHashSet<>();
        if (req.getClassIds() != null) {
            for (Long cid : req.getClassIds()) {
                if (cid != null) {
                    targetSet.add(cid);
                }
            }
        }
        if (!targetSet.isEmpty()) {
            long validClassCount = sysClassMapper.selectCount(
                    new LambdaQueryWrapper<SysClass>().in(SysClass::getId, targetSet)
            );
            if (validClassCount != targetSet.size()) {
                throw new BusinessException("所选班级列表中包含不存在的班级ID");
            }
        }

        // 先删除该教师在该学期的旧绑定，再写入新绑定，保证幂等覆盖且不违反 uk_teacher_class_sem
        relTeacherClassMapper.delete(
                new LambdaQueryWrapper<RelTeacherClass>()
                        .eq(RelTeacherClass::getTeacherId, teacherId)
                        .eq(RelTeacherClass::getSemesterCode, semCode)
        );
        for (Long cid : targetSet) {
            RelTeacherClass rel = new RelTeacherClass();
            rel.setTeacherId(teacherId);
            rel.setClassId(cid);
            rel.setSemesterCode(semCode);
            rel.setIsActive(1);
            relTeacherClassMapper.insert(rel);
        }

        classScopeHelper.refreshTeacherSessionCache(teacherId);
        return new ArrayList<>(targetSet);
    }

    public static String buildInitialPassword(String roleType, String username) {
        if (RoleType.STUDENT.name().equalsIgnoreCase(roleType)) {
            String u = username == null ? "" : username.trim();
            if (u.length() >= 6) {
                return u.substring(u.length() - 6);
            }
            return "000000".substring(0, 6 - u.length()) + u;
        }
        if (RoleType.TEACHER.name().equalsIgnoreCase(roleType)) {
            return "Teacher@123";
        }
        return "Admin@123456";
    }
}
