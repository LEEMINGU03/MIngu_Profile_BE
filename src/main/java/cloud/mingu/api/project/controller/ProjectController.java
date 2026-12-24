package cloud.mingu.api.project.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import cloud.mingu.api.project.dto.ProjectResponse;
import cloud.mingu.api.project.service.ProjectService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
class ProjectController {

	private final ProjectService projects;

	@GetMapping("/projects")
	List<ProjectResponse> list() {
		return projects.findPublished();
	}

}
