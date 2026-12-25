package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.entity.FamilyBinding;
import java.util.List;

public interface FamilyBindingService extends IService<FamilyBinding> {
    List<FamilyBinding> findByFamilyUserId(Long familyUserId);
    boolean approveBinding(Long id, Long auditorId);
    boolean rejectBinding(Long id, Long auditorId, String comment);
}
