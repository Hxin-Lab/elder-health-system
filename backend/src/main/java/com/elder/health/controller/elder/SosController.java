package com.elder.health.controller.elder;

import com.elder.health.common.exception.BusinessException;
import com.elder.health.common.result.Result;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.SosRecord;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.SosRecordService;
import com.elder.health.service.SosRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/elder/sos")
@RequiredArgsConstructor
public class SosController {
    private final SosRecordService sosRecordService;
    private final ElderInfoService elderInfoService;
    private final SosRequestService sosRequestService;

    private ElderInfo getCurrentElder() {
        UserPrincipal user = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        ElderInfo elder = elderInfoService.findByUserId(user.getUserId());
        if (elder == null) throw new BusinessException(404, "未找到长者信息");
        return elder;
    }

    @PostMapping
    public Result<Void> send(@RequestBody SosRecord request) {
        ElderInfo elder = getCurrentElder();
        UserPrincipal user = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        sosRequestService.submit(request, elder, user.getUserId(), "ELDER");
        return Result.success("求助已提交社区，请保持电话畅通");
    }

    @GetMapping("/history")
    public Result<List<SosRecord>> history() {
        return Result.success(sosRecordService.lambdaQuery().eq(SosRecord::getElderId, getCurrentElder().getId())
                .orderByDesc(SosRecord::getCreatedAt).list());
    }
}
