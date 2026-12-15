package com.shunlu.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 定时任务开关：默认开启；测试 profile 设为 false，避免后台调度干扰用例。
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "shunlu.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingActivation {
}
