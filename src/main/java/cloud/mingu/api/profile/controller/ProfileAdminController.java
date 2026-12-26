package cloud.mingu.api.profile.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cloud.mingu.api.content.ContentEntry;
import cloud.mingu.api.profile.dto.ProfileRequest;
import cloud.mingu.api.profile.dto.ProfileResponse;
import cloud.mingu.api.profile.service.ProfileAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "프로필 관리")
@RestController
@RequestMapping("/admin/profile")
@RequiredArgsConstructor
class ProfileAdminController {

	private final ProfileAdminService profile;

	@Operation(summary = "프로필", description = "저장한 적이 없으면 모든 항목이 비어 있는 편집본을 보낸다.")
	@GetMapping
	ContentEntry<ProfileResponse> get() {
		return profile.find();
	}

	@Operation(summary = "임시저장", description = "편집본 전체를 바꾼다. 공개본은 그대로다.")
	@PutMapping
	ContentEntry<ProfileResponse> save(@Valid @RequestBody ProfileRequest request) {
		return profile.saveDraft(request);
	}

	@Operation(summary = "게시", description = "저장된 편집본을 공개본으로 복사한다.")
	@PostMapping("/publish")
	ContentEntry<ProfileResponse> publish() {
		return profile.publish();
	}

}
