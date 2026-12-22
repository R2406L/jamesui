package org.apache.james.jamesui.frontend.administration;

import org.apache.james.jamesui.backend.api.Client;

import com.vaadin.data.Item;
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

public class DomainAliasesPanel extends VerticalLayout {

    private static final long serialVersionUID = 1L;

    private final Client jamesClient;

    private Label headerLabel;
    private TextField sourceField;
    private Table aliasesTable;

    private String domain;

    public DomainAliasesPanel(final Client client) {
        setMargin(true);
        setSpacing(true);
        this.jamesClient = client;

        this.headerLabel = new Label("Select a domain from the list", ContentMode.HTML);
        this.sourceField = new TextField("Alias source domain:");
        this.sourceField.setWidth("350px");

        this.aliasesTable = new Table();
        this.aliasesTable.addContainerProperty("Source", String.class, null);
        this.aliasesTable.setWidth("500px");
        this.aliasesTable.setPageLength(10);

        Button loadButton = new Button("Load aliases");
        loadButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                loadAliases();
            }
        });

        Button addButton = new Button("Add alias");
        addButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (domain == null) {
                    warnNoDomain();
                    return;
                }
                boolean ok = jamesClient.addDomainAlias(domain, sourceField.getValue().trim());
                Notification.show(ok ? "Alias added" : "Add alias failed", Type.HUMANIZED_MESSAGE);
                loadAliases();
            }
        });

        Button removeButton = new Button("Remove alias");
        removeButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (domain == null) {
                    warnNoDomain();
                    return;
                }
                boolean ok = jamesClient.removeDomainAlias(domain, sourceField.getValue().trim());
                Notification.show(ok ? "Alias removed" : "Remove alias failed", Type.HUMANIZED_MESSAGE);
                loadAliases();
            }
        });

        Button deleteDataButton = new Button("Delete domain data");
        deleteDataButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                if (domain == null) {
                    warnNoDomain();
                    return;
                }
                String taskId = jamesClient.deleteDomainDataTask(domain);
                Notification.show(taskId != null ? "Delete data task: " + taskId : "Delete data failed", Type.HUMANIZED_MESSAGE);
            }
        });

        HorizontalLayout buttons = new HorizontalLayout();
        buttons.setSpacing(true);
        buttons.addComponent(loadButton);
        buttons.addComponent(addButton);
        buttons.addComponent(removeButton);
        buttons.addComponent(deleteDataButton);

        FormLayout formLayout = new FormLayout();
        formLayout.setSpacing(true);
        formLayout.addComponent(headerLabel);
        formLayout.addComponent(sourceField);
        formLayout.addComponent(buttons);

        addComponent(formLayout);
        addComponent(aliasesTable);
    }

    public void setDomain(String domain) {
        this.domain = domain;
        this.headerLabel.setValue("Selected domain: <b>" + domain + "</b>");
        loadAliases();
    }

    private void loadAliases() {
        if (domain == null || domain.isEmpty()) {
            return;
        }
        String[] aliases = jamesClient.getDomainAliases(domain);
        aliasesTable.removeAllItems();
        for (String alias : aliases) {
            Object itemId = aliasesTable.addItem();
            Item row = aliasesTable.getItem(itemId);
            row.getItemProperty("Source").setValue(alias);
        }
        aliasesTable.refreshRowCache();
    }

    private void warnNoDomain() {
        Notification.show("Please, select a domain first", Type.WARNING_MESSAGE);
    }
}
