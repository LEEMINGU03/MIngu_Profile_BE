package cloud.mingu.api.project.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cloud.mingu.api.project.dto.ProjectResponse;
import cloud.mingu.api.project.repository.ProjectContentRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProjectService {

	private final ProjectContentRepository contents;

	@Transactional(readOnly = true)
	public List<ProjectResponse> findPublished() {
		return contents.findAllPublished().stream().map(ProjectResponse::from).toList();
	}

}
