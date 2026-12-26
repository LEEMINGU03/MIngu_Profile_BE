package cloud.mingu.api.note.service;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import cloud.mingu.api.content.ContentEntry;
import cloud.mingu.api.content.ContentVersion;
import cloud.mingu.api.content.ImageUrl;
import cloud.mingu.api.error.ApiException;
import cloud.mingu.api.error.ErrorCode;
import cloud.mingu.api.error.FieldMessage;
import cloud.mingu.api.note.dto.NoteRequest;
import cloud.mingu.api.note.dto.NoteResponse;
import cloud.mingu.api.note.entity.Note;
import cloud.mingu.api.note.entity.NoteCategory;
import cloud.mingu.api.note.entity.NoteContent;
import cloud.mingu.api.note.repository.NoteCategoryRepository;
import cloud.mingu.api.note.repository.NoteContentRepository;
import cloud.mingu.api.note.repository.NoteRepository;
import lombok.RequiredArgsConstructor;

/** 관리자의 공부 기록 관리. 저장은 편집본만 바꾸고, 게시할 때 편집본을 공개본으로 복사한다. */
@Service
@Transactional
@RequiredArgsConstructor
public class NoteAdminService {

	private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

	private final NoteRepository notes;

	private final NoteContentRepository contents;

	private final NoteCategoryRepository categories;

	/** 편집본의 날짜 최신순. 날짜가 같으면 나중에 만든 글이 먼저다. */
	@Transactional(readOnly = true)
	public List<ContentEntry<NoteResponse>> findAll() {
		Map<Long, List<NoteContent>> byNote = contents.findAllVersions().stream()
			.collect(Collectors.groupingBy(content -> content.getNote().getId(), LinkedHashMap::new, Collectors.toList()));
		return byNote.values().stream()
			.map(this::toEntry)
			.sorted(Comparator.comparing((ContentEntry<NoteResponse> entry) -> entry.draft().date()).reversed())
			.toList();
	}

	public ContentEntry<NoteResponse> create() {
		Note note = notes.save(new Note());
		return toEntry(List.of(contents.save(NoteContent.emptyDraft(note, LocalDate.now(KOREA).toString()))));
	}

	public ContentEntry<NoteResponse> saveDraft(Long id, NoteRequest request) {
		checkDate(request.date());
		categories.lock();
		List<NoteContent> versions = findVersions(id);
		pick(versions, ContentVersion.DRAFT).update(findOrCreateCategory(request.category()), request.title(),
				request.date(), request.period(), request.status(), request.body(), request.imageUrl());
		categories.deleteUnused();
		return toEntry(versions);
	}

	public ContentEntry<NoteResponse> publish(Long id) {
		List<NoteContent> versions = findVersions(id);
		NoteContent draft = pick(versions, ContentVersion.DRAFT);
		checkPublishable(draft);

		NoteContent live = pick(versions, ContentVersion.PUBLISHED);
		if (live == null) {
			live = contents.save(draft.toPublished());
		}
		else {
			live.copyFrom(draft);
		}
		return toEntry(List.of(draft, live));
	}

	public ContentEntry<NoteResponse> unpublish(Long id) {
		List<NoteContent> versions = findVersions(id);
		NoteContent live = pick(versions, ContentVersion.PUBLISHED);
		if (live != null) {
			contents.delete(live);
		}
		return toEntry(List.of(pick(versions, ContentVersion.DRAFT)));
	}

	public void delete(Long id) {
		categories.lock();
		if (notes.deleteWithContents(id) == 0) {
			throw notFound();
		}
		categories.deleteUnused();
	}

	private NoteCategory findOrCreateCategory(String input) {
		if (!StringUtils.hasText(input)) {
			return null;
		}
		String name = input.strip();
		return categories.findByName(name).orElseGet(() -> categories.save(new NoteCategory(name)));
	}

	/** 빈 값, YYYY-MM, YYYY-MM-DD 중 하나이고 실제로 있는 날짜여야 한다. */
	private void checkDate(String date) {
		try {
			if (date.isEmpty()) {
				return;
			}
			if (date.matches("\\d{4}-\\d{2}")) {
				YearMonth.parse(date);
				return;
			}
			if (date.matches("\\d{4}-\\d{2}-\\d{2}")) {
				LocalDate.parse(date);
				return;
			}
		}
		catch (DateTimeException ex) {
			// 2026-13이나 2026-02-30처럼 없는 날짜. 아래에서 같은 이유로 거절한다.
		}
		throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED,
				List.of(new FieldMessage("date", "날짜는 2026-12 또는 2026-12-24처럼 실제 날짜로 적어 주세요.")));
	}

	private void checkPublishable(NoteContent draft) {
		List<FieldMessage> errors = new ArrayList<>();
		if (!StringUtils.hasText(draft.getTitle())) {
			errors.add(new FieldMessage("title", "제목을 적으면 게시할 수 있어요."));
		}
		if (draft.getStudyDate().isEmpty()) {
			errors.add(new FieldMessage("date", "날짜를 적으면 게시할 수 있어요."));
		}
		if (!ImageUrl.isPublishable(draft.getImageUrl())) {
			errors.add(new FieldMessage("imageUrl", "표지 이미지는 https:// 주소나 notes/a.jpg 같은 경로여야 해요."));
		}
		if (!errors.isEmpty()) {
			throw new ApiException(HttpStatus.CONFLICT, ErrorCode.NOT_PUBLISHABLE, errors);
		}
	}

	private List<NoteContent> findVersions(Long id) {
		List<NoteContent> versions = contents.findByNoteId(id);
		if (versions.isEmpty()) {
			throw notFound();
		}
		return versions;
	}

	private ContentEntry<NoteResponse> toEntry(List<NoteContent> versions) {
		NoteContent live = pick(versions, ContentVersion.PUBLISHED);
		return new ContentEntry<>(NoteResponse.from(pick(versions, ContentVersion.DRAFT)),
				live == null ? null : NoteResponse.from(live));
	}

	private NoteContent pick(List<NoteContent> versions, ContentVersion version) {
		return versions.stream().filter(content -> content.getVersion() == version).findFirst().orElse(null);
	}

	private ApiException notFound() {
		return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND);
	}

}
