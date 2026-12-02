package com.railconnectai;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Viewport;
import com.vaadin.flow.theme.Theme;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@Theme(value = "railconnect-ai", variant = Lumo.DARK)
@Viewport("width=device-width, initial-scale=1")
public class RailConnectApplication implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(RailConnectApplication.class, args);
    }
}
