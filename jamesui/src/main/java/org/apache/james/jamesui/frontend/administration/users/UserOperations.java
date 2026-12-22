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
import com.vaadin.ui.Table;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;

public class UserOperations {

    private final Client client;

    private final VerticalLayout layout;
    private Label headerLabel;
    private TextField newUserField;
    private TextField fromStepField;
    private TextField fromHeadersResult;
    private Table delegatedUsersTable;

    private String selectedUser;

    public UserOperations(final Client client) {
        this.client = client;

        this.layout = new VerticalLayout();
        this.layout.setMargin(true);
        this.layout.setSpacing(true);

        this.headerLabel = new Label("Select a user from the list", ContentMode.HTML);
        this.newUserField = new TextField("New name (rename):");
        this.newUserField.setWidth("350px");
        this.fromStepField = new TextField("fromStep (optional):");
        this.fromStepField.setWidth("350px");
        this.fromHeadersResult = new TextField("Allowed From headers:");
        this.fromHeadersResult.setWidth("600px");
        this.fromHeadersResult.setReadOnly(true);

        Button renameButton = new Button("Rename user");
        renameButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (selectedUser == null) {
                    warnNoUser();
                    return;
                }
                String taskId = client.renameUserTask(selectedUser, newUserField.getValue().trim(), fromStepField.getValue(), false);
                Notification.show(taskId != null ? "Rename task: " + taskId : "Rename failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button deleteDataButton = new Button("Delete user data");
        deleteDataButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (selectedUser == null) {
                    warnNoUser();
                    return;
                }
                String taskId = client.deleteUserDataTask(selectedUser, fromStepField.getValue());
                Notification.show(taskId != null ? "Delete data task: " + taskId : "Delete data failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button fromHeadersButton = new Button("Load allowed From headers");
        fromHeadersButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (selectedUser == null) {
                    warnNoUser();
                    return;
                }
                String[] headers = client.getAllowedFromHeaders(selectedUser);
                StringBuilder builder = new StringBuilder();
                for (int i = 0; i < headers.length; i++) {
                    if (i > 0) {
                        builder.append(", ");
                    }
                    builder.append(headers[i]);
                }
                fromHeadersResult.setReadOnly(false);
                fromHeadersResult.setValue(builder.toString());
                fromHeadersResult.setReadOnly(true);
            }
        });

        this.delegatedUsersTable = new Table();
        this.delegatedUsersTable.addContainerProperty("Delegated user", String.class, null);
        this.delegatedUsersTable.setWidth("500px");
        this.delegatedUsersTable.setPageLength(8);

        final TextField delegatedField = new TextField("Delegated user:");
        delegatedField.setWidth("350px");

        Button delegationLoadButton = new Button("Load delegated users");
        delegationLoadButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (selectedUser == null) {
                    warnNoUser();
                    return;
                }
                String[] users = client.getAuthorizedUsers(selectedUser);
                delegatedUsersTable.removeAllItems();
                for (String user : users) {
                    Object itemId = delegatedUsersTable.addItem();
                    delegatedUsersTable.getItem(itemId).getItemProperty("Delegated user").setValue(user);
                }
                delegatedUsersTable.refreshRowCache();
            }
        });

        Button delegationAddButton = new Button("Add delegation");
        delegationAddButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (selectedUser == null) {
                    warnNoUser();
                    return;
                }
                boolean ok = client.addAuthorizedUser(selectedUser, delegatedField.getValue().trim());
                Notification.show(ok ? "Delegation added" : "Add delegation failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button delegationRemoveButton = new Button("Remove delegation");
        delegationRemoveButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (selectedUser == null) {
                    warnNoUser();
                    return;
                }
                boolean ok = client.removeAuthorizedUser(selectedUser, delegatedField.getValue().trim());
                Notification.show(ok ? "Delegation removed" : "Remove delegation failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button delegationRemoveAllButton = new Button("Remove all delegations");
        delegationRemoveAllButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (selectedUser == null) {
                    warnNoUser();
                    return;
                }
                boolean ok = client.removeAllAuthorizedUsers(selectedUser);
                Notification.show(ok ? "All delegations removed" : "Remove failed", Type.HUMANIZED_MESSAGE);
            }
        });

        HorizontalLayout renameLayout = new HorizontalLayout();
        renameLayout.setSpacing(true);
        renameLayout.addComponent(renameButton);
        renameLayout.addComponent(deleteDataButton);

        FormLayout formLayout = new FormLayout();
        formLayout.setSpacing(true);
        formLayout.addComponent(headerLabel);
        formLayout.addComponent(newUserField);
        formLayout.addComponent(fromStepField);
        formLayout.addComponent(renameLayout);
        formLayout.addComponent(fromHeadersButton);
        formLayout.addComponent(fromHeadersResult);
        formLayout.addComponent(delegatedField);
        formLayout.addComponent(delegationLoadButton);
        formLayout.addComponent(delegatedUsersTable);

        HorizontalLayout delegationButtons = new HorizontalLayout();
        delegationButtons.setSpacing(true);
        delegationButtons.addComponent(delegationAddButton);
        delegationButtons.addComponent(delegationRemoveButton);
        delegationButtons.addComponent(delegationRemoveAllButton);
        formLayout.addComponent(delegationButtons);

        this.layout.addComponent(formLayout);
    }

    public VerticalLayout getLayout() {
        return this.layout;
    }

    public void setUser(String user) {
        this.selectedUser = user;
        this.headerLabel.setValue("Selected user: <b>" + user + "</b>");
    }

    private void warnNoUser() {
        Notification.show("Please, select a user first", Type.WARNING_MESSAGE);
    }
}
