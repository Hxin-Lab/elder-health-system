package com.elder.health.controller.community;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/community/elder")
@RequiredArgsConstructor
public class ElderManageController {

    private final ElderInfoService elderInfoService;
    private final CommunityAdminService communityAdminService;
    private final ElderRiskLayerService elderRiskLayerService;
    private final PasswordEncoder passwordEncoder;
    private final SysUserService sysUserService;
    private final SysRoleService sysRoleService;
    private final SysUserRoleService sysUserRoleService;
    private final SosRecordService sosRecordService;
    private final ServiceTaskService serviceTaskService;
    private final FamilyBindingService familyBindingService;
    private final HealthVitalSignsService healthVitalSignsService;
    private final TaskServiceRecordService taskServiceRecordService;
    private final TaskAssignmentService taskAssignmentService;
    private final VolunteerInfoService volunteerInfoService;
    private final SysCommunityService sysCommunityService;

    private UserPrincipal getCurrentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof UserPrincipal) {
            return (UserPrincipal) principal;
        }
        throw new RuntimeException("用户未登录");
    }

    private Long getCurrentCommunityId() {
        UserPrincipal user = getCurrentUser();
        LambdaQueryWrapper<CommunityAdmin> wrapper = new LambdaQueryWrapper<CommunityAdmin>()
                .eq(CommunityAdmin::getUserId, user.getUserId());
        CommunityAdmin admin = communityAdminService.getOne(wrapper);
        return admin != null ? admin.getCommunityId() : null;
    }

    /**
     * 获取社区内的长者信息
     */
    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> listElders(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String address) {
        UserPrincipal currentUser = getCurrentUser();

        // 先查询符合条件的 sys_user（按社区+姓名+电话过滤）
        LambdaQueryWrapper<SysUser> userQuery = new LambdaQueryWrapper<>();
        if (!currentUser.isSuperAdmin()) {
            Long communityId = getCurrentCommunityId();
            if (communityId == null) return PageResult.success(List.of(), 0, page, pageSize);
            userQuery.eq(SysUser::getCommunityId, communityId);
        }
        if (name != null && !name.isEmpty()) userQuery.like(SysUser::getRealName, name);
        if (phone != null && !phone.isEmpty()) userQuery.like(SysUser::getPhone, phone);


        List<SysUser> matchedUsers = sysUserService.list(userQuery);
        if (matchedUsers.isEmpty()) return PageResult.success(List.of(), 0, page, pageSize);

        Set<Long> userIds = matchedUsers.stream().map(SysUser::getId).collect(Collectors.toSet());

        // 通过 userId 找到对应的 elder_info
        LambdaQueryWrapper<ElderInfo> wrapper = new LambdaQueryWrapper<ElderInfo>()
                .in(ElderInfo::getUserId, userIds);
        if (address != null && !address.isEmpty()) wrapper.like(ElderInfo::getAddress, address);
        wrapper.orderByDesc(ElderInfo::getCreatedAt);

        Page<ElderInfo> elderPage = elderInfoService.page(new Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> records = elderPage.getRecords().stream().map(elder -> {
            SysUser user = sysUserService.getById(elder.getUserId());

            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", elder.getId());
            map.put("name", user != null ? user.getRealName() : "");
            map.put("phone", user != null ? user.getPhone() : "");
            map.put("gender", user != null ? user.getGender() : 0);
            map.put("birthDate", user != null ? user.getBirthday() : null);
            map.put("communityId", user != null ? user.getCommunityId() : null);
            map.put("userId", elder.getUserId());
            map.put("address", elder.getAddress());
            map.put("communityStatus", "BOUND");
            map.put("status", user != null ? user.getStatus() : null);
            map.put("emergencyContact", elder.getEmergencyContact());
            map.put("emergencyPhone", elder.getEmergencyPhone());
            map.put("diseaseTags", elder.getDiseaseTags());
            map.put("livingStatus", elder.getLivingStatus());
            map.put("createdAt", elder.getCreatedAt());
            return map;
        }).collect(Collectors.toList());

        return PageResult.success(records, elderPage.getTotal(), page, pageSize);
    }

    /**
     * 获取长者详情信息
     */
    @GetMapping("/{id}")
    public Result<java.util.Map<String, Object>> getElderDetail(@PathVariable Long id) {
        ElderInfo elder = elderInfoService.getById(id);
        if (elder == null) {
            return Result.error("老人信息不存在");
        }
        SysUser user = sysUserService.getById(elder.getUserId());
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", elder.getId());
        map.put("name", user != null ? user.getRealName() : "");
        map.put("phone", user != null ? user.getPhone() : "");
        map.put("gender", user != null ? user.getGender() : 0);
        map.put("birthDate", user != null ? user.getBirthday() : null);
        // 计算年龄
        if (user != null && user.getBirthday() != null) {
            int age = java.time.LocalDate.now().getYear() - user.getBirthday().getYear();
            map.put("age", age);
        } else {
            map.put("age", null);
        }
        // 所属社区ID
        map.put("communityId", user != null ? user.getCommunityId() : null);
        map.put("address", elder.getAddress());
        map.put("emergencyContact", elder.getEmergencyContact());
        map.put("emergencyPhone", elder.getEmergencyPhone());
        map.put("emergencyRelation", elder.getEmergencyRelation());
        map.put("diseaseTags", elder.getDiseaseTags());
        map.put("allergyInfo", elder.getAllergyInfo());
        map.put("medicationTags", elder.getMedicationTags());
        map.put("bloodType", elder.getBloodType());
        map.put("height", elder.getHeight());
        map.put("weight", elder.getWeight());
        map.put("livingStatus", elder.getLivingStatus());
        map.put("emergencyInfo", elder.getEmergencyInfo());
        map.put("createdAt", elder.getCreatedAt());
        return Result.success(map);
    }

    /**
     * 创建长者账号和信息
     */
    @PostMapping
    public Result<Map<String, Object>> createElder(@RequestBody Map<String, Object> params) {
        String name = (String) params.getOrDefault("name", "");
        String phone = (String) params.getOrDefault("phone", "");
        String address = (String) params.getOrDefault("address", "");
        String emergencyContact = (String) params.getOrDefault("emergencyContact", "");
        String emergencyPhone = (String) params.getOrDefault("emergencyPhone", "");
        String diseaseTags = (String) params.getOrDefault("diseaseTags", "");
        Long communityIdParam = params.get("communityId") != null
                ? Long.valueOf(params.get("communityId").toString()) : null;

        if (phone == null || phone.isEmpty()) {
            return Result.error("手机号不能为空");
        }

        // 检查电话是否被注册
        SysUser existingUser = sysUserService.findByPhone(phone);
        if (existingUser != null) {
            return Result.error("该手机号已注册");
        }

        UserPrincipal currentUser = getCurrentUser();
        Long communityId = getCurrentCommunityId();

        // 创建用户
        SysUser user = new SysUser();
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode("123456")); // 默认密码
        user.setRealName(name);
        user.setStatus(1);
        if (params.containsKey("gender")) {
            user.setGender(Integer.valueOf(params.get("gender").toString()));
        }
        if (params.containsKey("birthDate") && params.get("birthDate") != null) {
            user.setBirthday(java.time.LocalDate.parse(params.get("birthDate").toString()));
        }
        sysUserService.save(user);

        // 保存长者角色
        SysRole role = sysRoleService.lambdaQuery().eq(SysRole::getRoleCode, "ELDER").one();
        if (role != null) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(user.getId());
            userRole.setRoleId(role.getId());
            sysUserRoleService.save(userRole);
        }

        // 创建长者信息
        ElderInfo elder = new ElderInfo();
        elder.setUserId(user.getId());
        elder.setAddress(address);
        elder.setEmergencyContact(emergencyContact);
        elder.setEmergencyPhone(emergencyPhone);
        elder.setDiseaseTags(diseaseTags);
        elder.setCreatedAt(LocalDateTime.now());
        elderInfoService.save(elder);

        // 更新用户社区ID
        Long bindCommunityId = communityIdParam != null ? communityIdParam : communityId;
        if (bindCommunityId != null) {
            user.setCommunityId(bindCommunityId);
            sysUserService.updateById(user);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", elder.getId());
        result.put("userId", user.getId());
        result.put("name", name);
        result.put("phone", phone);
        result.put("address", address);
        return Result.success("老人档案创建成功", result);
    }

    /**
     * Excel批量导入
     */
    @PostMapping("/import")
    public Result<Void> importElders(@RequestBody List<Map<String, Object>> elders) {
        Long communityId = getCurrentCommunityId();
        SysRole role = sysRoleService.lambdaQuery().eq(SysRole::getRoleCode, "ELDER").one();

        for (Map<String, Object> params : elders) {
            String name = (String) params.getOrDefault("name", "");
            String phone = (String) params.getOrDefault("phone", "");

            if (phone == null || phone.isEmpty()) continue;

            SysUser existingUser = sysUserService.findByPhone(phone);
            if (existingUser != null) continue;

            SysUser user = new SysUser();
            user.setPhone(phone);
            user.setPassword(passwordEncoder.encode("123456"));
            user.setRealName(name);
            user.setStatus(1);
            sysUserService.save(user);

            if (role != null) {
                SysUserRole userRole = new SysUserRole();
                userRole.setUserId(user.getId());
                userRole.setRoleId(role.getId());
                sysUserRoleService.save(userRole);
            }

            ElderInfo elder = new ElderInfo();
            elder.setUserId(user.getId());
            String addr = (String) params.getOrDefault("address", "");
            elder.setAddress(addr);
            elder.setCreatedAt(LocalDateTime.now());
            elderInfoService.save(elder);

            if (communityId != null) {
                user.setCommunityId(communityId);
                sysUserService.updateById(user);
            }
        }
        return Result.success("批量导入成功");
    }

    @GetMapping("/risk-records")
    public Result<?> getRiskRecords(@RequestParam Long elderId,
                                    @RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "10") int pageSize) {
        Page<ElderRiskLayer> riskPage = elderRiskLayerService.lambdaQuery()
                .eq(ElderRiskLayer::getElderId, elderId)
                .orderByDesc(ElderRiskLayer::getAssessedAt)
                .page(new Page<>(page, pageSize));
        List<Map<String, Object>> riskList = riskPage.getRecords().stream().map(r -> {
            ElderInfo elder = elderInfoService.getById(r.getElderId());
            SysUser user = elder != null ? sysUserService.getById(elder.getUserId()) : null;
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("riskId", r.getId());
            map.put("elderId", r.getElderId());
            map.put("elderName", user != null ? user.getRealName() : "");
            map.put("riskLevel", r.getRiskLevel());
            map.put("riskScore", r.getRiskScore());
            map.put("assessmentDate", r.getAssessedAt());
            map.put("assessmentContent", r.getAssessmentBasis());
            return map;
        }).collect(Collectors.toList());
        return PageResult.success(riskList, riskPage.getTotal(), page, pageSize);
    }

    @PutMapping("/{elderId}")
    public Result<Void> updateElder(@PathVariable Long elderId, @RequestBody Map<String, Object> params) {
        ElderInfo elder = elderInfoService.getById(elderId);
        if (elder == null) return Result.error("长者不存在");

        String name = (String) params.get("name");
        String phone = (String) params.get("phone");
        String address = (String) params.get("address");
        String emergencyContact = (String) params.get("emergencyContact");
        String emergencyPhone = (String) params.get("emergencyPhone");
        String diseaseTags = (String) params.get("diseaseTags");

        // 更新关联的 sys_user 信息
        SysUser user = sysUserService.getById(elder.getUserId());
        if (user != null) {
            if (name != null) user.setRealName(name);
            if (phone != null && !phone.equals(user.getPhone())) {
                // 检查新号是否已被其他用户使用
                SysUser existUser = sysUserService.findByPhone(phone);
                if (existUser != null && !existUser.getId().equals(user.getId())) {
                    return Result.error("该手机号已被其他账号使用");
                }
                user.setPhone(phone);
            }
            if (params.containsKey("gender")) {
                user.setGender(Integer.valueOf(params.get("gender").toString()));
            }
            if (params.containsKey("birthDate") && params.get("birthDate") != null) {
                user.setBirthday(java.time.LocalDate.parse(params.get("birthDate").toString()));
            }
            sysUserService.updateById(user);
        }
        if (address != null) elder.setAddress(address);
        if (emergencyContact != null) elder.setEmergencyContact(emergencyContact);
        if (emergencyPhone != null) elder.setEmergencyPhone(emergencyPhone);
        if (diseaseTags != null) elder.setDiseaseTags(diseaseTags);
        elderInfoService.updateById(elder);

        // 如果修改了所属社区，更新绑定关系
        if (params.containsKey("communityId")) {
            Long newCommunityId = params.get("communityId") != null
                    ? Long.valueOf(params.get("communityId").toString()) : null;
            // 更新用户社区id
            if (user != null) {
                user.setCommunityId(newCommunityId);
                sysUserService.updateById(user);
            }
        }

        return Result.success("更新成功");
    }

    @DeleteMapping("/{elderId}")
    public Result<Void> deleteElder(@PathVariable Long elderId) {
        ElderInfo elder = elderInfoService.getById(elderId);
        if (elder == null) return Result.error("长者不存在");

        // 检查是否存在关联数据
        long sosCount = sosRecordService.lambdaQuery().eq(SosRecord::getElderId, elderId).count();
        if (sosCount > 0) return Result.error("该长者存在SOS求助记录，无法删除");

        long taskCount = serviceTaskService.lambdaQuery().eq(ServiceTask::getElderId, elderId).count();
        if (taskCount > 0) return Result.error("该长者存在服务任务记录，无法删除");

        long familyCount = familyBindingService.lambdaQuery().eq(FamilyBinding::getElderId, elderId).count();
        if (familyCount > 0) return Result.error("该长者存在亲属绑定关系，无法删除");

        long vitalCount = healthVitalSignsService.lambdaQuery().eq(HealthVitalSigns::getElderId, elderId).count();
        if (vitalCount > 0) return Result.error("该长者存在体征数据，无法删除");

        // 先删长者信息（解除外键引用）
        elderInfoService.removeById(elderId);

        // 再删关联的 sys_user 账号（释放手机号）
        sysUserService.removeById(elder.getUserId());

        return Result.success("已删除");
    }

    @PutMapping("/{elderId}/status")
    public Result<Void> toggleElderStatus(@PathVariable Long elderId, @RequestBody Map<String, Object> params) {
        ElderInfo elder = elderInfoService.getById(elderId);
        if (elder == null) return Result.error("长者不存在");

        SysUser user = sysUserService.getById(elder.getUserId());
        if (user == null) return Result.error("用户不存在");

        Object statusObj = params.get("status");
        int newStatus = "1".equals(String.valueOf(statusObj)) ? 1 : 0;
        user.setStatus(newStatus);
        sysUserService.updateById(user);
        return Result.success(newStatus == 1 ? "已启用" : "已禁用");
    }

    @GetMapping("/service-records")
    public Result<?> getServiceRecords(@RequestParam Long elderId,
                                       @RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "10") int pageSize) {
        // 通过 task_service_record 查该长者的服务记录
        List<ServiceTask> tasks = serviceTaskService.lambdaQuery()
                .eq(ServiceTask::getElderId, elderId)
                .list();
        if (tasks.isEmpty()) return Result.success(List.of());

        List<Long> taskIds = tasks.stream().map(ServiceTask::getId).collect(Collectors.toList());
        List<TaskServiceRecord> records = taskServiceRecordService.lambdaQuery()
                .in(TaskServiceRecord::getTaskId, taskIds)
                .orderByDesc(TaskServiceRecord::getCreatedAt)
                .list();

        List<Map<String, Object>> result = records.stream().map(r -> {
            ServiceTask task = serviceTaskService.getById(r.getTaskId());
            // 查志愿者姓名
            String volunteerName = "";
            TaskAssignment assign = taskAssignmentService.lambdaQuery()
                    .eq(TaskAssignment::getTaskId, r.getTaskId())
                    .orderByDesc(TaskAssignment::getCreatedAt)
                    .last("LIMIT 1").one();
            if (assign != null) {
                VolunteerInfo vi = volunteerInfoService.getById(assign.getVolunteerId());
                if (vi != null) {
                    SysUser vu = sysUserService.getById(vi.getUserId());
                    volunteerName = vu != null ? vu.getRealName() : "";
                }
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("taskId", r.getTaskId());
            m.put("title", task != null ? task.getTitle() : "");
            m.put("volunteerName", volunteerName);
            m.put("status", task != null ? task.getStatus() : "");
            m.put("checkinTime", r.getCheckinTime());
            m.put("checkoutTime", r.getCheckoutTime());
            m.put("serviceDuration", r.getServiceDuration());
            m.put("anomalyFlag", r.getAnomalyFlag());
            m.put("anomalyDesc", r.getAnomalyDesc());
            m.put("createdAt", r.getCreatedAt());
            return m;
        }).collect(Collectors.toList());

        int total = result.size();
        int from = (page - 1) * pageSize;
        int to = Math.min(from + pageSize, total);
        return PageResult.success(from < total ? result.subList(from, to) : List.of(), total, page, pageSize);
    }

    @GetMapping("/export")
    public void exportElders(jakarta.servlet.http.HttpServletResponse response) {
        Long communityId = getCurrentCommunityId();
        // 查本社区所有长者
        List<SysUser> users = sysUserService.lambdaQuery()
                .eq(SysUser::getCommunityId, communityId)
                .list();

        String[] headers = {"姓名", "电话", "性别", "出生日期", "年龄", "住址", "社区", "紧急联系人", "紧急联系人电话", "注册时间"};
        String[] fields = {"name", "phone", "genderStr", "birthday", "age", "address", "communityName", "emergencyContact", "emergencyPhone", "createdAt"};

        List<Map<String, Object>> data = users.stream().map(u -> {
            ElderInfo ei = elderInfoService.findByUserId(u.getId());
            String communityName = "";
            if (u.getCommunityId() != null) {
                SysCommunity sc = sysCommunityService.getById(u.getCommunityId());
                communityName = sc != null ? sc.getCommunityName() : "";
            }

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", u.getRealName());
            m.put("phone", u.getPhone());
            m.put("genderStr", u.getGender() == 1 ? "男" : u.getGender() == 2 ? "女" : "");
            m.put("birthday", u.getBirthday() != null ? u.getBirthday().toString() : "");
            m.put("age", u.getBirthday() != null ? java.time.LocalDate.now().getYear() - u.getBirthday().getYear() : "");
            m.put("address", ei != null ? ei.getAddress() : "");
            m.put("communityName", communityName);
            m.put("emergencyContact", ei != null ? ei.getEmergencyContact() : "");
            m.put("emergencyPhone", ei != null ? ei.getEmergencyPhone() : "");
            m.put("createdAt", ei != null && ei.getCreatedAt() != null
                    ? ei.getCreatedAt().toLocalDate().toString() + " " + ei.getCreatedAt().toLocalTime().toString().substring(0, 5) : "");
            return m;
        }).collect(Collectors.toList());

        com.elder.health.common.utils.ExcelUtil.export(response, "长者数据导出", headers, fields, data);
    }

    @GetMapping("/health-records")
    public Result<PageResult<Map<String, Object>>> getHealthRecords(@RequestParam Long elderId,
                                                                    @RequestParam(defaultValue = "1") long page,
                                                                    @RequestParam(defaultValue = "10") long pageSize,
                                                                    @RequestParam(required = false) String startDate,
                                                                    @RequestParam(required = false) String endDate) {
        LambdaQueryWrapper<HealthVitalSigns> wrapper = new LambdaQueryWrapper<HealthVitalSigns>()
                .eq(HealthVitalSigns::getElderId, elderId)
                .orderByDesc(HealthVitalSigns::getRecordedAt);
        if (startDate != null) wrapper.ge(HealthVitalSigns::getRecordedAt, startDate + " 00:00:00");
        if (endDate != null) wrapper.le(HealthVitalSigns::getRecordedAt, endDate + " 23:59:59");

        Page<HealthVitalSigns> hp = healthVitalSignsService.page(new Page<>(page, pageSize), wrapper);
        List<Map<String, Object>> records = hp.getRecords().stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("type", r.getType());
            m.put("value", r.getValue());
            m.put("systolic", r.getSystolic());
            m.put("diastolic", r.getDiastolic());
            m.put("bloodSugar", r.getBloodSugar());
            m.put("heartRate", r.getHeartRate());
            m.put("evaluation", r.getEvaluation());
            m.put("recordedAt", r.getRecordedAt());
            return m;
        }).collect(Collectors.toList());
        return PageResult.success(records, hp.getTotal(), page, pageSize);
    }
}
