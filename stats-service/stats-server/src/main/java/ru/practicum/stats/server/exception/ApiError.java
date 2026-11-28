package ru.practicum.stats.server.exception;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Getter;
import ru.practicum.stats.dto.StatsDateFormat;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class ApiError {

    private final String status;

    private final String reason;

    private final String message;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = StatsDateFormat.PATTERN)
    private final LocalDateTime timestamp;
}