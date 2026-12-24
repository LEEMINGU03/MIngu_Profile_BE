package cloud.mingu.api.project.entity;

import java.time.Instant;
import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import cloud.mingu.api.content.ContentVersion;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 프로젝트의 편집본 또는 공개본. 프로젝트마다 편집본은 항상 있고, 공개본은 게시했을 때만 있다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProjectContent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Project project;

	@Enumerated(EnumType.STRING)
	private ContentVersion version;

	private String name;

	private String progress;

	private String description;

	private String body;

	@JdbcTypeCode(SqlTypes.JSON)
	private List<InfoRow> infoRows;

	@JdbcTypeCode(SqlTypes.JSON)
	private List<Card> cards;

	private Instant updatedAt;

	public record InfoRow(String label, String value, String url) {
	}

	public record Card(String imageUrl, String label, String color) {
	}

}
