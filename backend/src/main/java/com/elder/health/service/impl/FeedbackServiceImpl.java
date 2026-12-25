package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.Feedback;
import com.elder.health.mapper.FeedbackMapper;
import com.elder.health.service.FeedbackService;
import org.springframework.stereotype.Service;

@Service
public class FeedbackServiceImpl extends ServiceImpl<FeedbackMapper, Feedback> implements FeedbackService {
}
