package com.railconnectai.ui.views;

import com.railconnectai.bookings.BookingService;
import com.railconnectai.bookings.BookingService.BookingSummaryDto;
import com.railconnectai.bookings.BookingStatus;
import com.railconnectai.cancellations.CancellationService;
import com.railconnectai.security.SecurityService;
import com.railconnectai.ui.layout.MainLayout;
import com.railconnectai.users.User;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

@Route(value = "bookings", layout = MainLayout.class)
@PageTitle("My Bookings & Cancellations | RAILCONNECT AI")
@PermitAll
public class MyBookingsView extends VerticalLayout {

    private final BookingService bookingService;
    private final CancellationService cancellationService;
    private final SecurityService securityService;
    private final Grid<BookingSummaryDto> grid = new Grid<>(BookingSummaryDto.class, false);

    public MyBookingsView(BookingService bookingService,
                          CancellationService cancellationService,
                          SecurityService securityService) {
        this.bookingService = bookingService;
        this.cancellationService = cancellationService;
        this.securityService = securityService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "1240px").set("margin", "0 auto");

        H2 title = new H2("My Demo Bookings, Tickets & Refunds");
        title.getStyle().set("margin", "0");

        Button newBookingBtn = new Button("New Booking", e -> UI.getCurrent().navigate(BookingCheckoutView.class));
        newBookingBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        grid.addColumn(BookingSummaryDto::bookingReference).setHeader("Booking Ref").setAutoWidth(true);
        grid.addColumn(b -> b.pnrNumber() != null ? b.pnrNumber() : "PENDING").setHeader("Demo PNR").setAutoWidth(true);
        grid.addColumn(b -> b.trainNumber() + " " + b.trainName()).setHeader("Train").setFlexGrow(1);
        grid.addColumn(b -> b.sourceCode() + " → " + b.destinationCode()).setHeader("Route").setAutoWidth(true);
        grid.addColumn(BookingSummaryDto::journeyDate).setHeader("Date").setAutoWidth(true);
        grid.addColumn(b -> "₹" + b.totalFare()).setHeader("Fare").setAutoWidth(true);
        grid.addColumn(b -> b.status().name()).setHeader("Status").setAutoWidth(true);
        grid.addColumn(b -> b.status() == BookingStatus.CANCELLED
                ? cancellationService.getRefundSummaryForBooking(b.bookingId()).orElse("PENDING")
                : "-").setHeader("Refund Status").setAutoWidth(true);

        grid.addComponentColumn(b -> {
            HorizontalLayout actions = new HorizontalLayout();
            if (b.status() == BookingStatus.CONFIRMED_DEMO) {
                Anchor download = new Anchor("/api/v1/bookings/" + b.bookingId() + "/ticket", "Ticket");
                download.getElement().setAttribute("download", true);
                download.getStyle().set("color", "#46D7FF").set("font-weight", "600");

                Button cancelBtn = new Button("Cancel", e -> openCancelDialog(b));
                cancelBtn.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
                actions.add(download, cancelBtn);
            } else {
                actions.add(new Span("-"));
            }
            return actions;
        }).setHeader("Actions").setAutoWidth(true);
        grid.setAllRowsVisible(true);

        refreshGrid();

        VerticalLayout card = new VerticalLayout(title, newBookingBtn, grid);
        card.addClassName("rc-glass-card");
        card.setWidthFull();
        add(card);
    }

    private void refreshGrid() {
        User user = securityService.getAuthenticatedUser().orElse(null);
        if (user != null) {
            grid.setItems(bookingService.getUserBookings(user.getId()));
        }
    }

    private void openCancelDialog(BookingSummaryDto booking) {
        User user = securityService.getAuthenticatedUser().orElseThrow();
        var preview = cancellationService.previewCancellation(booking.bookingId(), user.getId(), false);

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Confirm Demo Ticket Cancellation");

        Paragraph summary = new Paragraph(
                "Booking: " + preview.bookingReference()
                        + " | Paid: ₹" + preview.totalFarePaid()
                        + " | Demo Cancellation Charge: ₹" + preview.cancellationCharge()
                        + " | Refundable Amount: ₹" + preview.refundableAmount()
        );
        Paragraph notice = new Paragraph(preview.demoRuleNotice());
        notice.addClassName("rc-muted");

        TextField reasonField = new TextField("Cancellation Reason (Optional)");
        reasonField.setWidthFull();
        reasonField.setPlaceholder("Change of plans");

        Button confirmBtn = new Button("Confirm Cancellation & Refund", e -> {
            var res = cancellationService.cancelBooking(
                    booking.bookingId(), reasonField.getValue(), user.getId(), false);
            dialog.close();
            refreshGrid();
            Notification n = Notification.show(
                    "Cancelled (" + res.cancellationReference() + "). Sandbox refund ₹"
                            + res.refundAmount() + " " + res.refundStatus() + ".",
                    4500, Notification.Position.TOP_CENTER);
            n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        });
        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);

        Button closeBtn = new Button("Keep Ticket", e -> dialog.close());
        dialog.add(new VerticalLayout(summary, notice, reasonField));
        dialog.getFooter().add(closeBtn, confirmBtn);
        dialog.open();
    }
}
