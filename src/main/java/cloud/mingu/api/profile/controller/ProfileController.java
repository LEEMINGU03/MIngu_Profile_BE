package cloud.mingu.api.profile.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import cloud.mingu.api.profile.dto.ProfileResponse;
import cloud.mingu.api.profile.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "공개 콘텐츠")
@RestController
@RequiredArgsConstructor
class ProfileController {

	private final ProfileService profile;

	@Operation(summary = "공개된 프로필", description = "게시한 적이 없으면 404를 보낸다.")
	@GetMapping("/profile")
	ProfileResponse get() {
		return profile.findPublished();
	}

}
