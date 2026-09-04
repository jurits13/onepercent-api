package com.onepercent.onepercent_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class CreateLogRequest {

    @NotBlank(message = "Text is required")
    @Size(max = 400, message = "The text for your Growth Log must be under 400 characters")
    private String rawText;

    private boolean improvedToday;

    private List<UUID> categoryIds;

    public List<UUID> getCategoryIds() {
        return categoryIds == null ? List.of() : categoryIds;
    }
}
