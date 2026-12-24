package cloud.mingu.api.project.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import cloud.mingu.api.project.dto.ProjectResponse;
import cloud.mingu.api.project.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "공개 콘텐츠")
@RestController
@RequiredArgsConstructor
class ProjectController {

	private final ProjectService projects;

	@Operation(summary = "공개된 프로젝트", description = "관리자가 정한 순서로 보낸다.")
	@GetMapping("/projects")
	List<ProjectResponse> list() {
		return projects.findPublished();
	}

}
