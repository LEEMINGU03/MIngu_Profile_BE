package cloud.mingu.api.content;

import java.util.regex.Pattern;

/** 게시할 수 있는 이미지 주소인지 검사한다. 프로젝트, 공부 기록, 프로필이 함께 쓴다. */
public final class ImageUrl {

	// https 주소 또는 사이트 안의 경로. 콜론을 막아 javascript: 같은 형식을, //를 막아 다른 사이트의 주소를 거절한다.
	private static final Pattern ALLOWED = Pattern.compile("https://\\S+|(?!//)[^\\s:\\\\]+");

	private ImageUrl() {
	}

	/** 이미지는 선택 항목이므로 비어 있어도 된다. */
	public static boolean isPublishable(String url) {
		return url == null || url.isEmpty() || ALLOWED.matcher(url).matches();
	}

}
