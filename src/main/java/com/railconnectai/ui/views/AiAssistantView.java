package com.railconnectai.ui.views;

import com.railconnectai.ai.AiAssistantService;
import com.railconnectai.security.SecurityService;
import com.railconnectai.ui.layout.MainLayout;
import com.railconnectai.users.User;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route(value = "assistant", layout = MainLayout.class)
@PageTitle("AI Railway Assistant | RAILCONNECT AI")
@AnonymousAllowed
public class AiAssistantView extends VerticalLayout {

    private final AiAssistantService assistantService;
    private final SecurityService securityService;
    private final VerticalLayout chatHistory = new VerticalLayout();
    private final TextField inputField = new TextField();

    public AiAssistantView(AiAssistantService assistantService, SecurityService securityService) {
        this.assistantService = assistantService;
        this.securityService = securityService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "960px").set("margin", "0 auto");

        H2 title = new H2("AI Railway Assistant (DEMO MODE)");
        title.getStyle().set("margin", "0");

        Paragraph sub = new Paragraph("Ask about train schedules, arrival deadlines, AC 3 Tier availability, cancellations, or safety reporting.");
        sub.addClassName("rc-muted");

        HorizontalLayout quickPrompts = new HorizontalLayout(
                createPromptChip("Which train reaches Hyderabad before 8 AM?"),
                createPromptChip("Find the fastest train to Mumbai"),
                createPromptChip("How do I report lost luggage?"),
                createPromptChip("What should I do in an emergency?")
        );
        quickPrompts.getStyle().set("flex-wrap", "wrap");

        chatHistory.addClassName("rc-glass-card");
        chatHistory.setWidthFull();
        chatHistory.setMinHeight("320px");
        appendMessage("RAILCONNECT AI", "Hello! Ask me anything about Indian Railways demo schedules, recommendations, or passenger safety.", false);

        inputField.setPlaceholder("Ask a railway question...");
        inputField.setWidthFull();
        Button sendBtn = new Button("Ask AI", VaadinIcon.PAPERPLANE.create(), e -> submitQuery(inputField.getValue()));
        sendBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout inputRow = new HorizontalLayout(inputField, sendBtn);
        inputRow.setWidthFull();
        inputRow.setAlignItems(FlexComponent.Alignment.BASELINE);
        inputRow.expand(inputField);

        add(title, sub, quickPrompts, chatHistory, inputRow);
    }

    private Button createPromptChip(String promptText) {
        Button chip = new Button(promptText, e -> submitQuery(promptText));
        chip.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_CONTRAST);
        return chip;
    }

    private void submitQuery(String query) {
        if (query == null || query.isBlank()) {
            return;
        }
        appendMessage("You", query, true);
        Long userId = securityService.getAuthenticatedUser().map(User::getId).orElse(null);
        var reply = assistantService.ask(query, userId);
        appendMessage("RAILCONNECT AI (" + reply.intent() + ")", reply.answer(), false);
        inputField.clear();
    }

    private void appendMessage(String sender, String text, boolean isUser) {
        Span senderSpan = new Span(sender);
        senderSpan.getStyle().set("font-weight", "700").set("font-size", "0.8rem")
                .set("color", isUser ? "#46D7FF" : "#16C784");

        Paragraph body = new Paragraph(text);
        body.getStyle().set("margin", "0.2rem 0 0 0");

        VerticalLayout bubble = new VerticalLayout(senderSpan, body);
        bubble.setPadding(true);
        bubble.setSpacing(false);
        bubble.setWidthFull();
        bubble.getStyle()
                .set("background", isUser ? "rgba(35, 139, 255, 0.12)" : "rgba(255, 255, 255, 0.04)")
                .set("border", "1px solid rgba(255, 255, 255, 0.08)")
                .set("border-radius", "12px");

        chatHistory.add(bubble);
    }
}
