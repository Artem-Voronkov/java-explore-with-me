package ru.practicum.stats.server.exception;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import ru.practicum.stats.dto.StatsDateFormat;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ApiError {

    String status;

    String reason;

    String message;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = StatsDateFormat.PATTERN)
    LocalDateTime timestamp;
}