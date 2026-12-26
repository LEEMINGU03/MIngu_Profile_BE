package cloud.mingu.api.note.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 편집본 저장 요청. 길이만 검사한다. 날짜 형식은 저장할 때 Service에서, 제목과 주소 형식은 게시할 때 검사한다. */
public record NoteRequest(
		@NotNull(message = "날짜가 빠졌어요.") String date,
		@NotNull(message = "제목이 빠졌어요.") @Size(max = 200, message = "제목은 200자까지 쓸 수 있어요.") String title,
		@Size(max = 50, message = "카테고리는 50자까지 쓸 수 있어요.") String category,
		@Size(max = 50, message = "기간은 50자까지 쓸 수 있어요.") String period,
		@Size(max = 50, message = "진행 상태는 50자까지 쓸 수 있어요.") String status,
		@NotNull(message = "본문이 빠졌어요.") @Size(max = 100_000, message = "본문은 100,000자까지 쓸 수 있어요.") String body,
		@Size(max = 2000, message = "이미지 주소는 2,000자까지 쓸 수 있어요.") String imageUrl) {
}
