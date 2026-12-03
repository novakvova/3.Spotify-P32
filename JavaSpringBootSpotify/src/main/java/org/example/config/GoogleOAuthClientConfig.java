package org.example.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

/**
 * Реєструє Google OAuth2-клієнт лише тоді, коли в .env задані
 * {@code GOOGLE_CLIENT_ID} і {@code GOOGLE_CLIENT_SECRET}.
 *
 * <p>Завдяки цьому застосунок запускається без налаштованого Google-входу:
 * кнопка на фронтенді просто покаже "тимчасово недоступний", а не впаде
 * з помилкою створення біна.</p>
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnExpression(
        "'${GOOGLE_CLIENT_ID:}' != '' and '${GOOGLE_CLIENT_SECRET:}' != ''")
public class GoogleOAuthClientConfig {

    @Bean
    public ClientRegistrationRepository clientRegistrationRepository(
            @org.springframework.beans.factory.annotation.Value("${GOOGLE_CLIENT_ID}") String clientId,
            @org.springframework.beans.factory.annotation.Value("${GOOGLE_CLIENT_SECRET}") String clientSecret) {

        ClientRegistration registration = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(clientId.trim())
                .clientSecret(clientSecret.trim())
                .scope("openid", "profile", "email")
                .build();

        return new InMemoryClientRegistrationRepository(registration);
    }
}
