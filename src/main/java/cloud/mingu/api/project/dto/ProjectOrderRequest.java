package cloud.mingu.api.project.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record ProjectOrderRequest(@NotNull(message = "순서 목록이 빠졌어요.") List<String> ids) {
}
