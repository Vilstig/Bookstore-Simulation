package pl.edu.pwr.ztw.books.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record UserEventRequest(
        @NotBlank @Size(max = 64) String type,
        @Size(max = 200) String route,
        @Size(max = 200) String target,
        @SafeMeta Map<String, Object> meta
) {
}
