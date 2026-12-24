package cloud.mingu.api.error;

import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.RequestDispatcher;

/**
 * Controller에 닿기 전에 Filter에서 난 오류를 같은 형식으로 보낸다.
 * 주소가 잘못돼 거절된 요청도 오므로 instance(요청 주소)는 넣지 않는다.
 */
@Hidden
@RestController
class FallbackErrorController implements ErrorController {

	@RequestMapping("/error")
	ProblemDetail error(@RequestAttribute(RequestDispatcher.ERROR_STATUS_CODE) int statusCode) {
		HttpStatusCode status = HttpStatusCode.valueOf(statusCode);
		return ErrorCode.from(status).toProblem(status);
	}

}
