package com.elder.health.controller.community;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/community/sos")
@RequiredArgsConstructor
public class SosManageController {

    private final SosRecordService sosRecordService;
    private final ElderInfoService elderInfoService;
    private final SysUserService sysUserService;
    private final CommunityAdminService communityAdminService;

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
     * 查询社区 SOS 求助记录（分页+搜索）
     */
    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> listSosRecords(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String elderName,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        UserPrincipal currentUser = getCurrentUser();

        // 1. 获取当前社区下所有长者 ID
        LambdaQueryWrapper<SysUser> userQuery = new LambdaQueryWrapper<>();
        if (!currentUser.isSuperAdmin()) {
            Long communityId = getCurrentCommunityId();
            if (communityId == null) return PageResult.success(List.of(), 0L, page, pageSize);
            userQuery.eq(SysUser::getCommunityId, communityId);
        }
        if (elderName != null && !elderName.isEmpty()) {
            userQuery.like(SysUser::getRealName, elderName);
        }

        List<SysUser> communityUsers = sysUserService.list(userQuery);
        if (communityUsers.isEmpty()) return PageResult.success(List.of(), 0L, page, pageSize);

        Set<Long> userIds = communityUsers.stream().map(SysUser::getId).collect(Collectors.toSet());
        List<ElderInfo> elders = elderInfoService.lambdaQuery().in(ElderInfo::getUserId, userIds).list();
        if (elders.isEmpty()) return PageResult.success(List.of(), 0L, page, pageSize);

        Set<Long> elderIds = elders.stream().map(ElderInfo::getId).collect(Collectors.toSet());

        // 2. 查询 SOS 记录
        LambdaQueryWrapper<SosRecord> wrapper = new LambdaQueryWrapper<SosRecord>()
                .in(SosRecord::getElderId, elderIds)
                .orderByDesc(SosRecord::getCreatedAt);
        if (status != null && !status.isEmpty()) {
            wrapper.eq(SosRecord::getStatus, status);
        }
        if (startDate != null && !startDate.isEmpty()) {
            wrapper.ge(SosRecord::getCreatedAt, startDate + " 00:00:00");
        }
        if (endDate != null && !endDate.isEmpty()) {
            wrapper.le(SosRecord::getCreatedAt, endDate + " 23:59:59");
        }

        Page<SosRecord> sosPage = sosRecordService.page(new Page<>(page, pageSize), wrapper);

        // 3. 组装返回数据（含长者姓名、电话）
        Map<Long, ElderInfo> elderMap = elders.stream().collect(Collectors.toMap(ElderInfo::getId, e -> e));
        Map<Long, SysUser> userMap = communityUsers.stream().collect(Collectors.toMap(SysUser::getId, u -> u));

        List<Map<String, Object>> records = sosPage.getRecords().stream().map(sos -> {
            ElderInfo elder = elderMap.get(sos.getElderId());
            SysUser user = elder != null ? userMap.get(elder.getUserId()) : null;

            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", sos.getId());
            map.put("elderId", sos.getElderId());
            map.put("elderName", user != null ? user.getRealName() : "-");
            map.put("elderPhone", user != null ? user.getPhone() : "-");
            map.put("emergencyContact", elder != null ? elder.getEmergencyContact() : null);
            map.put("emergencyPhone", elder != null ? elder.getEmergencyPhone() : null);
            map.put("location", sos.getLocation());
            map.put("latitude", sos.getLatitude());
            map.put("longitude", sos.getLongitude());
            map.put("description", sos.getDescription());
            map.put("status", sos.getStatus());
            map.put("dispatcherId", sos.getDispatcherId());
            map.put("respondedAt", sos.getRespondedAt());
            map.put("resolvedAt", sos.getResolvedAt());
            map.put("resultDesc", sos.getResultDesc());
            map.put("anomalyFlag", sos.getAnomalyFlag());
            map.put("anomalyDesc", sos.getAnomalyDesc());
            map.put("createdAt", sos.getCreatedAt());
            return map;
        }).collect(Collectors.toList());

        return PageResult.success(records, sosPage.getTotal(), page, pageSize);
    }

    /**
     * 处理 SOS 求助（待处理 → 处理中）
     */
    @PutMapping("/{id}/process")
    public Result<Void> processSos(@PathVariable Long id) {
        UserPrincipal currentUser = getCurrentUser();
        SosRecord record = sosRecordService.getById(id);
        if (record == null) {
            return Result.error("求助记录不存在");
        }
        if (!"PENDING".equals(record.getStatus())) {
            return Result.error("当前状态不允许操作");
        }
        record.setStatus("PROCESSING");
        record.setDispatcherId(currentUser.getUserId());
        record.setRespondedAt(java.time.LocalDateTime.now());
        sosRecordService.updateById(record);
        return Result.success("已标记为处理中");
    }

