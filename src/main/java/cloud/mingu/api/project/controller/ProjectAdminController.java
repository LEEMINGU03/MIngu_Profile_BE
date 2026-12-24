package cloud.mingu.api.project.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cloud.mingu.api.content.ContentEntry;
import cloud.mingu.api.project.dto.ProjectOrderRequest;
import cloud.mingu.api.project.dto.ProjectRequest;
import cloud.mingu.api.project.dto.ProjectResponse;
import cloud.mingu.api.project.service.ProjectAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "프로젝트 관리")
@RestController
@RequestMapping("/admin/projects")
@RequiredArgsConstructor
class ProjectAdminController {

	private final ProjectAdminService projects;

	@Operation(summary = "전체 프로젝트", description = "임시저장도 함께, 정한 순서로 보낸다.")
	@GetMapping
	List<ContentEntry<ProjectResponse>> list() {
		return projects.findAll();
	}

	@Operation(summary = "새 프로젝트", description = "빈 편집본을 맨 앞에 만든다.")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	ContentEntry<ProjectResponse> create() {
		return projects.create();
	}

	@Operation(summary = "임시저장", description = "편집본 전체를 바꾼다. 공개본은 그대로다.")
	@PutMapping("/{id}")
	ContentEntry<ProjectResponse> save(@PathVariable Long id, @Valid @RequestBody ProjectRequest request) {
		return projects.saveDraft(id, request);
	}

	@Operation(summary = "삭제", description = "편집본과 공개본을 모두 지운다. 되살릴 수 없다.")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable Long id) {
		projects.delete(id);
	}

	@Operation(summary = "게시", description = "저장된 편집본을 공개본으로 복사한다.")
	@PostMapping("/{id}/publish")
	ContentEntry<ProjectResponse> publish(@PathVariable Long id) {
		return projects.publish(id);
	}

	@Operation(summary = "게시 취소", description = "공개본만 지운다. 이미 없어도 성공이다.")
	@DeleteMapping("/{id}/publish")
	ContentEntry<ProjectResponse> unpublish(@PathVariable Long id) {
		return projects.unpublish(id);
	}

	@Operation(summary = "순서 변경", description = "모든 프로젝트의 id를 원하는 순서로 보낸다. 공개 화면에 바로 반영된다.")
	@PutMapping("/order")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void reorder(@Valid @RequestBody ProjectOrderRequest request) {
		projects.reorder(request.ids());
	}

}
