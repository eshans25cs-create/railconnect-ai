package com.railconnectai.ui.views;

import com.railconnectai.authentication.PasswordResetService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("forgot-password")
@PageTitle("Reset Password | RAILCONNECT AI")
@AnonymousAllowed
public class ForgotPasswordView extends VerticalLayout {

    private final PasswordResetService passwordResetService;

    private final EmailField emailField = new EmailField("Registered Email");
    private final TextField otpField = new TextField("6-Digit Reset OTP");
    private final PasswordField newPasswordField = new PasswordField("New Password");
    private final PasswordField confirmPasswordField = new PasswordField("Confirm New Password");
    private final Div demoBanner = new Div();
    private final VerticalLayout resetStepContainer = new VerticalLayout();

    public ForgotPasswordView(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;

        addClassName("rc-auth-container");
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        H1 title = new H1("Reset Your Password");
        title.addClassName("rc-brand");
        title.getStyle().set("margin", "0").set("font-size", "1.4rem");

        Paragraph subtitle = new Paragraph("Verify your identity with a one-time email OTP");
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
        Button sendOtpBtn = new Button("Send Reset OTP", e -> handleSendOtp());
        sendOtpBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        sendOtpBtn.setWidthFull();

        otpField.setWidthFull();
        otpField.setMaxLength(6);
        newPasswordField.setWidthFull();
        newPasswordField.setHelperText("Min 8 chars with uppercase, lowercase, digit & special character");
        confirmPasswordField.setWidthFull();

        Button resetBtn = new Button("Update Password", e -> handleResetPassword());
        resetBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        resetBtn.setWidthFull();

        resetStepContainer.setPadding(false);
        resetStepContainer.setSpacing(true);
        resetStepContainer.setWidthFull();
        resetStepContainer.add(otpField, newPasswordField, confirmPasswordField, resetBtn);
        resetStepContainer.setVisible(false);

        Anchor loginLink = new Anchor("login", "← Back to Sign In");
        loginLink.getStyle().set("color", "#46D7FF").set("font-size", "0.9rem");

        VerticalLayout card = new VerticalLayout(
                title, subtitle, demoBanner, emailField, sendOtpBtn, resetStepContainer, loginLink
        );
        card.addClassName("rc-glass-card");
        card.addClassName("rc-auth-card");
        card.setSpacing(true);
        add(card);
    }

    private void handleSendOtp() {
        try {
            var result = passwordResetService.initiatePasswordReset(emailField.getValue());
            resetStepContainer.setVisible(true);
            emailField.setReadOnly(true);
            if (result.demoOtpPreview() != null) {
                demoBanner.setText("DEMO MODE Reset OTP Preview: " + result.demoOtpPreview());
                demoBanner.setVisible(true);
            }
            Notification n = Notification.show("Reset OTP sent to " + result.targetEmail(),
                    3500, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Notification n = Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private void handleResetPassword() {
        try {
            passwordResetService.resetPassword(
                    emailField.getValue(),
                    otpField.getValue(),
                    newPasswordField.getValue(),
                    confirmPasswordField.getValue()
            );
            UI.getCurrent().navigate("login?reset=true");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Notification n = Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }
}
