package com.staysync.repository;

import com.staysync.domain.entity.HotelSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HotelSettingRepository extends JpaRepository<HotelSetting, Long> {
    Optional<HotelSetting> findBySettingKey(String settingKey);
}
