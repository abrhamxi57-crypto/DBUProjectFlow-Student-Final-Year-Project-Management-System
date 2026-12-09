package com.university.supervision.service;

import com.university.supervision.entity.SystemSetting;
import com.university.supervision.entity.User;
import com.university.supervision.repository.SystemSettingRepository;
import com.university.supervision.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SystemSettingService {

    private final SystemSettingRepository settingRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public SystemSettingService(SystemSettingRepository settingRepository,
                                UserRepository userRepository,
                                AuditLogService auditLogService) {
        this.settingRepository = settingRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<SystemSetting> findAll() {
        return settingRepository.findAllByOrderBySettingKeyAsc();
    }

    @Transactional(readOnly = true)
    public String getString(String key, String defaultValue) {
        return settingRepository.findBySettingKey(key)
                .map(SystemSetting::getSettingValue)
                .orElse(defaultValue);
    }

    @Transactional(readOnly = true)
    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(getString(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    @Transactional(readOnly = true)
    public double getDouble(String key, double defaultValue) {
        try {
            return Double.parseDouble(getString(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    @Transactional(readOnly = true)
    public boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(getString(key, String.valueOf(defaultValue)));
    }

    @Transactional
    public void updateSetting(String key, String value, Long actorUserId, String actorEmail) {
        SystemSetting setting = settingRepository.findBySettingKey(key)
                .orElseGet(() -> {
                    SystemSetting s = new SystemSetting();
                    s.setSettingKey(key);
                    return s;
                });
        setting.setSettingValue(value.trim());
        if (actorUserId != null) {
            User actor = userRepository.findById(actorUserId).orElse(null);
            setting.setUpdatedByUser(actor);
        }
        settingRepository.save(setting);
        auditLogService.log(actorUserId, actorEmail, "SYSTEM_SETTING_UPDATED",
                "SystemSetting", key, "Updated value to: " + value);
    }
}
