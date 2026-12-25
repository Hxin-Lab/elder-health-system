package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.ServiceEvaluation;
import com.elder.health.mapper.ServiceEvaluationMapper;
import com.elder.health.service.ServiceEvaluationService;
import org.springframework.stereotype.Service;

@Service
public class ServiceEvaluationServiceImpl extends ServiceImpl<ServiceEvaluationMapper, ServiceEvaluation> implements ServiceEvaluationService {
}
