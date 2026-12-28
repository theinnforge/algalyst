package com.algalyst.identity;

import com.algalyst.foundation.api.ApiErrors.ErrorBody;
import com.algalyst.foundation.api.RequestIds;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class AuthSecurity {
  @Bean
  CookieCsrfTokenRepository csrfRepository(AuthSettings settings) {
    CookieCsrfTokenRepository repository = new CookieCsrfTokenRepository();
    repository.setCookieName(settings.cookie("csrf"));
    repository.setHeaderName("X-CSRF-TOKEN");
    repository.setCookieCustomizer(
        cookie -> cookie.httpOnly(true).secure(settings.secure()).sameSite("Strict").path("/"));
    return repository;
  }

  @Bean
  SecurityFilterChain security(
      HttpSecurity http,
      Sessions sessions,
      SessionCookies cookies,
      CookieCsrfTokenRepository csrf,
      Clock clock,
      ObjectMapper mapper)
      throws Exception {
    http.formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable)
        .requestCache(AbstractHttpConfigurer::disable)
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(config ->
            config
                .csrfTokenRepository(csrf)
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                .ignoringRequestMatchers("/api/v1/health"))
        .authorizeHttpRequests(auth ->
            auth.dispatcherTypeMatchers(DispatcherType.ERROR)
                .permitAll()
                .requestMatchers("/api/v1/health", "/error")
                .permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/auth/csrf")
                .permitAll()
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/auth/request",
                    "/api/v1/auth/verify",
                    "/api/v1/auth/refresh")
                .permitAll()
                .anyRequest()
                .authenticated())
        .exceptionHandling(errors ->
            errors
                .authenticationEntryPoint((request, response, failure) ->
                    writeError(request, response, 401, clock, mapper))
                .accessDeniedHandler((request, response, failure) ->
                    writeError(request, response, 403, clock, mapper)))
        .addFilterBefore(
            new OncePerRequestFilter() {
              @Override
              protected boolean shouldNotFilter(HttpServletRequest request) {
                return request.getServletPath().equals("/api/v1/health");
              }

              @Override
              protected void doFilterInternal(
                  HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                  throws ServletException, IOException {
                AuthData.Principal principal;
                try {
                  principal = sessions.authenticate(cookies.read(request, "access"));
                } catch (DataAccessException failure) {
                  writeError(request, response, 500, clock, mapper);
                  return;
                }
                if (principal != null) {
                  SecurityContextHolder.getContext()
                      .setAuthentication(
                          UsernamePasswordAuthenticationToken.authenticated(
                              principal, null, List.of()));
                }
                chain.doFilter(request, response);
              }
            },
            UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }

  private static void writeError(
      HttpServletRequest request,
      HttpServletResponse response,
      int status,
      Clock clock,
      ObjectMapper mapper)
      throws IOException {
    response.setStatus(status);
    response.setContentType("application/json");
    response.setHeader("Cache-Control", "no-store");
    mapper.writeValue(
        response.getWriter(),
        new ErrorBody(
            status == 401 ? "AUTH_REQUIRED" : status == 500 ? "INTERNAL_ERROR" : "REQUEST_REJECTED",
            status == 401 ? "Please sign in to continue." : "The request could not be completed.",
            (String) request.getAttribute(RequestIds.ATTRIBUTE),
            clock.millis()));
  }
}
