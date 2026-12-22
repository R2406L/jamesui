package org.apache.james.jamesui.frontend.administration.users;

import org.apache.james.jamesui.backend.api.Client;

import com.vaadin.shared.ui.label.ContentMode;
import com.vaadin.ui.Button;
import com.vaadin.ui.Button.ClickEvent;
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.HorizontalLayout;
import com.vaadin.ui.Label;
import com.vaadin.ui.Notification;
import com.vaadin.ui.Notification.Type;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;

public class MailboxOperations {

    private final Client client;

    private final VerticalLayout layout;
    private Label headerLabel;
    private TextField mailboxField;
    private TextField countResult;

    private String user;

    public MailboxOperations(final Client client) {
        this.client = client;

        this.layout = new VerticalLayout();
        this.layout.setMargin(true);
        this.layout.setSpacing(true);

        this.headerLabel = new Label("Select a user from the list", ContentMode.HTML);
        this.mailboxField = new TextField("Mailbox name:");
        this.mailboxField.setWidth("350px");
        this.countResult = new TextField("Message count:");
        this.countResult.setWidth("350px");
        this.countResult.setReadOnly(true);

        Button createButton = new Button("Create mailbox");
        createButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (user == null) {
                    warnNoUser();
                    return;
                }
                boolean ok = client.createMailbox(user, mailboxField.getValue().trim(), true);
                Notification.show(ok ? "Mailbox created" : "Create mailbox failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button deleteButton = new Button("Delete mailbox");
        deleteButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (user == null) {
                    warnNoUser();
                    return;
                }
                boolean ok = client.deleteMailbox(user, mailboxField.getValue().trim(), true);
                Notification.show(ok ? "Mailbox deleted" : "Delete mailbox failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button existsButton = new Button("Mailbox exists");
        existsButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (user == null) {
                    warnNoUser();
                    return;
                }
                boolean exists = client.containsMailbox(user, mailboxField.getValue().trim());
                Notification.show(exists ? "Mailbox exists" : "Mailbox does not exist", Type.HUMANIZED_MESSAGE);
            }
        });

        Button deleteAllButton = new Button("Delete all mailboxes");
        deleteAllButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (user == null) {
                    warnNoUser();
                    return;
                }
                boolean ok = client.deleteUserMailboxes(user, true);
                Notification.show(ok ? "User mailboxes deleted" : "Delete mailboxes failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button countButton = new Button("Message count");
        countButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (user == null) {
                    warnNoUser();
                    return;
                }
                String mailbox = mailboxField.getValue().trim();
                int total = client.getMailboxMessageCount(user, mailbox);
                int unseen = client.getMailboxUnseenMessageCount(user, mailbox);
                countResult.setReadOnly(false);
                countResult.setValue("total=" + total + ", unseen=" + unseen);
                countResult.setReadOnly(true);
            }
        });

        Button clearButton = new Button("Clear mailbox");
        clearButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (user == null) {
                    warnNoUser();
                    return;
                }
                String taskId = client.clearMailboxContentTask(user, mailboxField.getValue().trim());
                Notification.show(taskId != null ? "Clear task: " + taskId : "Clear mailbox failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button exportButton = new Button("Export mailboxes");
        exportButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (user == null) {
                    warnNoUser();
                    return;
                }
                String taskId = client.exportUserMailboxesTask(user);
                Notification.show(taskId != null ? "Export task: " + taskId : "Export failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button subscribeButton = new Button("Subscribe all");
        subscribeButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (user == null) {
                    warnNoUser();
                    return;
                }
                String taskId = client.subscribeAllMailboxesTask(user);
                Notification.show(taskId != null ? "Subscribe task: " + taskId : "Subscribe failed", Type.HUMANIZED_MESSAGE);
            }
        });

        HorizontalLayout mailboxButtons = new HorizontalLayout();
        mailboxButtons.setSpacing(true);
        mailboxButtons.addComponent(createButton);
        mailboxButtons.addComponent(deleteButton);
        mailboxButtons.addComponent(existsButton);
        mailboxButtons.addComponent(deleteAllButton);

        HorizontalLayout mailboxButtons2 = new HorizontalLayout();
        mailboxButtons2.setSpacing(true);
        mailboxButtons2.addComponent(countButton);
        mailboxButtons2.addComponent(clearButton);
        mailboxButtons2.addComponent(exportButton);
        mailboxButtons2.addComponent(subscribeButton);

        FormLayout formLayout = new FormLayout();
        formLayout.setSpacing(true);
        formLayout.addComponent(headerLabel);
        formLayout.addComponent(mailboxField);
        formLayout.addComponent(mailboxButtons);
        formLayout.addComponent(mailboxButtons2);
        formLayout.addComponent(countResult);

        this.layout.addComponent(formLayout);
    }

    public VerticalLayout getLayout() {
        return this.layout;
    }

    public void setUser(String user) {
        this.user = user;
        this.headerLabel.setValue("Selected user: <b>" + user + "</b>");
    }

    private void warnNoUser() {
        Notification.show("Please, select a user first", Type.WARNING_MESSAGE);
    }
}
