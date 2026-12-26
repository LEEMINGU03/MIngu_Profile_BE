package cloud.mingu.api.note.entity;

import java.time.Instant;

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

/** 공부 기록의 편집본 또는 공개본. 글마다 편집본은 항상 있고, 공개본은 게시했을 때만 있다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NoteContent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Note note;

	@Enumerated(EnumType.STRING)
	private ContentVersion version;

	/** 없으면 미분류 */
	@ManyToOne(fetch = FetchType.LAZY)
	private NoteCategory category;

	private String title;

	/** YYYY-MM-DD 또는 YYYY-MM. 편집본은 비어 있을 수 있다. */
	private String studyDate;

	private String period;

	private String progress;

	private String body;

	private String imageUrl;

	private Instant updatedAt;

	private NoteContent(Note note, ContentVersion version) {
		this.note = note;
		this.version = version;
	}

	public static NoteContent emptyDraft(Note note, String studyDate) {
		NoteContent draft = new NoteContent(note, ContentVersion.DRAFT);
		draft.update(null, "", studyDate, null, null, "", null);
		return draft;
	}

	/** 이 편집본과 내용이 같은 공개본을 만든다. */
	public NoteContent toPublished() {
		NoteContent published = new NoteContent(note, ContentVersion.PUBLISHED);
		published.copyFrom(this);
		return published;
	}

	public void copyFrom(NoteContent other) {
		update(other.category, other.title, other.studyDate, other.period, other.progress, other.body, other.imageUrl);
	}

	public void update(NoteCategory category, String title, String studyDate, String period, String progress, String body,
			String imageUrl) {
		this.category = category;
		this.title = title;
		this.studyDate = studyDate;
		this.period = period;
		this.progress = progress;
		this.body = body;
		this.imageUrl = imageUrl;
		this.updatedAt = Instant.now();
	}

}
