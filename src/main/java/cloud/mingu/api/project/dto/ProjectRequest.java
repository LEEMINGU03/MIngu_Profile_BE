package cloud.mingu.api.project.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 편집본 저장 요청. 길이와 형식만 검사한다. 이름이 있는지와 주소 형식은 게시할 때 검사한다. */
public record ProjectRequest(
		@NotNull(message = "이름이 빠졌어요.") @Size(max = 100, message = "이름은 100자까지 쓸 수 있어요.") String name,
		@NotNull(message = "진행 상태가 빠졌어요.") @Size(max = 50, message = "진행 상태는 50자까지 쓸 수 있어요.") String status,
		@NotNull(message = "한 줄 소개가 빠졌어요.") @Size(max = 300, message = "한 줄 소개는 300자까지 쓸 수 있어요.") String desc,
		@NotNull(message = "정보가 빠졌어요.") @Size(max = 20, message = "정보는 20줄까지 넣을 수 있어요.")
		List<@NotNull(message = "정보에 빈 줄이 있어요.") @Valid Row> rows,
		@NotNull(message = "카드가 빠졌어요.") @Size(max = 3, message = "카드는 3장까지 넣을 수 있어요.")
		List<@NotNull(message = "카드에 빈 항목이 있어요.") @Valid Card> cards,
		@Size(max = 100_000, message = "본문은 100,000자까지 쓸 수 있어요.") String body) {

	/** JSON에서는 [항목, 내용] 또는 [항목, 내용, 링크] 배열이다. */
	@JsonFormat(shape = JsonFormat.Shape.ARRAY)
	@JsonPropertyOrder({ "label", "value", "url" })
	public record Row(
			@NotNull(message = "정보의 항목이 빠졌어요.") @Size(max = 50, message = "정보의 항목은 50자까지 쓸 수 있어요.") String label,
			@NotNull(message = "정보의 내용이 빠졌어요.") @Size(max = 300, message = "정보의 내용은 300자까지 쓸 수 있어요.") String value,
			@Size(max = 2000, message = "정보의 링크는 2,000자까지 쓸 수 있어요.") String url) {
	}

	public record Card(
			@Size(max = 2000, message = "카드의 이미지 주소는 2,000자까지 쓸 수 있어요.") String imageUrl,
			@Size(max = 50, message = "카드의 글자는 50자까지 쓸 수 있어요.") String label,
			@Pattern(regexp = "#[0-9a-fA-F]{6}", message = "카드의 색은 #rrggbb 형식이어야 해요.") String color) {
	}

}
