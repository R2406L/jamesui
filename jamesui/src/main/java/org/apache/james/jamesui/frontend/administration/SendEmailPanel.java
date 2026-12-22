package org.apache.james.jamesui.frontend.administration;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import org.apache.james.jamesui.backend.api.Client;

import com.vaadin.shared.ui.label.ContentMode;
import com.vaadin.ui.Button;
import com.vaadin.ui.Button.ClickEvent;
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.HorizontalLayout;
import com.vaadin.ui.Label;
import com.vaadin.ui.Notification;
import com.vaadin.ui.Notification.Type;
import com.vaadin.ui.TextArea;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;

public class SendEmailPanel extends VerticalLayout {

    private static final long serialVersionUID = 1L;

    private final Client jamesClient;

    private TextField fromField;
    private TextField toField;
    private TextField ccField;
    private TextField subjectField;
    private TextArea bodyField;

    public SendEmailPanel(final Client client) {
        setMargin(true);
        setSpacing(true);
        this.jamesClient = client;

        this.fromField = new TextField("From:");
        this.fromField.setWidth("400px");
        this.toField = new TextField("To (comma separated):");
        this.toField.setWidth("400px");
        this.ccField = new TextField("Cc (comma separated, optional):");
        this.ccField.setWidth("400px");
        this.subjectField = new TextField("Subject:");
        this.subjectField.setWidth("400px");
        this.bodyField = new TextArea("Body:");
        this.bodyField.setWidth("600px");
        this.bodyField.setRows(10);

        Button sendButton = new Button("Send message");
        sendButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String from = fromField.getValue().trim();
                String to = toField.getValue().trim();
                if (from.isEmpty() || to.isEmpty()) {
                    Notification.show("From and To are required", Type.WARNING_MESSAGE);
                    return;
                }
                String message = buildMimeMessage(from, to, ccField.getValue().trim(), subjectField.getValue(), bodyField.getValue());
                boolean ok = jamesClient.sendEmail(message);
                Notification.show(ok ? "Message sent" : "Sending failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button clearButton = new Button("Clear");
        clearButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                fromField.setValue("");
                toField.setValue("");
                ccField.setValue("");
                subjectField.setValue("");
                bodyField.setValue("");
            }
        });

        HorizontalLayout buttons = new HorizontalLayout();
        buttons.setSpacing(true);
        buttons.addComponent(sendButton);
        buttons.addComponent(clearButton);

        FormLayout formLayout = new FormLayout();
        formLayout.setSpacing(true);
        formLayout.addComponent(new Label("<b>Send test email</b>", ContentMode.HTML));
        formLayout.addComponent(fromField);
        formLayout.addComponent(toField);
        formLayout.addComponent(ccField);
        formLayout.addComponent(subjectField);
        formLayout.addComponent(bodyField);
        formLayout.addComponent(buttons);

        addComponent(formLayout);
    }

    private String buildMimeMessage(String from, String to, String cc, String subject, String body) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEE, d MMM yyyy HH:mm:ss Z", Locale.US);
        StringBuilder builder = new StringBuilder();
        builder.append("Date: ").append(dateFormat.format(new Date())).append("\r\n");
        builder.append("From: ").append(from).append("\r\n");
        builder.append("To: ").append(to).append("\r\n");
        if (cc != null && !cc.isEmpty()) {
            builder.append("Cc: ").append(cc).append("\r\n");
        }
        builder.append("Subject: ").append(subject == null ? "" : subject).append("\r\n");
        builder.append("MIME-Version: 1.0\r\n");
        builder.append("Content-Type: text/plain; charset=UTF-8\r\n");
        builder.append("Content-Transfer-Encoding: 8bit\r\n");
        builder.append("\r\n");
        builder.append(body == null ? "" : body).append("\r\n");
        return builder.toString();
    }
}
