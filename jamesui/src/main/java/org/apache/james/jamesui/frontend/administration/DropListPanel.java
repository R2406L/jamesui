package org.apache.james.jamesui.frontend.administration;

import org.apache.james.jamesui.backend.api.Client;

import com.vaadin.data.Item;
import com.vaadin.server.Sizeable;
import com.vaadin.shared.ui.label.ContentMode;
import com.vaadin.shared.ui.MarginInfo;
import com.vaadin.ui.Button;
import com.vaadin.ui.Button.ClickEvent;
import com.vaadin.ui.ComboBox;
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.HorizontalLayout;
import com.vaadin.ui.HorizontalSplitPanel;
import com.vaadin.ui.Label;
import com.vaadin.ui.Notification;
import com.vaadin.ui.Notification.Type;
import com.vaadin.ui.Table;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;
import com.vaadin.ui.themes.Reindeer;

public class DropListPanel extends VerticalLayout {

    private static final long serialVersionUID = 1L;

    private final Client jamesClient;

    private ComboBox scopeCombo;
    private ComboBox typeCombo;
    private TextField ownerField;
    private TextField entityField;
    private Table entityTable;

    public DropListPanel(final Client client) {
        setMargin(true);
        setHeight("520px");
        this.jamesClient = client;

        this.scopeCombo = new ComboBox("Scope:");
        this.scopeCombo.addItems("global", "domain", "user");
        this.scopeCombo.setValue("global");

        this.typeCombo = new ComboBox("Entity type:");
        this.typeCombo.addItems("", "domain", "address");
        this.typeCombo.setValue("");

        this.ownerField = new TextField("Owner (domain or user, empty for global):");
        this.ownerField.setWidth("400px");

        this.entityField = new TextField("Entity (domain or email address):");
        this.entityField.setWidth("400px");

        this.entityTable = new Table();
        this.entityTable.addContainerProperty("Denied entity", String.class, null);
        this.entityTable.setWidth(100, Unit.PERCENTAGE);
        this.entityTable.setHeight("400px");
        this.entityTable.setPageLength(15);

        Button refreshButton = new Button("Load drop list");
        refreshButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String type = (String) typeCombo.getValue();
                String[] entities = jamesClient.getDropList((String) scopeCombo.getValue(), ownerField.getValue(), type.isEmpty() ? null : type);
                entityTable.removeAllItems();
                for (String entity : entities) {
                    Object itemId = entityTable.addItem();
                    Item row = entityTable.getItem(itemId);
                    row.getItemProperty("Denied entity").setValue(entity);
                }
                entityTable.refreshRowCache();
            }
        });

        Button addButton = new Button("Add entity");
        addButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                boolean ok = jamesClient.addDeniedEntity((String) scopeCombo.getValue(), ownerField.getValue(), entityField.getValue());
                Notification.show(ok ? "Entity added" : "Add failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button removeButton = new Button("Remove entity");
        removeButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                boolean ok = jamesClient.removeDeniedEntity((String) scopeCombo.getValue(), ownerField.getValue(), entityField.getValue());
                Notification.show(ok ? "Entity removed" : "Remove failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button containsButton = new Button("Check entity");
        containsButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                boolean exists = jamesClient.containsDeniedEntity((String) scopeCombo.getValue(), ownerField.getValue(), entityField.getValue());
                Notification.show(exists ? "Entity is denied" : "Entity is not denied", Type.HUMANIZED_MESSAGE);
            }
        });

        FormLayout formLayout = new FormLayout();
        formLayout.setSpacing(true);
        formLayout.addComponent(scopeCombo);
        formLayout.addComponent(typeCombo);
        formLayout.addComponent(ownerField);
        formLayout.addComponent(entityField);

        HorizontalLayout buttons = new HorizontalLayout();
        buttons.setSpacing(true);
        buttons.addComponent(refreshButton);
        buttons.addComponent(addButton);
        buttons.addComponent(removeButton);
        buttons.addComponent(containsButton);

        VerticalLayout controlsLayout = new VerticalLayout();
        controlsLayout.setMargin(true);
        controlsLayout.setSpacing(true);
        controlsLayout.addComponent(new Label("<b>DropList (blacklist)</b>", ContentMode.HTML));
        controlsLayout.addComponent(formLayout);
        controlsLayout.addComponent(buttons);

        VerticalLayout tableLayout = new VerticalLayout();
        tableLayout.setMargin(new MarginInfo(true, false, true, true));
        tableLayout.setSpacing(true);
        tableLayout.addComponent(new Label("<b>Denied entities</b>", ContentMode.HTML));
        tableLayout.addComponent(entityTable);

        HorizontalSplitPanel splitPanel = new HorizontalSplitPanel();
        splitPanel.setStyleName(Reindeer.SPLITPANEL_SMALL);
        splitPanel.setSplitPosition(45, Sizeable.Unit.PERCENTAGE);
        splitPanel.setFirstComponent(controlsLayout);
        splitPanel.setSecondComponent(tableLayout);
        splitPanel.setLocked(true);

        addComponent(splitPanel);
    }
}
