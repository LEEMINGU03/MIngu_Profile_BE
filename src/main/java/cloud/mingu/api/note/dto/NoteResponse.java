package cloud.mingu.api.note.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import cloud.mingu.api.note.entity.NoteContent;

/** 공개 API와 관리자 API의 공부 기록. DB와 이름이 다른 항목(study_date → date, progress → status)을 여기서 바꾼다. */
public record NoteResponse(String id, String date, String title,
		@JsonInclude(JsonInclude.Include.NON_EMPTY) String category,
		@JsonInclude(JsonInclude.Include.NON_EMPTY) String period,
		@JsonInclude(JsonInclude.Include.NON_EMPTY) String status,
		String body,
		@JsonInclude(JsonInclude.Include.NON_EMPTY) String imageUrl) {

	public static NoteResponse from(NoteContent content) {
		return new NoteResponse(
				content.getNote().getId().toString(),
				content.getStudyDate(),
				content.getTitle(),
				content.getCategory() == null ? null : content.getCategory().getName(),
				content.getPeriod(),
				content.getProgress(),
				content.getBody(),
				content.getImageUrl());
	}

}
