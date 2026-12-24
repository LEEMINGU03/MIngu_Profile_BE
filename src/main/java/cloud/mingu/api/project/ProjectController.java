package cloud.mingu.api.project;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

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
