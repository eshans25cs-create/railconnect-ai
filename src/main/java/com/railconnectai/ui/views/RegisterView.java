package com.railconnectai.ui.views;

import com.railconnectai.authentication.RegistrationRequest;
import com.railconnectai.authentication.RegistrationService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.BeanValidationBinder;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("register")
@PageTitle("Create Account | RAILCONNECT AI")
@AnonymousAllowed
public class RegisterView extends VerticalLayout {

    private final RegistrationService registrationService;
    private final Binder<RegistrationRequest> binder = new BeanValidationBinder<>(RegistrationRequest.class);

    public RegisterView(RegistrationService registrationService) {
        this.registrationService = registrationService;

        addClassName("rc-auth-container");
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);

        H1 brand = new H1("Create Passenger Account");
        brand.addClassName("rc-brand");
        brand.getStyle().set("margin", "0").set("font-size", "1.4rem");

        Paragraph subtitle = new Paragraph("Join RAILCONNECT AI for intelligent railway booking & safety");
        subtitle.addClassName("rc-muted");
        subtitle.getStyle().set("margin", "0").set("font-size", "0.9rem");

        TextField fullName = new TextField("Full Name");
        fullName.setWidthFull();
        fullName.setPlaceholder("e.g. Aarav Sharma");

        EmailField email = new EmailField("Email Address");
        email.setWidthFull();
        email.setPlaceholder("name@example.com");

        TextField mobileNumber = new TextField("Mobile Number (+91)");
        mobileNumber.setWidthFull();
        mobileNumber.setPlaceholder("9876543210");

        PasswordField password = new PasswordField("Password");
        password.setWidthFull();
        password.setHelperText("Min 8 chars with uppercase, lowercase, digit & special character");

        PasswordField confirmPassword = new PasswordField("Confirm Password");
        confirmPassword.setWidthFull();

        Checkbox termsAccepted = new Checkbox("I accept the Terms of Service & Privacy Policy");

        binder.bind(fullName, "fullName");
        binder.bind(email, "email");
        binder.bind(mobileNumber, "mobileNumber");
        binder.bind(password, "password");
        binder.bind(confirmPassword, "confirmPassword");
        binder.bind(termsAccepted, "termsAccepted");

        RegistrationRequest bean = new RegistrationRequest();
        binder.setBean(bean);

        Button submitBtn = new Button("Create Account", e -> handleSubmit(bean));
        submitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        submitBtn.setWidthFull();

        Anchor loginLink = new Anchor("login", "Already have an account? Sign in");
        loginLink.getStyle().set("color", "#46D7FF").set("font-size", "0.9rem");

        VerticalLayout card = new VerticalLayout(
                brand, subtitle, fullName, email, mobileNumber, password, confirmPassword,
                termsAccepted, submitBtn, loginLink
        );
        card.addClassName("rc-glass-card");
        card.addClassName("rc-auth-card");
        card.setSpacing(true);

        add(card);
    }

    private void handleSubmit(RegistrationRequest bean) {
        if (!binder.validate().isOk()) {
            return;
        }
        try {
            var outcome = registrationService.registerPassenger(bean);
            if (outcome.otpResult().demoOtpPreview() != null) {
                com.vaadin.flow.server.VaadinSession.getCurrent()
                        .setAttribute("demoOtpPreview", outcome.otpResult().demoOtpPreview());
            }
            UI.getCurrent().navigate("verify-otp?email=" + outcome.user().getEmail());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Notification n = Notification.show(ex.getMessage(), 4000, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }
}
