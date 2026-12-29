package ru.practicum.stats.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Bean;

@AutoConfiguration(afterName = {
        "org.springframework.cloud.netflix.eureka.EurekaClientAutoConfiguration",
        "org.springframework.cloud.client.discovery.DiscoveryClientAutoConfiguration"
})
@Slf4j
public class StatsClientAutoConfiguration {

    @Bean
    @ConditionalOnBean(DiscoveryClient.class)
    @ConditionalOnMissingBean
    public StatsClient statsClient(DiscoveryClient discoveryClient,
                                   @Value("${stats-server.service-id:stats-server}") String statsServiceId) {
        log.info("StatsClient initialized with DiscoveryClient, serviceId={}", statsServiceId);
        return new StatsClient(discoveryClient, statsServiceId);
    }

    @Bean
    @ConditionalOnMissingBean
    public StatsClient statsClientByUrl(@Value("${stats-server.url}") String statsServerUrl) {
        log.warn("StatsClient initialized with static URL: {}", statsServerUrl);
        return new StatsClient(statsServerUrl);
    }
}