package com.elder.health.controller.volunteer;

import com.elder.health.common.result.Result;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/volunteer")
@RequiredArgsConstructor
public class CertificationController {

    private final VolunteerInfoService volunteerInfoService;
    private final SysUserService sysUserService;

    @GetMapping("/certification")
    public Result<Map<String, Object>> getCertification() {
        UserPrincipal user = getCurrentUser();
        VolunteerInfo v = volunteerInfoService.findByUserId(user.getUserId());
        if (v == null) v = new VolunteerInfo();
        SysUser u = sysUserService.getById(user.getUserId());

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("realName", u != null ? u.getRealName() : "");
        m.put("idCard", v.getIdCard());
        m.put("gender", u != null ? u.getGender() : 0);
        m.put("birthday", u != null ? u.getBirthday() : null);
        m.put("emergencyContact", v.getEmergencyContact());
        m.put("emergencyPhone", v.getEmergencyPhone());
        m.put("skillTags", v.getSkillTags());
        m.put("authStatus", v.getAuthStatus());
        return Result.success(m);
    }

    @PutMapping("/certification")
    public Result<Void> updateCertification(@RequestBody Map<String, Object> params) {
        UserPrincipal currentUser = getCurrentUser();
        VolunteerInfo v = volunteerInfoService.findByUserId(currentUser.getUserId());
        if (v == null) return Result.error("志愿者信息不存在");
        SysUser user = sysUserService.getById(currentUser.getUserId());
        if (user == null) return Result.error("用户不存在");

        // 已审核通过后，只允许修改紧急联系人/电话/技能标签
        if ("APPROVED".equals(v.getAuthStatus())) {
            boolean hasIdentityField = params.containsKey("realName")
                    || params.containsKey("idCard")
                    || params.containsKey("gender")
                    || params.containsKey("birthday");
            if (hasIdentityField) return Result.error("认证已通过，身份信息不可修改");
            if (params.containsKey("emergencyContact"))
                v.setEmergencyContact((String) params.get("emergencyContact"));
            if (params.containsKey("emergencyPhone"))
                v.setEmergencyPhone((String) params.get("emergencyPhone"));
            if (params.containsKey("skillTags"))
                v.setSkillTags((String) params.get("skillTags"));
            volunteerInfoService.updateById(v);
            return Result.success("信息已修改");
        }

        // 未认证时校验必填字段
        String realName = (String) params.get("realName");
        String idCard = (String) params.get("idCard");
        if (realName == null || realName.isBlank()) return Result.error("姓名不能为空");
        if (idCard == null || idCard.isBlank()) return Result.error("身份证号不能为空");
        if (!idCard.matches("^[1-9]\\d{5}(19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$"))
            return Result.error("身份证号格式不正确");
        // 检查身份证号是否已被其他志愿者使用
        VolunteerInfo exist = volunteerInfoService.lambdaQuery()
                .eq(VolunteerInfo::getIdCard, idCard)
                .ne(VolunteerInfo::getId, v.getId())
                .one();
        if (exist != null) return Result.error("该身份证号已被使用");

        if (params.containsKey("realName"))
            user.setRealName((String) params.get("realName"));
        if (params.containsKey("gender"))
            user.setGender(Integer.valueOf(params.get("gender").toString()));
        if (params.containsKey("birthday"))
            user.setBirthday(java.time.LocalDate.parse(params.get("birthday").toString()));
        sysUserService.updateById(user);

        if (params.containsKey("idCard"))
            v.setIdCard((String) params.get("idCard"));
        if (params.containsKey("emergencyContact"))
            v.setEmergencyContact((String) params.get("emergencyContact"));
        if (params.containsKey("emergencyPhone"))
            v.setEmergencyPhone((String) params.get("emergencyPhone"));
        if (params.containsKey("skillTags"))
            v.setSkillTags((String) params.get("skillTags"));

        v.setAuthStatus("PENDING");
        volunteerInfoService.updateById(v);
        return Result.success("认证信息已提交，等待社区审核");
    }

    private UserPrincipal getCurrentUser() {
        Object p = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof UserPrincipal) return (UserPrincipal) p;
        throw new RuntimeException("未登录");
    }

    /**
     * 查询当前志愿者的收款码
     */
    @GetMapping("/payment-qrcode")
    public Result<Map<String, Object>> getPaymentQrcode() {
        UserPrincipal user = getCurrentUser();
        VolunteerInfo v = volunteerInfoService.findByUserId(user.getUserId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("qrcode", v != null ? v.getPaymentQrcode() : null);
        m.put("qrcodeType", v != null ? v.getPaymentQrcodeType() : null);
        return Result.success(m);
    }

    /**
     * 保存当前志愿者的收款码（微信或支付宝二选一）
     */
    @PutMapping("/payment-qrcode")
    public Result<Void> updatePaymentQrcode(@RequestBody Map<String, Object> params) {
        UserPrincipal user = getCurrentUser();
        VolunteerInfo v = volunteerInfoService.findByUserId(user.getUserId());
        if (v == null) return Result.error("志愿者信息不存在");

        String qrcode = (String) params.get("qrcode");
        String qrcodeType = (String) params.get("qrcodeType");
        if (qrcodeType == null || qrcodeType.isBlank()) {
            return Result.error("请选择收款码类型");
        }
        if (!"WECHAT".equals(qrcodeType) && !"ALIPAY".equals(qrcodeType)) {
            return Result.error("收款码类型仅支持 WECHAT 或 ALIPAY");
        }
        v.setPaymentQrcode(qrcode);
        v.setPaymentQrcodeType(qrcodeType);
        volunteerInfoService.updateById(v);
        return Result.success("收款码已保存");
    }
}
