package com.elder.health.controller.elder;

import com.elder.health.common.result.Result;
import com.elder.health.entity.ElderInfo;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.ElderInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 长者本人档案（病史等）
 */
@RestController
@RequestMapping("/api/elder/profile")
@RequiredArgsConstructor
public class ElderProfileController {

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

    /**
     * 查看本人病史
     */
    @GetMapping("/disease-tags")
    public Result<Map<String, Object>> getDiseaseTags() {
        ElderInfo elder = getCurrentElder();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("diseaseTags", elder.getDiseaseTags());
        map.put("updatedAt", elder.getUpdatedAt());
        return Result.success(map);
    }

    /**
     * 录入/修改本人病史
     */
    @PutMapping("/disease-tags")
    public Result<Void> updateDiseaseTags(@RequestBody Map<String, Object> params) {
        ElderInfo elder = getCurrentElder();
        Object diseaseTags = params.get("diseaseTags");
        elder.setDiseaseTags(diseaseTags != null ? diseaseTags.toString() : "");
        elderInfoService.updateById(elder);
        return Result.success("保存成功");
    }
}
