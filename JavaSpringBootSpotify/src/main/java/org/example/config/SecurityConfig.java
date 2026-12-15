package org.example.config;

import lombok.RequiredArgsConstructor;
import org.example.data.constants.RolesConstants;
import org.example.services.JwtAuthenticationFilter;
import org.example.services.oauth.OAuth2LoginFailureHandler;
import org.example.services.oauth.OAuth2LoginSuccessHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;
    private final OAuth2LoginFailureHandler oAuth2LoginFailureHandler;

    /**
     * Google-клієнт реєструється лише за наявності GOOGLE_CLIENT_ID/SECRET.
     * ObjectProvider дозволяє застосунку запускатися і без налаштованого OAuth.
     */
    private final ObjectProvider<ClientRegistrationRepository> clientRegistrationRepositoryProvider;

    @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173,https://sonora.itstep.click}")
    private List<String> allowedOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html",
                                "/v3/api-docs/**", "/swagger-resources/**", "/webjars/**").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/songs/**",
                                "/api/albums/**",
                                "/api/artists/**",
                                "/api/genres/**",
                                "/api/search/**").permitAll()
                        .requestMatchers("/images/**", "/uploads/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/songs/*/play").permitAll()
                        .requestMatchers("/api/analytics/**").hasAuthority(RolesConstants.AdminRole)
                        .requestMatchers("/api/admin/**").hasAuthority(RolesConstants.AdminRole)
                        .requestMatchers("/api/roles/**").hasAuthority(RolesConstants.AdminRole)
                        .requestMatchers(HttpMethod.POST,
                                "/api/songs/**",
                                "/api/albums/**",
                                "/api/artists/**",
                                "/api/genres/**").hasAuthority(RolesConstants.AdminRole)
                        .requestMatchers(HttpMethod.PUT,
                                "/api/songs/**",
                                "/api/albums/**",
                                "/api/artists/**",
                                "/api/genres/**").hasAuthority(RolesConstants.AdminRole)
                        .requestMatchers(HttpMethod.PATCH,
                                "/api/songs/**",
                                "/api/albums/**",
                                "/api/artists/**",
                                "/api/genres/**").hasAuthority(RolesConstants.AdminRole)
                        .requestMatchers(HttpMethod.DELETE,
                                "/api/songs/**",
                                "/api/albums/**",
                                "/api/artists/**",
                                "/api/genres/**").hasAuthority(RolesConstants.AdminRole)
                        .anyRequest().authenticated())
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                // Для API коректніше повертати 401, а не редірект на форму логіну
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));

        ClientRegistrationRepository clientRegistrationRepository =
                clientRegistrationRepositoryProvider.getIfAvailable();

        if (clientRegistrationRepository != null) {
            // PKCE (S256) додатково захищає authorization code навіть для
            // конфіденційного клієнта (Google підтримує PKCE для web-клієнтів).
            DefaultOAuth2AuthorizationRequestResolver authorizationRequestResolver =
                    new DefaultOAuth2AuthorizationRequestResolver(
                            clientRegistrationRepository, "/oauth2/authorization");
            authorizationRequestResolver.setAuthorizationRequestCustomizer(
                    OAuth2AuthorizationRequestCustomizers.withPkce());

            http.oauth2Login(oauth2 -> oauth2
                    .authorizationEndpoint(endpoint -> endpoint
                            .authorizationRequestResolver(authorizationRequestResolver))
                    .successHandler(oAuth2LoginSuccessHandler)
                    .failureHandler(oAuth2LoginFailureHandler));
        }

        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Authorization"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
