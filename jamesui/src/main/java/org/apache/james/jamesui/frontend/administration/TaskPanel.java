package org.apache.james.jamesui.frontend.administration;

import org.apache.james.jamesui.backend.api.Client;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.jensjansson.pagedtable.PagedTable;
import com.vaadin.data.Item;
import com.vaadin.shared.ui.MarginInfo;
import com.vaadin.shared.ui.label.ContentMode;
import com.vaadin.ui.Button;
import com.vaadin.ui.Button.ClickEvent;
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.HorizontalLayout;
import com.vaadin.ui.HorizontalSplitPanel;
import com.vaadin.ui.Label;
import com.vaadin.ui.Notification;
import com.vaadin.ui.Notification.Type;
import com.vaadin.ui.Panel;
import com.vaadin.ui.TabSheet;
import com.vaadin.ui.Table;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;
import com.vaadin.ui.themes.Reindeer;

public class TaskPanel extends VerticalLayout {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(TaskPanel.class);

    private final Client jamesClient;

    private PagedTable tasksTable;
    private TextField taskIdField;
    private TextField timeoutField;
    private TextField statusField;
    private TextField typeField;
    private TextField offsetField;
    private TextField limitField;

    private Label detailsLabel;

    private TextField messagesPerSecondField;
    private TextField modeField;
    private TextField failedTaskIdField;
    private TextField trustedProjectionField;
    private TextField quotaComponentsField;
    private TextField usersPerSecondField;

