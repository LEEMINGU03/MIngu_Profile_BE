package cloud.mingu.api.project.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import cloud.mingu.api.content.ContentEntry;
import cloud.mingu.api.content.ContentVersion;
import cloud.mingu.api.error.ApiException;
import cloud.mingu.api.error.ErrorCode;
import cloud.mingu.api.error.FieldMessage;
import cloud.mingu.api.project.dto.ProjectRequest;
import cloud.mingu.api.project.dto.ProjectResponse;
import cloud.mingu.api.project.entity.Project;
import cloud.mingu.api.project.entity.ProjectContent;
import cloud.mingu.api.project.repository.ProjectContentRepository;
import cloud.mingu.api.project.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;

/** 관리자의 프로젝트 관리. 저장은 편집본만 바꾸고, 게시할 때 편집본을 공개본으로 복사한다. */
@Service
@Transactional
@RequiredArgsConstructor
public class ProjectAdminService {

	private static final Pattern LINK = Pattern.compile("https?://\\S+");

	// https 주소 또는 사이트 안의 경로. 콜론을 막아 javascript: 같은 형식을, //를 막아 다른 사이트의 주소를 거절한다.
	private static final Pattern IMAGE = Pattern.compile("https://\\S+|(?!//)[^\\s:\\\\]+");

	private final ProjectRepository projects;

	private final ProjectContentRepository contents;

	@Transactional(readOnly = true)
	public List<ContentEntry<ProjectResponse>> findAll() {
		Map<Long, List<ProjectContent>> byProject = contents.findAllVersions().stream()
			.collect(Collectors.groupingBy(content -> content.getProject().getId(), LinkedHashMap::new, Collectors.toList()));
		return byProject.values().stream().map(this::toEntry).toList();
	}

	/** 새 프로젝트는 맨 앞에 놓는다. */
	public ContentEntry<ProjectResponse> create() {
		Project project = projects.save(new Project(projects.findFirstSortOrder() - 1));
		return toEntry(List.of(contents.save(ProjectContent.emptyDraft(project))));
	}

	public ContentEntry<ProjectResponse> saveDraft(Long id, ProjectRequest request) {
		List<ProjectContent> versions = findVersions(id);
		pick(versions, ContentVersion.DRAFT).update(
				request.name(), request.status(), request.desc(), request.body(),
				request.rows().stream()
					.map(row -> new ProjectContent.InfoRow(row.label(), row.value(), row.url())).toList(),
				request.cards().stream()
					.map(card -> new ProjectContent.Card(card.imageUrl(), card.label(), card.color())).toList());
		return toEntry(versions);
	}

	public ContentEntry<ProjectResponse> publish(Long id) {
		List<ProjectContent> versions = findVersions(id);
		ProjectContent draft = pick(versions, ContentVersion.DRAFT);
		checkPublishable(draft);

		ProjectContent live = pick(versions, ContentVersion.PUBLISHED);
		if (live == null) {
			live = contents.save(draft.toPublished());
		}
		else {
			live.copyFrom(draft);
		}
		return toEntry(List.of(draft, live));
	}

	public ContentEntry<ProjectResponse> unpublish(Long id) {
		List<ProjectContent> versions = findVersions(id);
		ProjectContent live = pick(versions, ContentVersion.PUBLISHED);
		if (live != null) {
			contents.delete(live);
		}
		return toEntry(List.of(pick(versions, ContentVersion.DRAFT)));
	}

	public void delete(Long id) {
		if (projects.deleteWithContents(id) == 0) {
			throw notFound();
		}
	}

	/** 목록이 현재 프로젝트와 정확히 같아야 한다. 다른 창에서 추가하거나 지운 것을 모르고 덮어쓰지 않게 한다. */
	public void reorder(List<String> ids) {
		Map<String, Project> byId = projects.findAll().stream()
			.collect(Collectors.toMap(project -> project.getId().toString(), Function.identity()));
		if (ids.size() != byId.size() || !new HashSet<>(ids).equals(byId.keySet())) {
			throw new ApiException(HttpStatus.CONFLICT, ErrorCode.ORDER_MISMATCH);
		}
		for (int i = 0; i < ids.size(); i++) {
			byId.get(ids.get(i)).setSortOrder(i);
		}
	}

	private void checkPublishable(ProjectContent draft) {
		List<FieldMessage> errors = new ArrayList<>();
		if (!StringUtils.hasText(draft.getName())) {
			errors.add(new FieldMessage("name", "이름을 적으면 게시할 수 있어요."));
		}
		for (int i = 0; i < draft.getInfoRows().size(); i++) {
			String url = draft.getInfoRows().get(i).url();
			if (StringUtils.hasText(url) && !LINK.matcher(url).matches()) {
				errors.add(new FieldMessage("rows[" + i + "].url",
						"정보 " + (i + 1) + "번째 줄의 링크는 https:// 또는 http://로 시작하는 주소여야 해요."));
			}
		}
		for (int i = 0; i < draft.getCards().size(); i++) {
			String imageUrl = draft.getCards().get(i).imageUrl();
			if (StringUtils.hasLength(imageUrl) && !IMAGE.matcher(imageUrl).matches()) {
				errors.add(new FieldMessage("cards[" + i + "].imageUrl",
						"카드 " + (i + 1) + "번째 이미지는 https:// 주소나 projects/a.png 같은 경로여야 해요."));
			}
		}
		if (!errors.isEmpty()) {
			throw new ApiException(HttpStatus.CONFLICT, ErrorCode.NOT_PUBLISHABLE, errors);
		}
	}

	private List<ProjectContent> findVersions(Long id) {
		List<ProjectContent> versions = contents.findByProjectId(id);
		if (versions.isEmpty()) {
			throw notFound();
		}
		return versions;
	}

	private ContentEntry<ProjectResponse> toEntry(List<ProjectContent> versions) {
		ProjectContent live = pick(versions, ContentVersion.PUBLISHED);
		return new ContentEntry<>(ProjectResponse.from(pick(versions, ContentVersion.DRAFT)),
				live == null ? null : ProjectResponse.from(live));
	}

	private ProjectContent pick(List<ProjectContent> versions, ContentVersion version) {
		return versions.stream().filter(content -> content.getVersion() == version).findFirst().orElse(null);
	}

	private ApiException notFound() {
		return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND);
	}

}
