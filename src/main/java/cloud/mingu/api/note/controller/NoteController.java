package cloud.mingu.api.note.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import cloud.mingu.api.note.dto.NoteCategoryResponse;
import cloud.mingu.api.note.dto.NoteResponse;
import cloud.mingu.api.note.service.NoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "공개 콘텐츠")
@RestController
@RequiredArgsConstructor
class NoteController {

	private final NoteService notes;

	@Operation(summary = "공개된 공부 기록", description = "날짜 최신순으로 보낸다.")
	@GetMapping("/notes")
	List<NoteResponse> list() {
		return notes.findPublished();
	}

	@Operation(summary = "카테고리", description = "공개된 글이 있는 카테고리만 정한 순서와 이름순으로 보낸다.")
	@GetMapping("/note-categories")
	List<NoteCategoryResponse> categories() {
		return notes.findPublishedCategories();
	}

}
