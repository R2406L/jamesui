package org.apache.james.jamesui.frontend.administration.domains;

import org.apache.james.jamesui.backend.api.Client;

import com.vaadin.data.validator.StringLengthValidator;
import com.vaadin.shared.ui.label.ContentMode;
import com.vaadin.shared.ui.MarginInfo;
import com.vaadin.ui.Button;
import com.vaadin.ui.Button.ClickEvent;
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.HorizontalSplitPanel;
import com.vaadin.ui.Label;
import com.vaadin.ui.Notification;
import com.vaadin.ui.Notification.Type;
import com.vaadin.ui.ProgressBar;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;
import com.vaadin.ui.themes.Reindeer;

import java.lang.Integer;

public class DomainQuota {

    private static final int KB = 1024;
    private static final int MB = 1024 * 1024;
    private static final int GB = 1024 * 1024 * 1024;
    private static final int TB = 1024 * 1024 * 1024 * 1024;

    private Client client;

    public VerticalLayout quotasLayout;

    private String domain;

    private FormLayout setQuotaFormLayout;

    private Label formLabel;
    private TextField setQuotaSizeField;
    private TextField setQuotaCountField;

    private Label sizeLabel;
    private Label countLabel;
    private ProgressBar sizeBar;
    private ProgressBar countBar;

    private Button setQuotaButton;

    public DomainQuota(final Client client) {
        this.client = client;

        this.quotasLayout = new VerticalLayout();
        this.quotasLayout.setMargin(true);

        this.setQuotaFormLayout = new FormLayout();
        this.setQuotaFormLayout.setSpacing(true);
        this.setQuotaFormLayout.setMargin(new MarginInfo(false, false, false, true));

        this.setQuotaSizeField = new TextField("Size:");
        this.setQuotaSizeField.setWidth("300px");
        this.setQuotaSizeField.setRequired(true);
        this.setQuotaSizeField.setRequiredError("Required field");
        this.setQuotaSizeField.setImmediate(true);
        this.setQuotaSizeField.addValidator(new StringLengthValidator("Must not be empty", 1, 100, false));

        this.setQuotaCountField = new TextField("Count:");
        this.setQuotaCountField.setWidth("300px");
        this.setQuotaCountField.setRequired(true);
        this.setQuotaCountField.setRequiredError("Required field");
        this.setQuotaCountField.setImmediate(true);
        this.setQuotaCountField.addValidator(new StringLengthValidator("Must not be empty", 1, 100, false));

        this.setQuotaButton = new Button("Set quota");
        this.setQuotaButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            public void buttonClick(ClickEvent event) {
                boolean resp = client.setDomainQuota(domain, parseInteger(setQuotaCountField.getValue()), parseInteger(setQuotaSizeField.getValue()));
                if (resp) {
                    Notification.show("Quota set successfully", Type.HUMANIZED_MESSAGE);
                    setDomain(domain);
                } else {
                    Notification.show("Quota set error", Type.HUMANIZED_MESSAGE);
                }
            }
        });

        this.formLabel = new Label("Please select domain:", ContentMode.HTML);

        this.setQuotaFormLayout.addComponent(formLabel);
        this.setQuotaFormLayout.addComponent(setQuotaSizeField);
        this.setQuotaFormLayout.addComponent(setQuotaCountField);
        this.setQuotaFormLayout.addComponent(setQuotaButton);

        VerticalLayout quotaStatusLayout = new VerticalLayout();
        this.sizeLabel = new Label("Domain size quota is unknown", ContentMode.HTML);

        this.sizeBar = generateBar();
        this.sizeBar.setValue((float) 0.0);

        this.countLabel = new Label("Domain count quota is unknown", ContentMode.HTML);

        this.countBar = generateBar();
        this.countBar.setValue((float) 0.0);

        quotaStatusLayout.addComponent(sizeLabel);
        quotaStatusLayout.addComponent(sizeBar);
        quotaStatusLayout.addComponent(countLabel);
        quotaStatusLayout.addComponent(countBar);

        HorizontalSplitPanel splitPanel = new HorizontalSplitPanel();
        splitPanel.setStyleName(Reindeer.SPLITPANEL_SMALL);
        splitPanel.setFirstComponent(quotaStatusLayout);
        splitPanel.setSecondComponent(setQuotaFormLayout);
        splitPanel.setLocked(true);
        splitPanel.setHeight("250px");

        this.quotasLayout.addComponent(splitPanel);
    }

    private static ProgressBar generateBar() {
        ProgressBar bar = new ProgressBar();
        bar.setIndeterminate(true);
        bar.setWidth("300px");
        bar.setEnabled(true);
        bar.setVisible(true);
        bar.setIndeterminate(false);
        return bar;
    }

    public VerticalLayout getQuotasLayout() {
        return this.quotasLayout;
    }

    public void setDomain(String domain) {
        int[][] quotas = this.client.getDomainQuota(domain);

        this.domain = domain;
        this.formLabel.setValue("Set domain <b>" + this.domain + "</b> quota:");

        String sizeQuota = (quotas[0][0] > 0) ? getHumanSize(quotas[0][0]) : unlimitedIfNegative(quotas[0][0]);
        this.sizeLabel.setValue("Domain size quota is <b>" + sizeQuota + " / " + getHumanSize(quotas[0][1]) + "</b>");
        this.sizeBar.setValue((quotas[0][2] / 100 > 1) ? 1 : (float) quotas[0][2] / 100);

        String countQuota = (quotas[1][0] > 0) ? String.valueOf(quotas[1][0]) : unlimitedIfNegative(quotas[1][0]);
        this.countLabel.setValue("Domain count quota is <b>" + countQuota + " / " + quotas[1][1] + "</b>");
        this.countBar.setValue((quotas[1][2] / 100 > 1) ? 1 : (float) quotas[1][2] / 100);
    }

    private String unlimitedIfNegative(int value) {
        return value < 0 ? "Unlimited" : "Not set";
    }

    private String getHumanSize(int size) {
        if (size < KB) return size + "B";
        else if (size < MB) return (size / KB) + "KB";
        else if (size < GB) return (size / MB) + "MB";
        else if (size < TB) return (size / GB) + "GB";
        else return (size / TB) + "TB";
    }

    private static Integer parseInteger(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
