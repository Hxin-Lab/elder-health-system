package com.elder.health.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.elder.health.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {
}
