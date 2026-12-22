package org.apache.james.jamesui.frontend.administration;

import org.apache.james.jamesui.backend.api.Client;
import org.json.JSONArray;
import org.json.JSONObject;

import com.vaadin.data.Item;
import com.vaadin.server.Sizeable;
import com.vaadin.shared.ui.label.ContentMode;
import com.vaadin.ui.Button;
import com.vaadin.ui.Button.ClickEvent;
import com.vaadin.ui.HorizontalLayout;
import com.vaadin.ui.HorizontalSplitPanel;
import com.vaadin.ui.Label;
import com.vaadin.ui.Notification;
import com.vaadin.ui.Notification.Type;
import com.vaadin.ui.TabSheet;
import com.vaadin.ui.Table;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;
import com.vaadin.ui.themes.Reindeer;

public class ServerPanel extends VerticalLayout {

    private static final long serialVersionUID = 1L;

    private final Client jamesClient;

    private Table connectedUsersTable;
    private Table channelsTable;
    private TextField userField;
    private TextField portField;

    public ServerPanel(final Client client) {
        setMargin(true);
        this.jamesClient = client;

        initTables();

        TabSheet serverTabsheet = new TabSheet();
        serverTabsheet.addTab(createChannelsTab(), "Channels");
        serverTabsheet.addTab(createGlobalQuotaTab(), "Global quota");
        serverTabsheet.addTab(new SendEmailPanel(jamesClient), "Send email");

        addComponent(serverTabsheet);
    }

    private void initTables() {
        this.connectedUsersTable = new Table();
        this.connectedUsersTable.setSelectable(true);
        this.connectedUsersTable.addContainerProperty("Connected user", String.class, null);
        this.connectedUsersTable.setWidth(100, Unit.PERCENTAGE);
        this.connectedUsersTable.setPageLength(15);
        this.connectedUsersTable.addItemClickListener(event -> {
            Object user = event.getItem().getItemProperty("Connected user").getValue();
            if (user != null) {
                userField.setValue(user.toString());
                loadUserChannels(user.toString());
            }
        });

        this.channelsTable = new Table();
        this.channelsTable.addContainerProperty("Protocol", String.class, null);
        this.channelsTable.addContainerProperty("Endpoint", String.class, null);
        this.channelsTable.addContainerProperty("Remote address", String.class, null);
        this.channelsTable.addContainerProperty("User", String.class, null);
        this.channelsTable.addContainerProperty("Active", String.class, null);
        this.channelsTable.addContainerProperty("Encrypted", String.class, null);
        this.channelsTable.setWidth(100, Unit.PERCENTAGE);
        this.channelsTable.setPageLength(15);
    }

