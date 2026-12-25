package com.elder.health.dto.response;

import java.util.List;

public record LoginResponse(String token, User user) {
    public record User(Long id, String phone, String realName, List<String> roles, Long communityId) {}
}
