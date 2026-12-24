package cloud.mingu.api.admin.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank(message = "아이디를 적어 주세요.") String username,
		@NotBlank(message = "비밀번호를 적어 주세요.") String password) {
}
