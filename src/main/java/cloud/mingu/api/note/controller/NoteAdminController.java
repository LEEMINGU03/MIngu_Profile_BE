package cloud.mingu.api.note.controller;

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
import cloud.mingu.api.note.dto.NoteRequest;
import cloud.mingu.api.note.dto.NoteResponse;
import cloud.mingu.api.note.service.NoteAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "공부 기록 관리")
@RestController
@RequestMapping("/admin/notes")
@RequiredArgsConstructor
class NoteAdminController {

	private final NoteAdminService notes;

	@Operation(summary = "전체 글", description = "임시저장도 함께, 날짜 최신순으로 보낸다.")
	@GetMapping
	List<ContentEntry<NoteResponse>> list() {
		return notes.findAll();
	}

	@Operation(summary = "새 글", description = "빈 편집본을 만든다. 날짜는 한국 시간 기준 오늘이다.")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	ContentEntry<NoteResponse> create() {
		return notes.create();
	}

	@Operation(summary = "임시저장", description = "편집본 전체를 바꾼다. 공개본은 그대로다. 처음 쓰는 카테고리는 새로 만든다.")
	@PutMapping("/{id}")
	ContentEntry<NoteResponse> save(@PathVariable Long id, @Valid @RequestBody NoteRequest request) {
		return notes.saveDraft(id, request);
	}

	@Operation(summary = "삭제", description = "편집본과 공개본을 모두 지운다. 되살릴 수 없다.")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable Long id) {
		notes.delete(id);
	}

	@Operation(summary = "게시", description = "저장된 편집본을 공개본으로 복사한다.")
	@PostMapping("/{id}/publish")
	ContentEntry<NoteResponse> publish(@PathVariable Long id) {
		return notes.publish(id);
	}

	@Operation(summary = "게시 취소", description = "공개본만 지운다. 이미 없어도 성공이다.")
	@DeleteMapping("/{id}/publish")
	ContentEntry<NoteResponse> unpublish(@PathVariable Long id) {
		return notes.unpublish(id);
	}

}