    private VerticalLayout createChannelsTab() {
        VerticalLayout layout = new VerticalLayout();
        layout.setMargin(true);
        layout.setSpacing(true);

        this.userField = new TextField("User:");
        this.userField.setWidth("280px");
        this.portField = new TextField("Port (optional):");
        this.portField.setWidth("140px");

        Button userChannelsButton = new Button("User channels");
        userChannelsButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                loadUserChannels(userField.getValue().trim());
            }
        });

        Button disconnectUserButton = new Button("Disconnect user");
        disconnectUserButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                boolean ok = jamesClient.disconnectUser(userField.getValue().trim());
                Notification.show(ok ? "User disconnected" : "Disconnect failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button disconnectAllButton = new Button("Disconnect all");
        disconnectAllButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                boolean ok = jamesClient.disconnectAllUsers();
                Notification.show(ok ? "All users disconnected" : "Disconnect failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button reloadCertButton = new Button("Reload certificates");
        reloadCertButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                Integer port = null;
                try {
                    if (portField.getValue() != null && !portField.getValue().trim().isEmpty()) {
                        port = Integer.parseInt(portField.getValue().trim());
                    }
                } catch (NumberFormatException e) {
                    port = null;
                }
                boolean ok = jamesClient.reloadCertificates(port);
                Notification.show(ok ? "Certificates reloaded" : "Reload failed", Type.HUMANIZED_MESSAGE);
            }
        });

        HorizontalLayout userRow = new HorizontalLayout();
        userRow.setSpacing(true);
        userRow.addComponent(userField);
        userRow.addComponent(userChannelsButton);
        userRow.addComponent(disconnectUserButton);

        HorizontalLayout disconnectRow = new HorizontalLayout();
        disconnectRow.setSpacing(true);
        disconnectRow.addComponent(disconnectAllButton);

        HorizontalLayout certificatesRow = new HorizontalLayout();
        certificatesRow.setSpacing(true);
        certificatesRow.addComponent(portField);
        certificatesRow.addComponent(reloadCertButton);

        layout.addComponent(new Label("<b>Users & channels</b>", ContentMode.HTML));
        layout.addComponent(userRow);
        layout.addComponent(disconnectRow);
        layout.addComponent(new Label("<b>Certificates</b>", ContentMode.HTML));
        layout.addComponent(certificatesRow);

        TabSheet tablesTabsheet = new TabSheet();
        tablesTabsheet.addTab(createConnectedUsersTab(), "Users");
        tablesTabsheet.addTab(createChannelsTableTab(), "Channels list");

        HorizontalSplitPanel splitPanel = new HorizontalSplitPanel();
        splitPanel.setStyleName(Reindeer.SPLITPANEL_SMALL);
        splitPanel.setSplitPosition(40, Sizeable.Unit.PERCENTAGE);
        splitPanel.setFirstComponent(layout);
        splitPanel.setSecondComponent(tablesTabsheet);
        splitPanel.setLocked(true);
        splitPanel.setHeight("452px");

        VerticalLayout channelsTabLayout = new VerticalLayout();
        channelsTabLayout.setWidth("100%");
        channelsTabLayout.addComponent(splitPanel);
        return channelsTabLayout;
    }

    private VerticalLayout createConnectedUsersTab() {
        VerticalLayout layout = new VerticalLayout();
        layout.setMargin(true);
        layout.setSpacing(true);

        Button usersButton = new Button("Load connected users");
        usersButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String[] users = jamesClient.listConnectedUsers();
                connectedUsersTable.removeAllItems();
                for (String user : users) {
                    Object itemId = connectedUsersTable.addItem();
                    Item row = connectedUsersTable.getItem(itemId);
                    row.getItemProperty("Connected user").setValue(user);
                }
                connectedUsersTable.refreshRowCache();
            }
        });

        layout.addComponent(new Label("<b>Connected users</b>", ContentMode.HTML));
        layout.addComponent(usersButton);
        layout.addComponent(connectedUsersTable);
        return layout;
    }

    private VerticalLayout createChannelsTableTab() {
        VerticalLayout layout = new VerticalLayout();
        layout.setMargin(true);
        layout.setSpacing(true);

        Button allChannelsButton = new Button("All channels");
        allChannelsButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                fillChannels(jamesClient.listAllChannels());
            }
        });

        layout.addComponent(new Label("<b>Channels</b>", ContentMode.HTML));
        layout.addComponent(allChannelsButton);
        layout.addComponent(channelsTable);
        return layout;
    }

    private VerticalLayout createGlobalQuotaTab() {
        VerticalLayout layout = new VerticalLayout();
        layout.setMargin(true);
        layout.setSpacing(true);

        final TextField countField = new TextField("Count (-1 = unlimited, empty = null):");
        countField.setWidth("300px");
        final TextField sizeField = new TextField("Size (-1 = unlimited, empty = null):");
        sizeField.setWidth("300px");
        final Label resultLabel = new Label("", ContentMode.HTML);

        Button refreshButton = new Button("Refresh");
        refreshButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                JSONObject quota = jamesClient.getGlobalQuota();
                resultLabel.setValue("Global quota: <b>" + quota.toString() + "</b>");
                countField.setValue(String.valueOf(quota.optInt("count", 0)));
                sizeField.setValue(String.valueOf(quota.optInt("size", 0)));
            }
        });

        Button saveButton = new Button("Save quota");
        saveButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                boolean ok = jamesClient.setGlobalQuota(parseNullableInt(countField.getValue()), parseNullableInt(sizeField.getValue()));
                Notification.show(ok ? "Global quota updated" : "Global quota update failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button countDeleteButton = new Button("Delete count");
        countDeleteButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                boolean ok = jamesClient.deleteGlobalQuotaCount();
                Notification.show(ok ? "Global quota count deleted" : "Operation failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button sizeDeleteButton = new Button("Delete size");
        sizeDeleteButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                boolean ok = jamesClient.deleteGlobalQuotaSize();
                Notification.show(ok ? "Global quota size deleted" : "Operation failed", Type.HUMANIZED_MESSAGE);
            }
        });

        HorizontalLayout buttons = new HorizontalLayout();
        buttons.setSpacing(true);
        buttons.addComponent(refreshButton);
        buttons.addComponent(saveButton);
        buttons.addComponent(countDeleteButton);
        buttons.addComponent(sizeDeleteButton);

        layout.addComponent(new Label("<b>Global quota</b>", ContentMode.HTML));
        layout.addComponent(resultLabel);
        layout.addComponent(countField);
        layout.addComponent(sizeField);
        layout.addComponent(buttons);
        return layout;
    }

    private static Integer parseNullableInt(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void loadUserChannels(String user) {
        if (user.isEmpty()) {
            return;
        }
        fillChannels(jamesClient.listUserChannels(user));
    }

    private void fillChannels(JSONArray channels) {
        channelsTable.removeAllItems();
        for (int i = 0; i < channels.length(); i++) {
            try {
                com.vaadin.data.Item row = channelsTable.getItem(channelsTable.addItem());
                org.json.JSONObject channel = channels.getJSONObject(i);
                row.getItemProperty("Protocol").setValue(channel.optString("protocol", ""));
                row.getItemProperty("Endpoint").setValue(channel.optString("endpoint", ""));
                row.getItemProperty("Remote address").setValue(channel.optString("remoteAddress", ""));
                row.getItemProperty("User").setValue(channel.optString("username", ""));
                row.getItemProperty("Active").setValue(String.valueOf(channel.optBoolean("isActive", false)));
                row.getItemProperty("Encrypted").setValue(String.valueOf(channel.optBoolean("isEncrypted", false)));
            } catch (Exception e) {
                Notification.show("Error reading channel: " + e.getMessage(), Type.ERROR_MESSAGE);
            }
        }
        channelsTable.refreshRowCache();
    }
}
