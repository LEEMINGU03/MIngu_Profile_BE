package cloud.mingu.api.error;

import java.net.URI;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

import lombok.RequiredArgsConstructor;

/** API 명세서의 오류 code. 새 code는 쓰는 기능을 만들 때 추가한다. */
@RequiredArgsConstructor
public enum ErrorCode {

	VALIDATION_FAILED("입력한 내용을 확인해 주세요."),
	BAD_REQUEST("요청 형식이 올바르지 않습니다."),
	UNAUTHORIZED("로그인이 필요합니다."),
	LOGIN_FAILED("아이디 또는 비밀번호가 맞지 않습니다."),
	CSRF_INVALID("CSRF 토큰이 없거나 올바르지 않습니다."),
	NOT_FOUND("찾을 수 없습니다."),
	NOT_PUBLISHABLE("게시하려면 내용을 확인해 주세요."),
	ORDER_MISMATCH("프로젝트 목록이 바뀌었습니다. 다시 불러와 주세요."),
	TOO_MANY_REQUESTS("잠시 후 다시 시도해 주세요."),
	INTERNAL_ERROR("서버에 문제가 생겼습니다.");

	private final String detail;

	public ProblemDetail toProblem(HttpStatusCode status) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setType(URI.create("about:blank"));
		problem.setProperty("code", name());
		return problem;
	}

	/** 따로 정한 code가 없는 오류(405, 415 등)는 상태 코드만 보고 고른다. */
	static ErrorCode from(HttpStatusCode status) {
		if (status.is5xxServerError()) {
			return INTERNAL_ERROR;
		}
		return status.value() == 404 ? NOT_FOUND : BAD_REQUEST;
	}

}
