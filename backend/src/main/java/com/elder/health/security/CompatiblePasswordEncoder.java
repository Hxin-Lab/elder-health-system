package com.elder.health.security;

import com.elder.health.common.utils.Md5Util;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class CompatiblePasswordEncoder extends BCryptPasswordEncoder {
    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) return false;
        // 旧库保留无前缀摘要；校验通过后由登录接口升级存储。
        if (encodedPassword.matches("[a-fA-F0-9]{32}")) {
            return Md5Util.matches(rawPassword.toString(), encodedPassword);
        }
        return super.matches(rawPassword, encodedPassword);
    }

    @Override
    public boolean upgradeEncoding(String encodedPassword) {
        return encodedPassword != null && (encodedPassword.matches("[a-fA-F0-9]{32}")
                || super.upgradeEncoding(encodedPassword));
    }
}
