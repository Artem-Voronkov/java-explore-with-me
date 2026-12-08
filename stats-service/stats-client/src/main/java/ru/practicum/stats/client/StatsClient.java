package ru.practicum.stats.client;

import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;
import ru.practicum.stats.dto.EndpointHitDto;
import ru.practicum.stats.dto.StatsDateFormat;
import ru.practicum.stats.dto.ViewStatsDto;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StatsClient {

    RestClient restClient;

    String serverUrl;

    public StatsClient(@Value("${stats-server.url:http://localhost:9090}") String serverUrl) {
        this.serverUrl = serverUrl;
        this.restClient = RestClient.builder()
                .baseUrl(serverUrl)
                .build();
    }

    public void hit(EndpointHitDto hitDto) {
        try {
            restClient.post()
                    .uri("/hit")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(hitDto)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            log.warn("Не удалось отправить обращение в сервис статистики: {}", exception.getMessage());
        }
    }

    public void hit(String app, String uri, String ip, LocalDateTime timestamp) {
        hit(EndpointHitDto.builder()
                .app(app)
                .uri(uri)
                .ip(ip)
                .timestamp(timestamp)
                .build());
    }

    public List<ViewStatsDto> getStats(LocalDateTime start, LocalDateTime end, List<String> uris, boolean unique) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(serverUrl)
                .path("/stats")
                .queryParam("start", start.format(StatsDateFormat.FORMATTER))
                .queryParam("end", end.format(StatsDateFormat.FORMATTER))
                .queryParam("unique", unique);
        if (uris != null && !uris.isEmpty()) {
            builder.queryParam("uris", uris.toArray());
        }
        URI uri = builder.encode().build().toUri();

        try {
            List<ViewStatsDto> stats = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<ViewStatsDto>>() {
                    });
            return stats == null ? Collections.emptyList() : stats;
        } catch (RestClientException exception) {
            log.warn("Не удалось получить статистику: {}", exception.getMessage());
            return Collections.emptyList();
        }
    }
}