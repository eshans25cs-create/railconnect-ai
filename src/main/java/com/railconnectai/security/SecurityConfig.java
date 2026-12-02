package com.railconnectai.security;

import com.railconnectai.ui.views.LoginView;
import com.vaadin.flow.spring.security.VaadinWebSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@EnableWebSecurity
@EnableMethodSecurity
@Configuration
public class SecurityConfig extends VaadinWebSecurity {

    private final CustomOidcUserService customOidcUserService;

    public SecurityConfig(CustomOidcUserService customOidcUserService) {
        this.customOidcUserService = customOidcUserService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.ignoringRequestMatchers(new AntPathRequestMatcher("/api/v1/**")));

        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(
                        new AntPathRequestMatcher("/api/v1/health"),
                        new AntPathRequestMatcher("/api/v1/auth/**"),
                        new AntPathRequestMatcher("/api/v1/trains/**"),
                        new AntPathRequestMatcher("/api/v1/coaches/**"),
                        new AntPathRequestMatcher("/api/v1/ai/**"),
                        new AntPathRequestMatcher("/api/v1/tracking/**"),
                        new AntPathRequestMatcher("/api/v1/payments/webhook"),
                        new AntPathRequestMatcher("/actuator/health"),
                        new AntPathRequestMatcher("/v3/api-docs/**"),
                        new AntPathRequestMatcher("/swagger-ui/**"),
                        new AntPathRequestMatcher("/images/**")
                ).permitAll()
                .requestMatchers(
                        new AntPathRequestMatcher("/api/v1/bookings/**"),
                        new AntPathRequestMatcher("/api/v1/payments/**"),
                        new AntPathRequestMatcher("/api/v1/notifications/**"),
                        new AntPathRequestMatcher("/api/v1/reports/**"),
                        new AntPathRequestMatcher("/api/v1/admin/**")
                ).authenticated()
        );

        super.configure(http);

        setLoginView(http, LoginView.class);

        http.formLogin(form -> form
                .defaultSuccessUrl("/dashboard", true)
        );

        http.oauth2Login(oauth2 -> oauth2
                .loginPage("/login")
                .userInfoEndpoint(userInfo -> userInfo.oidcUserService(customOidcUserService))
                .defaultSuccessUrl("/dashboard", true)
        );
    }
}
