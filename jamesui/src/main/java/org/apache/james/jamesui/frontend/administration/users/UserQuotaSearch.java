package org.apache.james.jamesui.frontend.administration.users;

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
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.Label;
import com.vaadin.ui.Table;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;

public class UserQuotaSearch {

    private static final Logger LOG = LoggerFactory.getLogger(UserQuotaSearch.class);

    public interface UserSelector {
        void select(String user);
    }

    private final Client client;
    private final UserSelector selector;

    private final VerticalLayout layout;
    private final Table table;
    private final TextField minField;
    private final TextField maxField;
    private final TextField domainField;
    private final TextField limitField;
    private final TextField offsetField;

    public UserQuotaSearch(final Client client, final UserSelector selector) {
        this.client = client;
        this.selector = selector;

        this.layout = new VerticalLayout();
        this.layout.setMargin(true);
        this.layout.setSpacing(true);

        this.minField = new TextField("Min occupation ratio:");
        this.maxField = new TextField("Max occupation ratio:");
        this.domainField = new TextField("Domain:");
        this.limitField = new TextField("Limit:");
        this.offsetField = new TextField("Offset:");

        this.table = new Table();
        this.table.setSelectable(true);
        this.table.addContainerProperty("Username", String.class, null);
        this.table.addContainerProperty("Count ratio", String.class, null);
        this.table.addContainerProperty("Size ratio", String.class, null);
        this.table.setWidth(99f, Sizeable.Unit.PERCENTAGE);
        this.table.setPageLength(15);

        this.table.addItemClickListener(event -> {
            Object user = event.getItem().getItemProperty("Username").getValue();
            if (user != null) {
                selector.select(user.toString());
            }
        });

        Button searchButton = new Button("Search");
        searchButton.addClickListener(new Button.ClickListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                search();
            }
        });

        FormLayout formLayout = new FormLayout();
        formLayout.setSpacing(true);
        formLayout.addComponent(minField);
        formLayout.addComponent(maxField);
        formLayout.addComponent(domainField);
        formLayout.addComponent(limitField);
        formLayout.addComponent(offsetField);
        formLayout.addComponent(searchButton);

        this.layout.addComponent(new Label("<b>Search users by quota ratio</b>", ContentMode.HTML));
        this.layout.addComponent(formLayout);
        this.layout.addComponent(table);
    }

    public VerticalLayout getLayout() {
        return this.layout;
    }

    public void search() {
        JSONArray users = client.searchUserByQuotaRatio(
                minField.getValue(), maxField.getValue(),
                parseNullableInt(limitField.getValue()), parseNullableInt(offsetField.getValue()),
                domainField.getValue());
        table.removeAllItems();
        for (int i = 0; i < users.length(); i++) {
            try {
                JSONObject entry = users.getJSONObject(i);
                JSONObject detail = entry.optJSONObject("detail");
                JSONObject occupation = detail != null ? detail.optJSONObject("occupation") : null;
                JSONObject ratio = occupation != null ? occupation.optJSONObject("ratio") : null;
                Object itemId = table.addItem();
                Item row = table.getItem(itemId);
                row.getItemProperty("Username").setValue(entry.optString("username", ""));
                row.getItemProperty("Count ratio").setValue(ratio != null ? String.valueOf(ratio.optDouble("count", 0)) : "");
                row.getItemProperty("Size ratio").setValue(ratio != null ? String.valueOf(ratio.optDouble("size", 0)) : "");
            } catch (Exception e) {
                LOG.error(e.toString());
            }
        }
        table.refreshRowCache();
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
}
