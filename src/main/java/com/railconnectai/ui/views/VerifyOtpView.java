package com.railconnectai.ui.views;

import com.railconnectai.authentication.RegistrationService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("verify-otp")
@PageTitle("Verify Email OTP | RAILCONNECT AI")
@AnonymousAllowed
public class VerifyOtpView extends VerticalLayout implements BeforeEnterObserver {

    private final RegistrationService registrationService;
    private final EmailField emailField = new EmailField("Registered Email");
    private final TextField otpField = new TextField("6-Digit Verification OTP");
    private final Div demoBanner = new Div();

    public VerifyOtpView(RegistrationService registrationService) {
        this.registrationService = registrationService;

        addClassName("rc-auth-container");
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        H1 title = new H1("Verify Your Email");
        title.addClassName("rc-brand");
        title.getStyle().set("margin", "0").set("font-size", "1.4rem");

        Paragraph subtitle = new Paragraph("Enter the 6-digit OTP sent to your email address");
        subtitle.addClassName("rc-muted");
        subtitle.getStyle().set("margin", "0").set("font-size", "0.9rem");

        demoBanner.setVisible(false);
        demoBanner.getStyle()
                .set("background", "rgba(255, 181, 71, 0.14)")
                .set("border", "1px solid rgba(255, 181, 71, 0.35)")
                .set("border-radius", "10px")
                .set("padding", "0.75rem")
                .set("font-size", "0.85rem")
                .set("width", "100%");

        emailField.setWidthFull();
        otpField.setWidthFull();
        otpField.setMaxLength(6);
        otpField.setPlaceholder("123456");

        Button verifyBtn = new Button("Verify & Activate Account", e -> handleVerify());
        verifyBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        verifyBtn.setWidthFull();

        Button resendBtn = new Button("Resend OTP", e -> handleResend());
        resendBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        resendBtn.setWidthFull();

        Anchor loginLink = new Anchor("login", "← Back to Sign In");
        loginLink.getStyle().set("color", "#46D7FF").set("font-size", "0.9rem");

        VerticalLayout card = new VerticalLayout(
                title, subtitle, demoBanner, emailField, otpField, verifyBtn, resendBtn, loginLink
        );
        card.addClassName("rc-glass-card");
        card.addClassName("rc-auth-card");
        card.setSpacing(true);
        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        var params = event.getLocation().getQueryParameters().getParameters();
        if (params.containsKey("email") && !params.get("email").isEmpty()) {
            emailField.setValue(params.get("email").get(0));
        }
        Object preview = VaadinSession.getCurrent().getAttribute("demoOtpPreview");
        if (preview != null) {
            demoBanner.setText("DEMO MODE OTP Preview (no local SMTP): " + preview);
            demoBanner.setVisible(true);
            VaadinSession.getCurrent().setAttribute("demoOtpPreview", null);
        }
    }

    private void handleVerify() {
        try {
            registrationService.verifyRegistrationOtp(emailField.getValue(), otpField.getValue());
            UI.getCurrent().navigate("login?verified=true");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Notification n = Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private void handleResend() {
        try {
            var result = registrationService.resendRegistrationOtp(emailField.getValue());
            if (result.demoOtpPreview() != null) {
                demoBanner.setText("DEMO MODE OTP Preview (no local SMTP): " + result.demoOtpPreview());
                demoBanner.setVisible(true);
            }
            Notification n = Notification.show("A new OTP has been sent to " + result.targetEmail(),
                    3500, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Notification n = Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }
}
