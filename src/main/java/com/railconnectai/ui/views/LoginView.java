package com.railconnectai.ui.views;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import org.springframework.beans.factory.annotation.Value;

@Route("login")
@PageTitle("Sign In | RAILCONNECT AI")
@AnonymousAllowed
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final LoginForm loginForm = new LoginForm();
    private final Span statusBanner = new Span();
    private final boolean googleOAuthConfigured;

    public LoginView(@Value("${spring.security.oauth2.client.registration.google.client-id:demo-disabled}") String googleClientId) {
        this.googleOAuthConfigured = googleClientId != null && !googleClientId.isBlank() && !"demo-disabled".equals(googleClientId);

        addClassName("rc-auth-container");
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        H1 brand = new H1("RAILCONNECT AI");
        brand.addClassName("rc-brand");
        brand.getStyle().set("margin", "0");

        Paragraph subtitle = new Paragraph("Sign in to your passenger account");
        subtitle.addClassName("rc-muted");
        subtitle.getStyle().set("margin", "0 0 0.5rem 0");

        statusBanner.setVisible(false);
        statusBanner.addClassName("rc-pill-success");

        LoginI18n i18n = LoginI18n.createDefault();
        i18n.getForm().setTitle("Passenger Login");
        i18n.getForm().setUsername("Email Address");
        i18n.getForm().setPassword("Password");
        i18n.getForm().setSubmit("Sign In");
        i18n.getForm().setForgotPassword("Forgot Password?");
        loginForm.setI18n(i18n);
        loginForm.setAction("login");
        loginForm.addForgotPasswordListener(e -> UI.getCurrent().navigate(ForgotPasswordView.class));

        Button googleBtn = new Button("Continue with Google", VaadinIcon.GLOBE.create(), e -> {
            if (googleOAuthConfigured) {
                UI.getCurrent().getPage().setLocation("/oauth2/authorization/google");
            } else {
                Notification.show("Google OAuth 2.0 requires GOOGLE_CLIENT_ID & GOOGLE_CLIENT_SECRET in .env (Phase 2).",
                        4000, Notification.Position.TOP_CENTER);
            }
        });
        googleBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        googleBtn.setWidthFull();

        Div demoHint = new Div();
        demoHint.getStyle()
                .set("background", "rgba(35, 139, 255, 0.08)")
                .set("border", "1px solid rgba(35, 139, 255, 0.25)")
                .set("border-radius", "10px")
                .set("padding", "0.75rem")
                .set("font-size", "0.82rem")
                .set("width", "100%");
        demoHint.setText("Demo Passenger: passenger@railconnect.demo / DemoPass@123");

        Anchor registerLink = new Anchor("register", "New passenger? Create an account");
        registerLink.getStyle().set("color", "#46D7FF").set("font-size", "0.9rem");

        Anchor homeLink = new Anchor("", "← Back to Home");
        homeLink.getStyle().set("color", "#A8B3C4").set("font-size", "0.85rem");

        VerticalLayout card = new VerticalLayout(brand, subtitle, statusBanner, loginForm, googleBtn, demoHint, registerLink, homeLink);
        card.addClassName("rc-glass-card");
        card.addClassName("rc-auth-card");
        card.setAlignItems(Alignment.CENTER);
        card.setSpacing(true);

        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        var params = event.getLocation().getQueryParameters().getParameters();
        if (params.containsKey("error")) {
            loginForm.setError(true);
        }
        if (params.containsKey("registered")) {
            statusBanner.setText("Account created! Please check your email OTP.");
            statusBanner.setVisible(true);
        }
        if (params.containsKey("verified")) {
            statusBanner.setText("Email verified successfully! You can now sign in.");
            statusBanner.setVisible(true);
        }
        if (params.containsKey("reset")) {
            statusBanner.setText("Password reset successfully! Sign in with your new password.");
            statusBanner.setVisible(true);
        }
    }
}
