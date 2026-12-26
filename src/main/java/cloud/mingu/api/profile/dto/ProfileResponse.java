package cloud.mingu.api.profile.dto;

import java.util.List;

import cloud.mingu.api.profile.entity.ProfileContent;

/** 공개 API와 관리자 API의 프로필. 비어 있는 항목도 빈 문자열로 보낸다. */
public record ProfileResponse(Profile profile, String text) {

	public record Profile(String nameKo, String nameEn, String role, String school, List<String> intro, String interest,
			String github, String blogImage, String email) {
	}

	public static ProfileResponse from(ProfileContent content) {
		return new ProfileResponse(
				new Profile(content.getNameKo(), content.getNameEn(), content.getRole(), content.getSchool(),
						toLines(content.getIntro()), content.getInterest(), content.getGithub(), content.getBlogImageUrl(),
						content.getEmail()),
				content.getAboutText());
	}

	/** 끝의 빈 줄도 남긴다. 줄을 바꾼 직후에 자동 저장돼도 입력한 줄바꿈이 사라지지 않는다. */
	private static List<String> toLines(String intro) {
		return intro.isEmpty() ? List.of() : List.of(intro.split("\n", -1));
	}

}
