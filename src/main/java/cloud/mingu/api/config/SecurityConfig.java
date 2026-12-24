package cloud.mingu.api.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

import jakarta.servlet.DispatcherType;

@Configuration
public class SecurityConfig {

	private static final String[] PUBLIC_GET = {
			"/projects", "/notes", "/note-categories", "/profile", "/guestbook", "/actuator/health"
	};

	// SWAGGER_ENABLED가 true일 때만 화면이 있다. 꺼져 있으면 404다.
	private static final String[] SWAGGER = { "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**" };

	private static final String LOGIN = "/admin/login";

	// 여기서 난 401과 403은 Controller에 닿지 않으므로 ApiExceptionHandler로 직접 넘긴다.
	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http,
			SecurityContextRepository contextRepository, CsrfTokenRepository csrfTokenRepository,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) throws Exception {
		return http
			.cors(Customizer.withDefaults())
			.csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository))
			.securityContext(context -> context.securityContextRepository(contextRepository))
			.authorizeHttpRequests(auth -> auth
				.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				.requestMatchers(HttpMethod.GET, PUBLIC_GET).permitAll()
				.requestMatchers(HttpMethod.GET, SWAGGER).permitAll()
				.requestMatchers(HttpMethod.GET, "/admin/csrf").permitAll()
				.requestMatchers(HttpMethod.POST, LOGIN).permitAll()
				.anyRequest().authenticated())
			.exceptionHandling(handling -> handling
				.authenticationEntryPoint((request, response, ex) ->
					errors.resolveException(request, response, null, ex))
				.accessDeniedHandler((request, response, ex) -> {
					// CSRF 검사가 로그인 검사보다 먼저다. 로그인하지 않은 요청은 403이 아니라 401로 알린다.
					// 로그인 요청은 원래 로그인 전에 하므로 CSRF 오류를 그대로 알린다.
					boolean csrfProblem = LOGIN.equals(request.getRequestURI())
							|| SecurityContextHolder.getContext().getAuthentication() != null;
					errors.resolveException(request, response, null,
						csrfProblem ? ex : new InsufficientAuthenticationException("로그인하지 않은 요청", ex));
				}))
			// 401을 보낸 뒤 원래 주소로 돌려보내지 않으므로, 요청을 기억하려고 세션을 만들지 않게 한다.
			.requestCache(AbstractHttpConfigurer::disable)
			// 로그아웃은 LoginController에서 처리한다. 기본 기능은 로그인하지 않아도 성공으로 응답한다.
			.logout(AbstractHttpConfigurer::disable)
			.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") List<String> allowedOrigins) {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOrigins(allowedOrigins);
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
		config.setAllowedHeaders(List.of(HttpHeaders.CONTENT_TYPE, "X-CSRF-TOKEN"));
		config.setExposedHeaders(List.of(HttpHeaders.RETRY_AFTER));
		config.setAllowCredentials(true);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}

}
