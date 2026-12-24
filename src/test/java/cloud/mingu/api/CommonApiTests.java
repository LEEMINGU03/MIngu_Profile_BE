package cloud.mingu.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

/** 1단계 완료 조건: 접근 규칙, 오류 형식, CORS */
@SpringBootTest(properties = "app.cors.allowed-origins=http://localhost:5173,https://mingu.cloud")
@AutoConfigureMockMvc
@Import(CommonApiTests.TestController.class)
class CommonApiTests {

	@Autowired
	MockMvc mvc;

	@RestController
	static class TestController {

		record Input(@Size(max = 3, message = "3자까지 쓸 수 있어요.") String text) {
		}

		@GetMapping("/test/failure")
		void failure() {
			throw new IllegalStateException("비밀 원인");
		}

		@PostMapping("/test/input")
		void input(@Valid @RequestBody Input input) {
		}

	}

	@Test
	void 로그인하지_않으면_관리자_API는_401이다() throws Exception {
		mvc.perform(get("/admin/projects"))
			.andExpect(status().isUnauthorized())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.type").value("about:blank"))
			.andExpect(jsonPath("$.title").value("Unauthorized"))
			.andExpect(jsonPath("$.status").value(401))
			.andExpect(jsonPath("$.instance").value("/admin/projects"))
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
			.andExpect(jsonPath("$.errors").doesNotExist())
			.andExpect(cookie().doesNotExist("JSESSIONID"));
	}

	@Test
	void 로그인하지_않으면_CSRF_토큰이_없는_변경_요청도_401이다() throws Exception {
		mvc.perform(post("/admin/projects"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void 공개하지_않은_주소는_기본으로_막는다() throws Exception {
		mvc.perform(get("/unknown")).andExpect(status().isUnauthorized());
		mvc.perform(post("/projects").with(csrf())).andExpect(status().isUnauthorized());
		mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
	}

	@Test
	void 브라우저로_열어도_로그인_화면으로_보내지_않는다() throws Exception {
		mvc.perform(get("/login").accept(MediaType.TEXT_HTML))
			.andExpect(status().isUnauthorized())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void 상태_확인은_로그인_없이_열린다() throws Exception {
		mvc.perform(get("/actuator/health")).andExpect(status().isOk());
	}

	@Test
	void Swagger를_켜지_않으면_API_목록이_없다() throws Exception {
		mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
		mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isNotFound());
	}

	@Test
	void 로그인했어도_CSRF_토큰이_없으면_403이다() throws Exception {
		mvc.perform(post("/test/input").with(user("admin")))
			.andExpect(status().isForbidden())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("CSRF_INVALID"));
	}

	@Test
	void 없는_주소는_404다() throws Exception {
		mvc.perform(get("/unknown").with(user("admin")))
			.andExpect(status().isNotFound())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.instance").value("/unknown"))
			.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void 서버_오류의_원인은_응답에_없다() throws Exception {
		mvc.perform(get("/test/failure").with(user("admin")))
			.andExpect(status().isInternalServerError())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
			.andExpect(content().string(not(containsString("비밀 원인"))))
			.andExpect(content().string(not(containsString("IllegalState"))));
	}

	@Test
	void 입력_오류는_항목별_이유를_보낸다() throws Exception {
		mvc.perform(post("/test/input").with(user("admin")).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"1234\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[0].field").value("text"))
			.andExpect(jsonPath("$.errors[0].message").value("3자까지 쓸 수 있어요."));
	}

	@Test
	void 읽을_수_없는_JSON은_BAD_REQUEST다() throws Exception {
		mvc.perform(post("/test/input").with(user("admin")).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("BAD_REQUEST"));
	}

	@Test
	void 허용한_FE_주소는_쿠키를_보내고_응답을_읽을_수_있다() throws Exception {
		for (String origin : new String[] { "http://localhost:5173", "https://mingu.cloud" }) {
			mvc.perform(options("/admin/projects").header("Origin", origin)
					.header("Access-Control-Request-Method", "PUT")
					.header("Access-Control-Request-Headers", "content-type,x-csrf-token"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", origin))
				.andExpect(header().string("Access-Control-Allow-Credentials", "true"));
		}
		// 오류 응답에도 CORS 헤더가 있어야 FE가 code를 읽는다
		mvc.perform(get("/admin/projects").header("Origin", "http://localhost:5173"))
			.andExpect(status().isUnauthorized())
			.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
			.andExpect(header().string("Access-Control-Expose-Headers", "Retry-After"));
	}

	@Test
	void 다른_주소는_거절한다() throws Exception {
		mvc.perform(get("/actuator/health").header("Origin", "https://evil.example"))
			.andExpect(status().isForbidden())
			.andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
	}

}
