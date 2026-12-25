package com.elder.health.controller.elder;

import com.elder.health.common.result.Result;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.MedicalRecord;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.MedicalRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 长者端病历管理：拍照/相册上传病历或体检报告、缩略图列表、点击查看原图。
 * 图片文件通过通用上传接口 /api/common/file/upload 上传，本接口仅登记档案元数据。
 */
@RestController
@RequestMapping("/api/elder/medical-records")
@RequiredArgsConstructor
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;
    private final ElderInfoService elderInfoService;

    private ElderInfo getCurrentElder() {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        ElderInfo elder = elderInfoService.findByUserId(principal.getUserId());
        if (elder == null) {
            throw new RuntimeException("未找到老人信息");
        }
        return elder;
    }

    /** 当前长者的病历/体检报告列表（按时间倒序） */
    @GetMapping
    public Result<List<MedicalRecord>> list() {
        ElderInfo elder = getCurrentElder();
        List<MedicalRecord> list = medicalRecordService.lambdaQuery()
                .eq(MedicalRecord::getElderId, elder.getId())
                .orderByDesc(MedicalRecord::getCreatedAt)
                .list();
        return Result.success(list);
    }

    /** 登记一条上传的病历/体检报告 */
    @PostMapping
    public Result<MedicalRecord> create(@RequestBody MedicalRecord record) {
        ElderInfo elder = getCurrentElder();
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        record.setId(null);
        record.setElderId(elder.getId());
        record.setUserId(principal.getUserId());
        record.setOcrStatus("NONE");
        record.setCreatedAt(LocalDateTime.now());
        medicalRecordService.save(record);
        return Result.success(record);
    }

    /** 删除本人的一条病历记录 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        ElderInfo elder = getCurrentElder();
        medicalRecordService.lambdaUpdate()
                .eq(MedicalRecord::getId, id)
                .eq(MedicalRecord::getElderId, elder.getId())
                .remove();
        return Result.success();
    }
}
