package cloud.mingu.api.profile.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 편집본 저장 요청. 길이만 검사한다. 소개의 길이는 Service에서, 이름이 있는지와 주소 형식은 게시할 때 검사한다. */
public record ProfileRequest(
		@NotNull(message = "프로필이 빠졌어요.") @Valid Profile profile,
		@NotNull(message = "About Me 글이 빠졌어요.") @Size(max = 100_000, message = "About Me 글은 100,000자까지 쓸 수 있어요.") String text) {

	public record Profile(
			@NotNull(message = "이름이 빠졌어요.") @Size(max = 50, message = "이름은 50자까지 쓸 수 있어요.") String nameKo,
			@NotNull(message = "영문 이름이 빠졌어요.") @Size(max = 50, message = "영문 이름은 50자까지 쓸 수 있어요.") String nameEn,
			@NotNull(message = "직무가 빠졌어요.") @Size(max = 100, message = "직무는 100자까지 쓸 수 있어요.") String role,
			@NotNull(message = "학교가 빠졌어요.") @Size(max = 100, message = "학교는 100자까지 쓸 수 있어요.") String school,
			@NotNull(message = "소개가 빠졌어요.") List<@NotNull(message = "소개에 빈 항목이 있어요.") String> intro,
			@NotNull(message = "관심 분야가 빠졌어요.") @Size(max = 100, message = "관심 분야는 100자까지 쓸 수 있어요.") String interest,
			@NotNull(message = "GitHub 아이디가 빠졌어요.") @Size(max = 39, message = "GitHub 아이디는 39자까지 쓸 수 있어요.") String github,
			@NotNull(message = "사진 주소가 빠졌어요.") @Size(max = 2000, message = "사진 주소는 2,000자까지 쓸 수 있어요.") String blogImage,
			@NotNull(message = "이메일이 빠졌어요.") @Size(max = 254, message = "이메일은 254자까지 쓸 수 있어요.") String email) {
	}

}
