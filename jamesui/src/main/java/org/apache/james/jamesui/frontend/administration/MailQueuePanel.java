package org.apache.james.jamesui.frontend.administration;

import org.apache.james.jamesui.backend.api.Client;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
import com.vaadin.ui.Panel;
import com.vaadin.ui.Table;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;
import com.vaadin.ui.themes.Reindeer;

public class MailQueuePanel extends VerticalLayout {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(MailQueuePanel.class);

    private final Client jamesClient;

    private Table queuesTable;
    private Table mailsTable;
    private TextField queueNameField;
    private TextField limitField;
    private TextField senderField;
    private TextField recipientField;
    private TextField nameField;
    private Label queueDetailsLabel;

    public MailQueuePanel(final Client client) {
        setMargin(true);
        setSizeFull();
        this.jamesClient = client;

        this.queuesTable = new Table();
        this.queuesTable.setSelectable(true);
        this.queuesTable.addContainerProperty("Queue", String.class, null);
        this.queuesTable.addStyleName(Reindeer.TABLE_STRONG);
        this.queuesTable.setPageLength(10);

        this.queuesTable.addItemClickListener(event -> {
            Object queue = event.getItem().getItemProperty("Queue").getValue();
            if (queue != null) {
                queueNameField.setValue(queue.toString());
                loadQueueDetails(queue.toString());
                loadQueueMails(queue.toString());
            }
        });

        this.mailsTable = new Table();
        this.mailsTable.addContainerProperty("Name", String.class, null);
        this.mailsTable.addContainerProperty("Sender", String.class, null);
        this.mailsTable.addContainerProperty("Recipients", String.class, null);
        this.mailsTable.addContainerProperty("Next delivery", String.class, null);
        this.mailsTable.setWidth(99f, Unit.PERCENTAGE);
        this.mailsTable.setPageLength(15);

        this.queueNameField = new TextField("Queue name:");
        this.queueNameField.setWidth("300px");
        this.limitField = new TextField("Limit:");
        this.queueDetailsLabel = new Label("", ContentMode.HTML);

        Button refreshQueuesButton = new Button("Refresh queues");
        refreshQueuesButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                loadQueues();
            }
        });

        VerticalLayout leftLayout = new VerticalLayout();
        leftLayout.setSpacing(true);
        leftLayout.addComponent(new Label("<b>Mail queues</b>", ContentMode.HTML));
        leftLayout.addComponent(queuesTable);
        leftLayout.addComponent(refreshQueuesButton);

        Button detailsButton = new Button("Details");
        detailsButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                loadQueueDetails(queueNameField.getValue().trim());
            }
        });

        Button mailsButton = new Button("Show mails");
        mailsButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                loadQueueMails(queueNameField.getValue().trim());
            }
        });

        Button flushButton = new Button("Flush delayed mails");
        flushButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                boolean ok = jamesClient.flushMailQueue(queueNameField.getValue().trim());
                Notification.show(ok ? "Queue flushed" : "Queue flush failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button clearButton = new Button("Clear queue");
        clearButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String taskId = jamesClient.clearMailQueueTask(queueNameField.getValue().trim());
                Notification.show(taskId != null ? "Clear task: " + taskId : "Clear failed", Type.HUMANIZED_MESSAGE);
            }
        });

        HorizontalLayout queueButtons = new HorizontalLayout();
        queueButtons.setSpacing(true);
        queueButtons.addComponent(detailsButton);
        queueButtons.addComponent(mailsButton);
        queueButtons.addComponent(flushButton);
        queueButtons.addComponent(clearButton);

        this.senderField = new TextField("Sender:");
        this.recipientField = new TextField("Recipient:");
        this.nameField = new TextField("Mail name:");
        this.limitField.setWidth("100px");

        Button deleteBySenderButton = new Button("Delete by sender");
        deleteBySenderButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                deleteQueueMails(queueNameField.getValue().trim(), senderField.getValue(), null, null);
            }
        });

        Button deleteByRecipientButton = new Button("Delete by recipient");
        deleteByRecipientButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                deleteQueueMails(queueNameField.getValue().trim(), null, null, recipientField.getValue());
            }
        });

        Button deleteByNameButton = new Button("Delete by name");
        deleteByNameButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                deleteQueueMails(queueNameField.getValue().trim(), null, nameField.getValue(), null);
            }
        });

        HorizontalLayout deleteButtons = new HorizontalLayout();
        deleteButtons.setSpacing(true);
        deleteButtons.addComponent(deleteBySenderButton);
        deleteButtons.addComponent(deleteByRecipientButton);
        deleteButtons.addComponent(deleteByNameButton);

        VerticalLayout rightLayout = new VerticalLayout();
        rightLayout.setSpacing(true);
        rightLayout.setMargin(true);
        rightLayout.addComponent(queueNameField);
        rightLayout.addComponent(limitField);
        rightLayout.addComponent(queueDetailsLabel);
        rightLayout.addComponent(queueButtons);
        rightLayout.addComponent(senderField);
        rightLayout.addComponent(recipientField);
        rightLayout.addComponent(nameField);
        rightLayout.addComponent(deleteButtons);
        rightLayout.addComponent(mailsTable);

        Panel rightPanel = new Panel("Queue operations");
        rightPanel.setContent(rightLayout);

        HorizontalSplitPanel splitPanel = new HorizontalSplitPanel();
        splitPanel.setStyleName(Reindeer.SPLITPANEL_SMALL);
        splitPanel.setSplitPosition(30, Sizeable.Unit.PERCENTAGE);
        splitPanel.setFirstComponent(leftLayout);
        splitPanel.setSecondComponent(rightPanel);
        splitPanel.setLocked(true);

        addComponent(splitPanel);

        loadQueues();
    }

    private void loadQueues() {
        String[] queues = jamesClient.listMailQueues();
        queuesTable.removeAllItems();
        for (String queue : queues) {
            Object itemId = queuesTable.addItem();
            Item row = queuesTable.getItem(itemId);
            row.getItemProperty("Queue").setValue(queue);
        }
        queuesTable.refreshRowCache();
    }

    private void loadQueueDetails(String queueName) {
        if (queueName.isEmpty()) {
            return;
        }
        JSONObject details = jamesClient.getMailQueueDetails(queueName);
        queueDetailsLabel.setValue("<b>Queue:</b> " + details.toString());
    }

    private void loadQueueMails(String queueName) {
        if (queueName.isEmpty()) {
            return;
        }
        Integer limit = null;
        try {
            if (limitField.getValue() != null && !limitField.getValue().trim().isEmpty()) {
                limit = Integer.parseInt(limitField.getValue().trim());
            }
        } catch (NumberFormatException e) {
            limit = null;
        }
        JSONArray mails = jamesClient.listMailQueueMails(queueName, limit);
        mailsTable.removeAllItems();
        for (int i = 0; i < mails.length(); i++) {
            try {
                JSONObject mail = mails.getJSONObject(i);
                Object itemId = mailsTable.addItem();
                Item row = mailsTable.getItem(itemId);
                row.getItemProperty("Name").setValue(mail.optString("name", ""));
                row.getItemProperty("Sender").setValue(mail.optString("sender", ""));
                JSONArray recipients = mail.optJSONArray("recipients");
                row.getItemProperty("Recipients").setValue(recipients != null ? recipients.toString() : "");
                row.getItemProperty("Next delivery").setValue(mail.optString("nextDelivery", ""));
            } catch (Exception e) {
                LOG.error(e.toString());
            }
        }
        mailsTable.refreshRowCache();
    }

    private void deleteQueueMails(String queueName, String sender, String name, String recipient) {
        String taskId = jamesClient.deleteMailsFromQueueTask(queueName, sender, name, recipient);
        Notification.show(taskId != null ? "Delete task: " + taskId : "Delete failed", Type.HUMANIZED_MESSAGE);
    }
}
