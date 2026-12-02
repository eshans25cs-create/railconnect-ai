package com.railconnectai.ui.layout;

import com.railconnectai.security.SecurityService;
import com.railconnectai.ui.views.AdminDashboardView;
import com.railconnectai.ui.views.AiAssistantView;
import com.railconnectai.ui.views.AvailabilityAndBerthView;
import com.railconnectai.ui.views.BookingCheckoutView;
import com.railconnectai.ui.views.CoachExperienceView;
import com.railconnectai.ui.views.DashboardView;
import com.railconnectai.ui.views.IncidentReportView;
import com.railconnectai.ui.views.LandingView;
import com.railconnectai.ui.views.LuggageReportView;
import com.railconnectai.ui.views.MyBookingsView;
import com.railconnectai.ui.views.TrainSearchView;
import com.railconnectai.ui.views.TrainTrackingView;
import com.railconnectai.users.User;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import org.springframework.beans.factory.annotation.Value;

public class MainLayout extends AppLayout {

    private final SecurityService securityService;

    public MainLayout(SecurityService securityService,
                      @Value("${railconnect.mode:DEMO}") String operatingMode) {
        this.securityService = securityService;

        setPrimarySection(Section.DRAWER);
        buildHeader(operatingMode);
        buildDrawer();
    }

    private void buildHeader(String operatingMode) {
        DrawerToggle toggle = new DrawerToggle();

        H1 brand = new H1("RAILCONNECT AI");
        brand.addClassName("rc-brand");
        brand.getStyle().set("margin", "0");

        Span demoBadge = new Span(operatingMode + " MODE");
        demoBadge.addClassName("rc-demo-badge");

        HorizontalLayout left = new HorizontalLayout(toggle, brand, demoBadge);
        left.setAlignItems(FlexComponent.Alignment.CENTER);
        left.setSpacing(true);

        HorizontalLayout right = new HorizontalLayout();
        right.setAlignItems(FlexComponent.Alignment.CENTER);
        right.setSpacing(true);

        Button notifBtn = new Button(new Icon(VaadinIcon.BELL), e ->
                Notification.show("Notifications: Phase 1 demo mode active. No unread alerts.", 3000, Notification.Position.TOP_END));
        notifBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        notifBtn.getElement().setAttribute("aria-label", "Notifications");

        if (securityService.isAuthenticated()) {
            String displayName = securityService.getAuthenticatedUser()
                    .map(User::getFullName)
                    .orElse("Passenger");

            MenuBar profileMenu = new MenuBar();
            profileMenu.addThemeVariants(MenuBarVariant.LUMO_TERTIARY);
            var userItem = profileMenu.addItem(displayName);
            userItem.getSubMenu().addItem("Dashboard", e -> UI.getCurrent().navigate(DashboardView.class));
            userItem.getSubMenu().addItem("Sign Out", e -> securityService.logout());

            right.add(notifBtn, profileMenu);
        } else {
            Button loginBtn = new Button("Sign In", e -> UI.getCurrent().navigate("login"));
            loginBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

            Button registerBtn = new Button("Get Started", e -> UI.getCurrent().navigate("register"));
            registerBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

            right.add(loginBtn, registerBtn);
        }

        HorizontalLayout header = new HorizontalLayout(left, right);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        addToNavbar(header);
    }

    private void buildDrawer() {
        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Home", LandingView.class, VaadinIcon.HOME.create()));
        nav.addItem(new SideNavItem("Passenger Dashboard", DashboardView.class, VaadinIcon.DASHBOARD.create()));
        nav.addItem(new SideNavItem("AI Train Search", TrainSearchView.class, VaadinIcon.TRAIN.create()));
        nav.addItem(new SideNavItem("Seat Availability & Berths", AvailabilityAndBerthView.class, VaadinIcon.GRID_SMALL.create()));
        nav.addItem(new SideNavItem("Coach Walkthrough", CoachExperienceView.class, VaadinIcon.CUBE.create()));
        nav.addItem(new SideNavItem("Book & UPI Sandbox", BookingCheckoutView.class, VaadinIcon.CREDIT_CARD.create()));
        nav.addItem(new SideNavItem("My Bookings & Tickets", MyBookingsView.class, VaadinIcon.TICKET.create()));
        nav.addItem(new SideNavItem("Live Train Tracking", TrainTrackingView.class, VaadinIcon.MAP_MARKER.create()));
        nav.addItem(new SideNavItem("Lost Luggage Report", LuggageReportView.class, VaadinIcon.SUITCASE.create()));
        nav.addItem(new SideNavItem("Safety & SOS Report", IncidentReportView.class, VaadinIcon.SHIELD.create()));
        nav.addItem(new SideNavItem("AI Railway Assistant", AiAssistantView.class, VaadinIcon.COMMENT_O.create()));

        boolean isStaff = securityService.getAuthenticatedUser()
                .map(u -> u.getRoles().stream().anyMatch(r -> !"ROLE_PASSENGER".equals(r.getName())))
                .orElse(false);
        if (isStaff) {
            nav.addItem(new SideNavItem("Admin & Security", AdminDashboardView.class, VaadinIcon.COG.create()));
        }

        Div footer = new Div();
        footer.getStyle().set("padding", "1rem").set("font-size", "0.78rem");
        footer.addClassName("rc-muted");
        footer.setText("Your Journey. Your Intelligence. Your Safety.");

        VerticalLayout drawerContent = new VerticalLayout(nav, footer);
        drawerContent.setSizeFull();
        drawerContent.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        drawerContent.setPadding(true);
        addToDrawer(drawerContent);
    }

    private SideNavItem createPhaseStubItem(String label, VaadinIcon icon, String phase) {
        SideNavItem item = new SideNavItem(label + " (" + phase + ")");
        item.setPrefixComponent(icon.create());
        return item;
    }
}