    /**
     * 完成处理 SOS 求助（处理中 → 已解决）
     */
    @PutMapping("/{id}/resolve")
    public Result<Void> resolveSos(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        SosRecord record = sosRecordService.getById(id);
        if (record == null) {
            return Result.error("求助记录不存在");
        }
        if (!"PROCESSING".equals(record.getStatus())) {
            return Result.error("当前状态不允许操作");
        }
        record.setStatus("RESOLVED");
        record.setResolvedAt(java.time.LocalDateTime.now());
        String resultDesc = (String) params.get("resultDesc");
        if (resultDesc != null && !resultDesc.isEmpty()) {
            record.setResultDesc(resultDesc);
        }
        sosRecordService.updateById(record);
        return Result.success("处理完成");
    }

    /**
     * 获取 SOS 求助详情
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getSosDetail(@PathVariable Long id) {
        SosRecord sos = sosRecordService.getById(id);
        if (sos == null) return Result.error("求助记录不存在");

        ElderInfo elder = elderInfoService.getById(sos.getElderId());
        SysUser user = elder != null ? sysUserService.getById(elder.getUserId()) : null;

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", sos.getId());
        map.put("elderId", sos.getElderId());
        map.put("elderName", user != null ? user.getRealName() : "-");
        map.put("elderPhone", user != null ? user.getPhone() : "-");
        map.put("emergencyContact", elder != null ? elder.getEmergencyContact() : null);
        map.put("emergencyPhone", elder != null ? elder.getEmergencyPhone() : null);
        map.put("location", sos.getLocation());
        map.put("latitude", sos.getLatitude());
        map.put("longitude", sos.getLongitude());
        map.put("description", sos.getDescription());
        map.put("status", sos.getStatus());
        map.put("dispatcherId", sos.getDispatcherId());
        map.put("respondedAt", sos.getRespondedAt());
        map.put("resolvedAt", sos.getResolvedAt());
        map.put("resultDesc", sos.getResultDesc());
        map.put("anomalyFlag", sos.getAnomalyFlag());
        map.put("anomalyDesc", sos.getAnomalyDesc());
        map.put("createdAt", sos.getCreatedAt());
        return Result.success(map);
    }

    /**
     * 新增更多备注（更新结果描述）
     */
    @PutMapping("/{id}/remark")
    public Result<Void> updateRemark(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        SosRecord record = sosRecordService.getById(id);
        if (record == null) return Result.error("求助记录不存在");

        String resultDesc = (String) params.get("resultDesc");
        if (resultDesc != null) {
            record.setResultDesc(resultDesc);
        }
        sosRecordService.updateById(record);
        return Result.success("更新成功");
    }

    /**
     * SOS 异常上报
     */
    @PutMapping("/{id}/anomaly")
    public Result<Void> reportAnomaly(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        SosRecord record = sosRecordService.getById(id);
        if (record == null) return Result.error("求助记录不存在");

        String desc = (String) params.get("desc");
        record.setAnomalyFlag(1);
        record.setAnomalyDesc(desc);
        sosRecordService.updateById(record);
        return Result.success("异常已上报");
    }

    /**
     * 获取未处理的SOS求助信息
     * @return
     */
    @GetMapping("/unPendingSOS")
    public Result getUnPendingSOS(){
        UserPrincipal currentUser = getCurrentUser();
        LambdaQueryWrapper<SysUser> userQuery = new LambdaQueryWrapper<>();
        if (!currentUser.isSuperAdmin()) {
            Long communityId = getCurrentCommunityId();
            if (communityId == null) return Result.success();
            userQuery.eq(SysUser::getCommunityId, communityId);
        }
        List<SysUser> communityUsers = sysUserService.list(userQuery);

        if(!communityUsers.isEmpty()){
            List<Long> userIds = communityUsers.stream().map(SysUser::getId).collect(Collectors.toList());

            List<ElderInfo> elderInfoList = elderInfoService.lambdaQuery().in(ElderInfo::getUserId, userIds).list();
            if(!elderInfoList.isEmpty()){
                // 查询 SOS 记录
                LambdaQueryWrapper<SosRecord> sosRecordWrapper = new LambdaQueryWrapper<SosRecord>()
                        .in(SosRecord::getUserId, userIds)
                        .eq(SosRecord::getStatus, "PENDING");  // 未处理sos状态
                List<SosRecord> sosRecordList = sosRecordService.list(sosRecordWrapper);
                List<Map<String, Object>> records = sosRecordList.stream().map(sosRecord -> {
                    ElderInfo elderInfo = elderInfoList
                            .stream()
                            .filter(e -> e.getUserId().equals(sosRecord.getUserId()))
                            .findFirst()
                            .orElse(null);
                    SysUser sysUser = communityUsers.stream()
                            .filter(u -> u.getId().equals(sosRecord.getUserId()))
                            .findFirst()
                            .orElse(null);
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("sos_id", sosRecord.getId());
                    map.put("elder_id", elderInfo != null ? elderInfo.getId() : null);
                    map.put("user_id", sosRecord.getUserId());
                    map.put("name", sysUser != null ? sysUser.getRealName() : "-");
                    map.put("phone", sysUser != null ? sysUser.getPhone() : null);
                    map.put("emergency_contact", elderInfo != null ? elderInfo.getEmergencyContact() : null);
                    map.put("emergency_phone", elderInfo != null ? elderInfo.getEmergencyPhone() : null);

                    return  map;
                }).collect(Collectors.toList());
                return Result.success(records);
            }
        }
        return Result.success();
    }
}
