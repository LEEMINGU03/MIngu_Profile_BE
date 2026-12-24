package cloud.mingu.api.project.dto;

import java.util.List;

import org.springframework.util.StringUtils;

import com.fasterxml.jackson.annotation.JsonInclude;

import cloud.mingu.api.project.entity.ProjectContent;

/** 공개 API와 관리자 API의 프로젝트. DB와 이름이 다른 항목(progress → status, description → desc)을 여기서 바꾼다. */
public record ProjectResponse(String id, String name, String status, String desc, List<List<String>> rows, List<Card> cards,
		@JsonInclude(JsonInclude.Include.NON_EMPTY) String body) {

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	public record Card(String imageUrl, String label, String color) {
	}

	public static ProjectResponse from(ProjectContent content) {
		return new ProjectResponse(
				content.getProject().getId().toString(),
				content.getName(),
				content.getProgress(),
				content.getDescription(),
				content.getInfoRows().stream().map(ProjectResponse::toRow).toList(),
				content.getCards().stream().map(card -> new Card(card.imageUrl(), card.label(), card.color())).toList(),
				content.getBody());
	}

	/** [항목, 내용] 또는 [항목, 내용, 링크] */
	private static List<String> toRow(ProjectContent.InfoRow row) {
		return StringUtils.hasText(row.url())
				? List.of(row.label(), row.value(), row.url())
				: List.of(row.label(), row.value());
	}

}
