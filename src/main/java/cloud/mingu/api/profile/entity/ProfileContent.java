package cloud.mingu.api.profile.entity;

import java.time.Instant;

import cloud.mingu.api.content.ContentVersion;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 프로필의 편집본 또는 공개본. 프로필은 하나뿐이라 최대 두 행이고, 처음 저장하기 전에는 행이 없다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProfileContent {

	@Id
	@Enumerated(EnumType.STRING)
	private ContentVersion version;

	private String nameKo;

	private String nameEn;

	private String role;

	private String school;

	/** 줄바꿈으로 나눈 글. 응답에서는 줄 단위 배열이다. */
	private String intro;

	private String interest;

	private String github;

	private String email;

	private String blogImageUrl;

	private String aboutText;

	private Instant updatedAt;

	/** 모든 항목이 비어 있는 상태로 만든다. */
	public ProfileContent(ContentVersion version) {
		this.version = version;
		update("", "", "", "", "", "", "", "", "", "");
	}

	public void copyFrom(ProfileContent other) {
		update(other.nameKo, other.nameEn, other.role, other.school, other.intro, other.interest, other.github, other.email,
				other.blogImageUrl, other.aboutText);
	}

	public void update(String nameKo, String nameEn, String role, String school, String intro, String interest,
			String github, String email, String blogImageUrl, String aboutText) {
		this.nameKo = nameKo;
		this.nameEn = nameEn;
		this.role = role;
		this.school = school;
		this.intro = intro;
		this.interest = interest;
		this.github = github;
		this.email = email;
		this.blogImageUrl = blogImageUrl;
		this.aboutText = aboutText;
		this.updatedAt = Instant.now();
	}

}
