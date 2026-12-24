package cloud.mingu.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/** Swagger 화면의 제목과, 관리자 API를 시험할 때 쓰는 CSRF 토큰 입력란. */
@Configuration
public class SwaggerConfig {

	private static final String CSRF = "X-CSRF-TOKEN";

	@Bean
	OpenAPI openApi() {
		return new OpenAPI()
			.info(new Info().title("mingu.cloud API").version("v1").description("""
					관리자 API 시험 순서
					1. `GET /admin/csrf`로 토큰을 받아 오른쪽 위 **Authorize**에 넣는다.
					2. `POST /admin/login`으로 로그인한다. 세션 쿠키는 브라우저가 자동으로 보낸다.
					3. 로그인하면 토큰이 바뀌므로 1번을 다시 한다."""))
			.components(new Components().addSecuritySchemes(CSRF,
					new SecurityScheme().type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER).name(CSRF)))
			.addSecurityItem(new SecurityRequirement().addList(CSRF));
	}

}