    public TaskPanel(final Client client) {
        setMargin(true);
        setSizeFull();
        this.jamesClient = client;

        TabSheet taskTabsheet = new TabSheet();
        taskTabsheet.addTab(createTasksTab(), "Tasks");
        taskTabsheet.addTab(createRegularTasksTab(), "Regular tasks");
        taskTabsheet.addSelectedTabChangeListener(new TabSheet.SelectedTabChangeListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void selectedTabChange(TabSheet.SelectedTabChangeEvent event) {
                if (tasksTable != null) {
                    refreshTasks();
                }
            }
        });
        addComponent(taskTabsheet);
    }

    private VerticalLayout createTasksTab() {
        VerticalLayout layout = new VerticalLayout();
        layout.setMargin(true);
        layout.setSpacing(true);

        this.tasksTable = new PagedTable("");
        this.tasksTable.setSelectable(true);
        this.tasksTable.addContainerProperty("Task ID", String.class, null);
        this.tasksTable.addContainerProperty("Type", String.class, null);
        this.tasksTable.addContainerProperty("Status", String.class, null);
        this.tasksTable.addContainerProperty("Submit date", String.class, null);
        this.tasksTable.addContainerProperty("Completed date", String.class, null);
        this.tasksTable.addStyleName(Reindeer.TABLE_STRONG);
        this.tasksTable.setWidth(99, Unit.PERCENTAGE);
        this.tasksTable.setPageLength(15);

        this.statusField = new TextField("Status:");
        this.typeField = new TextField("Type:");
        this.offsetField = new TextField("Offset:");
        this.limitField = new TextField("Limit:");
        this.offsetField.setWidth("100px");
        this.limitField.setWidth("100px");

        Button refreshButton = new Button("Refresh tasks");
        refreshButton.addClickListener(new RefreshListener());

        FormLayout filterLayout = new FormLayout();
        filterLayout.setMargin(new MarginInfo(false, false, false, true));
        filterLayout.setSpacing(true);
        filterLayout.addComponent(statusField);
        filterLayout.addComponent(typeField);
        HorizontalLayout offsetLimit = new HorizontalLayout();
        offsetLimit.setSpacing(true);
        offsetLimit.addComponent(offsetField);
        offsetLimit.addComponent(limitField);
        filterLayout.addComponent(offsetLimit);
        filterLayout.addComponent(refreshButton);

        this.tasksTable.addItemClickListener(event -> {
            Object taskId = event.getItem().getItemProperty("Task ID").getValue();
            if (taskId != null) {
                taskIdField.setValue(taskId.toString());
                loadTaskDetails(taskId.toString());
            }
        });

        this.taskIdField = new TextField("Task ID:");
        this.taskIdField.setWidth("400px");
        this.timeoutField = new TextField("Timeout (e.g. 30s, 5m, 1d):");
        this.timeoutField.setWidth("400px");

        Button detailsButton = new Button("Get details");
        detailsButton.addClickListener(new DetailsListener());
        Button awaitButton = new Button("Await completion");
        awaitButton.addClickListener(new AwaitListener());
        Button cancelButton = new Button("Cancel task");
        cancelButton.addClickListener(new CancelListener());

        HorizontalLayout actions = new HorizontalLayout();
        actions.setSpacing(true);
        actions.addComponent(detailsButton);
        actions.addComponent(awaitButton);
        actions.addComponent(cancelButton);

        this.detailsLabel = new Label("", ContentMode.HTML);
        this.detailsLabel.setWidth(99f, Unit.PERCENTAGE);

        VerticalLayout detailsLayout = new VerticalLayout();
        detailsLayout.setMargin(true);
        detailsLayout.setSpacing(true);
        detailsLayout.addComponent(taskIdField);
        detailsLayout.addComponent(timeoutField);
        detailsLayout.addComponent(actions);
        detailsLayout.addComponent(detailsLabel);

        Panel detailsPanel = new Panel("Task details");
        detailsPanel.setContent(detailsLayout);

        HorizontalSplitPanel splitPanel = new HorizontalSplitPanel();
        splitPanel.setStyleName(Reindeer.SPLITPANEL_SMALL);
        splitPanel.setFirstComponent(tasksTable);
        splitPanel.setSecondComponent(detailsPanel);
        splitPanel.setLocked(true);

        layout.addComponent(splitPanel);

        refreshTasks();
        return layout;
    }

    private VerticalLayout createRegularTasksTab() {
        VerticalLayout layout = new VerticalLayout();
        layout.setMargin(true);
        layout.setSpacing(true);

        this.messagesPerSecondField = new TextField("messagesPerSecond (optional):");
        this.modeField = new TextField("mode (optional, e.g. rebuildAll / fixOutdated):");
        this.failedTaskIdField = new TextField("failed task id (optional):");
        this.trustedProjectionField = new TextField("trustMessageProjection (true/false):");
        this.quotaComponentsField = new TextField("quotaComponent (optional, e.g. MAILBOX,JMAP_UPLOADS):");
        this.usersPerSecondField = new TextField("usersPerSecond (optional):");

        Button reindexAllButton = new Button("ReIndex all mailboxes");
        reindexAllButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String taskId = jamesClient.reindexAllMailboxesTask(parseInteger(messagesPerSecondField.getValue()), modeField.getValue(), failedTaskIdField.getValue());
                Notification.show(taskId != null ? "Reindex task: " + taskId : "Reindex failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button recomputeCountersButton = new Button("Recompute mailbox counters");
        recomputeCountersButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String value = trustedProjectionField.getValue();
                boolean trust = value != null && value.trim().equalsIgnoreCase("true");
                String taskId = jamesClient.recomputeMailboxCountersTask(trust);
                Notification.show(taskId != null ? "Recompute counters task: " + taskId : "Recompute failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button solveMailboxButton = new Button("Solve mailbox inconsistencies");
        solveMailboxButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String taskId = jamesClient.solveMailboxInconsistenciesTask();
                Notification.show(taskId != null ? "Solve task: " + taskId : "Solve failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button createMissingParentsButton = new Button("Create missing parents");
        createMissingParentsButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String taskId = jamesClient.createMissingParentsTask();
                Notification.show(taskId != null ? "Create parents task: " + taskId : "Create failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button recomputeFastViewButton = new Button("Recompute fast view projection");
        recomputeFastViewButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                Integer mps = parseInteger(messagesPerSecondField.getValue());
                String taskId = jamesClient.recomputeFastViewProjectionItemsTask(mps != null ? mps : 10);
                Notification.show(taskId != null ? "Fast view projection task: " + taskId : "Operation failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button populateQueryViewButton = new Button("Populate email query view");
        populateQueryViewButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                Integer mps = parseInteger(messagesPerSecondField.getValue());
                String taskId = jamesClient.populateEmailQueryViewTask(mps != null ? mps : 10);
                Notification.show(taskId != null ? "Populate query view task: " + taskId : "Operation failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button populateFilteringButton = new Button("Populate filtering projection");
        populateFilteringButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String taskId = jamesClient.populateFilteringProjectionTask();
                Notification.show(taskId != null ? "Populate filtering projection task: " + taskId : "Operation failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button solveMessageInconsistenciesButton = new Button("Solve message inconsistencies");
        solveMessageInconsistenciesButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String taskId = jamesClient.solveMessageInconsistenciesTask(parseInteger(messagesPerSecondField.getValue()), modeField.getValue());
                Notification.show(taskId != null ? "Solve message inconsistencies task: " + taskId : "Operation failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button recomputeQuotasButton = new Button("Recompute current quotas");
        recomputeQuotasButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String[] components = null;
                String raw = quotaComponentsField.getValue();
                if (raw != null && !raw.trim().isEmpty()) {
                    components = raw.trim().split(",");
                }
                String taskId = jamesClient.recomputeCurrentQuotasTask(usersPerSecondField.getValue(), components);
                Notification.show(taskId != null ? "Recompute quotas task: " + taskId : "Operation failed", Type.HUMANIZED_MESSAGE);
            }
        });

        Button cleanJmapButton = new Button("Clean JMAP uploads");
        cleanJmapButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String taskId = jamesClient.cleanJmapUploadsTask();
                Notification.show(taskId != null ? "JMAP cleanup task: " + taskId : "Operation failed", Type.HUMANIZED_MESSAGE);
            }
        });

        HorizontalLayout row1 = new HorizontalLayout();
        row1.setSpacing(true);
        row1.addComponent(reindexAllButton);
        row1.addComponent(recomputeCountersButton);
        row1.addComponent(solveMailboxButton);

        HorizontalLayout row2 = new HorizontalLayout();
        row2.setSpacing(true);
        row2.addComponent(createMissingParentsButton);
        row2.addComponent(recomputeFastViewButton);
        row2.addComponent(populateQueryViewButton);

        HorizontalLayout row3 = new HorizontalLayout();
        row3.setSpacing(true);
        row3.addComponent(populateFilteringButton);
        row3.addComponent(solveMessageInconsistenciesButton);
        row3.addComponent(recomputeQuotasButton);
        row3.addComponent(cleanJmapButton);

        FormLayout params = new FormLayout();
        params.setSpacing(true);
        params.addComponent(messagesPerSecondField);
        params.addComponent(modeField);
        params.addComponent(failedTaskIdField);
        params.addComponent(trustedProjectionField);
        params.addComponent(quotaComponentsField);
        params.addComponent(usersPerSecondField);

        layout.addComponent(new Label("<b>Regular tasks</b>", ContentMode.HTML));
        layout.addComponent(params);
        layout.addComponent(row1);
        layout.addComponent(row2);
        layout.addComponent(row3);
        return layout;
    }

    private void refreshTasks() {
        Integer limit = parseInteger(limitField.getValue());
        Integer offset = parseInteger(offsetField.getValue());
        JSONArray tasks = jamesClient.listTasks(statusField.getValue(), typeField.getValue(), offset, limit);

        tasksTable.removeAllItems();
        for (int i = 0; i < tasks.length(); i++) {
            try {
                JSONObject task = tasks.getJSONObject(i);
                Object itemId = tasksTable.addItem();
                Item row = tasksTable.getItem(itemId);
                row.getItemProperty("Task ID").setValue(task.optString("taskId", ""));
                row.getItemProperty("Type").setValue(task.optString("type", ""));
                row.getItemProperty("Status").setValue(task.optString("status", ""));
                row.getItemProperty("Submit date").setValue(task.optString("submitDate", ""));
                row.getItemProperty("Completed date").setValue(task.optString("completedDate", ""));
            } catch (JSONException e) {
                LOG.error(e.toString());
            }
        }
        tasksTable.refreshRowCache();
    }

    private void loadTaskDetails(String taskId) {
        JSONObject details = jamesClient.getTaskDetails(taskId);
        detailsLabel.setValue(formatJson(details.toString(2)).replace("\n", "<br/>"));
    }

    private static Integer parseInteger(String value) {
        try {
            return (value == null || value.trim().isEmpty()) ? null : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatJson(String json) {
        return json.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private class RefreshListener implements Button.ClickListener {
        private static final long serialVersionUID = 1L;

        @Override
        public void buttonClick(ClickEvent event) {
            refreshTasks();
        }
    }

    private class DetailsListener implements Button.ClickListener {
        private static final long serialVersionUID = 1L;

        @Override
        public void buttonClick(ClickEvent event) {
            String taskId = taskIdField.getValue();
            if (taskId == null || taskId.trim().isEmpty()) {
                Notification.show("Please, specify a task id", Type.WARNING_MESSAGE);
                return;
            }
            loadTaskDetails(taskId.trim());
        }
    }

    private class AwaitListener implements Button.ClickListener {
        private static final long serialVersionUID = 1L;

        @Override
        public void buttonClick(ClickEvent event) {
            String taskId = taskIdField.getValue();
            if (taskId == null || taskId.trim().isEmpty()) {
                Notification.show("Please, specify a task id", Type.WARNING_MESSAGE);
                return;
            }
            JSONObject report = jamesClient.awaitTask(taskId.trim(), timeoutField.getValue());
            detailsLabel.setValue(formatJson(report.toString(2)).replace("\n", "<br/>"));
        }
    }

    private class CancelListener implements Button.ClickListener {
        private static final long serialVersionUID = 1L;

        @Override
        public void buttonClick(ClickEvent event) {
            String taskId = taskIdField.getValue();
            if (taskId == null || taskId.trim().isEmpty()) {
                Notification.show("Please, specify a task id", Type.WARNING_MESSAGE);
                return;
            }
            boolean cancelled = jamesClient.cancelTask(taskId.trim());
            Notification.show(cancelled ? "Task cancelled" : "Task cancel failed", Type.HUMANIZED_MESSAGE);
            refreshTasks();
        }
    }
}
