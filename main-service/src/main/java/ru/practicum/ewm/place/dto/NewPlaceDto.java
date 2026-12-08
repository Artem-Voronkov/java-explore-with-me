package ru.practicum.ewm.place.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class NewPlaceDto {

    @NotBlank(message = "Название места не должно быть пустым")
    @Size(min = 1, max = 120, message = "Длина названия места должна быть от 1 до 120 символов")
    String name;

    @NotNull(message = "Широта (lat) должна быть указана")
    @DecimalMin(value = "-90.0", message = "Широта не может быть меньше -90")
    @DecimalMax(value = "90.0", message = "Широта не может быть больше 90")
    Float lat;

    @NotNull(message = "Долгота (lon) должна быть указана")
    @DecimalMin(value = "-180.0", message = "Долгота не может быть меньше -180")
    @DecimalMax(value = "180.0", message = "Долгота не может быть больше 180")
    Float lon;

    @NotNull(message = "Радиус должен быть указан")
    @Positive(message = "Радиус должен быть больше 0")
    Float radius;
}