package cloud.mingu.api.error;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

/** 모든 예외를 API 명세서의 오류 형식으로 바꾼다. */
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(AuthenticationException.class)
	ProblemDetail handleUnauthorized(HttpServletRequest request) {
		return withInstance(ErrorCode.UNAUTHORIZED.toProblem(HttpStatus.UNAUTHORIZED), request);
	}

	// 계정이 관리자 하나뿐이라 권한이 부족한 경우는 없다. 403은 CSRF 토큰 문제로만 생긴다.
	@ExceptionHandler(AccessDeniedException.class)
	ProblemDetail handleForbidden(HttpServletRequest request) {
		return withInstance(ErrorCode.CSRF_INVALID.toProblem(HttpStatus.FORBIDDEN), request);
	}

	@ExceptionHandler(ApiException.class)
	ResponseEntity<Object> handleApi(ApiException ex, WebRequest request) {
		return handleExceptionInternal(ex, null, ex.getHeaders(), ex.getStatus(), request);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
		return handleExceptionInternal(ex, null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
	}

	// Spring MVC가 직접 만드는 오류(잘못된 JSON, 없는 주소 등)도 모두 이 메서드를 지난다.
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		if (status.is5xxServerError()) {
			log.error("요청을 처리하지 못했습니다.", ex);
		}
		ProblemDetail problem = withInstance(toProblem(ex, status), ((ServletWebRequest) request).getRequest());
		return super.handleExceptionInternal(ex, problem, headers, status, request);
	}

	private ProblemDetail withInstance(ProblemDetail problem, HttpServletRequest request) {
		problem.setInstance(URI.create(request.getRequestURI()));
		return problem;
	}

	private ProblemDetail toProblem(Exception ex, HttpStatusCode status) {
		if (ex instanceof MethodArgumentNotValidException invalid) {
			List<FieldMessage> errors = invalid.getFieldErrors().stream()
				.map(error -> new FieldMessage(error.getField(), error.getDefaultMessage()))
				.toList();
			ProblemDetail problem = ErrorCode.VALIDATION_FAILED.toProblem(status);
			problem.setProperty("errors", errors);
			return problem;
		}
		if (ex instanceof ApiException api) {
			ProblemDetail problem = api.getCode().toProblem(status);
			if (!api.getErrors().isEmpty()) {
				problem.setProperty("errors", api.getErrors());
			}
			return problem;
		}
		return ErrorCode.from(status).toProblem(status);
	}

}
