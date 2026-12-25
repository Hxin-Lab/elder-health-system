package com.elder.health.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.FamilyBinding;
import com.elder.health.mapper.FamilyBindingMapper;
import com.elder.health.service.FamilyBindingService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FamilyBindingServiceImpl extends ServiceImpl<FamilyBindingMapper, FamilyBinding> implements FamilyBindingService {

    @Override
    public List<FamilyBinding> findByFamilyUserId(Long familyUserId) {
        LambdaQueryWrapper<FamilyBinding> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FamilyBinding::getFamilyUserId, familyUserId);
        return baseMapper.selectList(wrapper);
    }

    @Override
    public boolean approveBinding(Long id, Long auditorId) {
        FamilyBinding binding = new FamilyBinding();
        binding.setId(id);
        binding.setAuditStatus("APPROVED");
        binding.setUpdatedAt(LocalDateTime.now());
        return baseMapper.updateById(binding) > 0;
    }

    @Override
    public boolean rejectBinding(Long id, Long auditorId, String comment) {
        FamilyBinding binding = new FamilyBinding();
        binding.setId(id);
        binding.setAuditStatus("REJECTED");
        binding.setUpdatedAt(LocalDateTime.now());
        return baseMapper.updateById(binding) > 0;
    }
}
