package cloud.mingu.api.project;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
class ProjectService {

	private final ProjectContentRepository contents;

	@Transactional(readOnly = true)
	List<ProjectResponse> findPublished() {
		return contents.findAllPublished().stream().map(ProjectResponse::from).toList();
	}

}
