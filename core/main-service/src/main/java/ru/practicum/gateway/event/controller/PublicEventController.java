package ru.practicum.gateway.event.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.gateway.event.dto.EventFullDto;
import ru.practicum.gateway.event.dto.EventShortDto;
import ru.practicum.gateway.event.service.PublicEventService;
import ru.practicum.stats.client.StatsClient;
import ru.practicum.stats.client.StatsServerUnavailable;

import java.util.List;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
@Validated
@Slf4j
public class PublicEventController {
    private static final String STATS_APP = "ewm-main-service";

    private final PublicEventService eventService;
    private final StatsClient statsClient;

    /**
     * Доверять ли X-Forwarded-For. По умолчанию false — берём remoteAddr,
     * чтобы клиент не мог подменить IP и исказить уникальные просмотры.
     * В продакшене за Gateway/прокси включается true.
     */
    @Value("${gateway.trust-forwarded-headers:false}")
    private boolean trustForwardedHeaders;

    @GetMapping
    public List<EventShortDto> getEvents(
            @RequestParam(required = false) String text,
            @RequestParam(required = false) List<Long> categories,
            @RequestParam(required = false) Boolean paid,
            @RequestParam(required = false) String rangeStart,
            @RequestParam(required = false) String rangeEnd,
            @RequestParam(defaultValue = "false") boolean onlyAvailable,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") @Min(0) int from,
            @RequestParam(defaultValue = "10") @Min(1) int size,
            HttpServletRequest request) {
        log.info("EWM: GET /events | text={}, categories={}, paid={}, rangeStart={}, rangeEnd={}, " +
                        "onlyAvailable={}, sort={}, from={}, size={}",
                text, categories, paid, rangeStart, rangeEnd, onlyAvailable, sort, from, size);
        saveHit(request);
        return eventService.getEvents(
                text, categories, paid, rangeStart, rangeEnd,
                onlyAvailable, sort, from, size
        );
    }

    @GetMapping("/{id}")
    public EventFullDto getEvent(@PathVariable Long id, HttpServletRequest request) {
        log.info("EWM: GET /events/{}", id);
        saveHit(request);
        return eventService.getEvent(id);
    }

    private void saveHit(HttpServletRequest request) {
        try {
            statsClient.saveHit(
                    STATS_APP,
                    request.getRequestURI(),
                    getClientIp(request)
            );
        } catch (StatsServerUnavailable exception) {
            // stats-server недоступен — публичная ручка должна работать без статистики
            log.warn("Stats server unavailable, hit not saved for {}: {}",
                    request.getRequestURI(), exception.getMessage());
        }
    }

    private String getClientIp(HttpServletRequest request) {
        if (!trustForwardedHeaders) {
            return request.getRemoteAddr();
        }
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor == null || forwardedFor.isBlank()) {
            return request.getRemoteAddr();
        }
        String[] parts = forwardedFor.split(",");
        for (int i = parts.length - 1; i >= 0; i--) {
            String candidate = parts[i].trim();
            if (!candidate.isEmpty() && !"unknown".equalsIgnoreCase(candidate)) {
                return candidate;
            }
        }
        return request.getRemoteAddr();
    }
}