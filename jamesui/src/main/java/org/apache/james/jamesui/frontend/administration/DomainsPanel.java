
package org.apache.james.jamesui.frontend.administration;

import java.io.File;

import org.apache.james.jamesui.backend.api.Client;
import org.apache.james.jamesui.frontend.administration.domains.DomainQuota;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.vaadin.dialogs.ConfirmDialog;

import com.jensjansson.pagedtable.PagedTable;
import com.vaadin.data.Item;
import com.vaadin.data.validator.StringLengthValidator;
import com.vaadin.event.ItemClickEvent;
import com.vaadin.event.MouseEvents;
import com.vaadin.server.FileResource;
import com.vaadin.server.VaadinService;
import com.vaadin.shared.ui.MarginInfo;
import com.vaadin.ui.Button;
import com.vaadin.ui.Button.ClickEvent;
import com.vaadin.ui.FormLayout;
import com.vaadin.ui.HorizontalSplitPanel;
import com.vaadin.ui.Image;
import com.vaadin.ui.Label;
import com.vaadin.ui.Notification;
import com.vaadin.ui.Notification.Type;
import com.vaadin.ui.Table;
import com.vaadin.ui.Table.ColumnGenerator;
import com.vaadin.ui.TabSheet;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;
import com.vaadin.ui.themes.Reindeer;

/**
 * Create the panel with the operations to manage a James domains
 * 
 * @author fulvio
 *
 */
public class DomainsPanel extends VerticalLayout {
	
	private static final long serialVersionUID = 1L;	

	private final static Logger LOG = LoggerFactory.getLogger(DomainsPanel.class);
	
	private Client jamesClient;
	private final DomainQuota domainQuota;
	private final DomainAliasesPanel domainAliasesPanel;
	
	private Label totalDomain;	
	private PagedTable domainsTable;
	private TextField newDomainTextField;	
	private VerticalLayout leftPanelLayout;
	private HorizontalSplitPanel horizontalSplitPanel;
	private FormLayout addDomainFormLayout;
	private Button addDomainButton;	
	
	/**
	 * Constructor
	 */	
	public DomainsPanel(final Client client) {		
			
            setMargin(true);
            setSizeFull();

            this.jamesClient = client;
            this.domainQuota = new DomainQuota(this.jamesClient);
            this.domainAliasesPanel = new DomainAliasesPanel(this.jamesClient);

            String[] domains = jamesClient.getDomains();         
            LOG.debug("Found "+ domains.length +" domains");

            this.leftPanelLayout = new VerticalLayout();	
            this.leftPanelLayout.setSizeFull();        

            this.totalDomain = new Label();

            this.domainsTable = new PagedTable(""); 
            this.domainsTable.setSelectable( true );
            this.domainsTable.addContainerProperty("Domain", String.class, null);
            this.domainsTable.addStyleName(Reindeer.TABLE_STRONG);		
            this.domainsTable.setWidth(90, Unit.PERCENTAGE);
            this.domainsTable.setPageLength(15);
         
	    this.updateTableDataSet(domains);		    

            this.domainsTable.addGeneratedColumn("Delete", new DeleteColoumnGenerator());
            this.domainsTable.setColumnWidth("Delete", 40);

            this.leftPanelLayout.addComponent(totalDomain);	
            this.leftPanelLayout.addComponent(domainsTable);	
            this.leftPanelLayout.addComponent(domainsTable.createControls());

            this.domainsTable.addItemClickListener(new ItemClickEvent.ItemClickListener() {
                @Override
                public void itemClick(ItemClickEvent event) {
                    String selectedDomain = (String) event.getItem().getItemProperty("Domain").getValue();
                    selectDomain(selectedDomain);
                }
            });

            this.newDomainTextField = new TextField("Domain Name");
            this.newDomainTextField.setWidth("400px");
            this.newDomainTextField.setRequired(true);        
            this.newDomainTextField.setRequiredError("Required field");
            this.newDomainTextField.setImmediate(true);	
            this.newDomainTextField.addValidator(new StringLengthValidator("Must not be empty", 1, 100, false));		

            this.addDomainButton = new Button("Add Domain");		
            this.addDomainButton.addClickListener(new AddDomainButtonListener());

                    /* right panel: the editing form to add new domains */
            this.addDomainFormLayout = new FormLayout();	
            this.addDomainFormLayout.setSpacing(true);
            this.addDomainFormLayout.setMargin(new MarginInfo(false, false, false, true));
            this.addDomainFormLayout.addComponent(newDomainTextField);
            this.addDomainFormLayout.addComponent(addDomainButton);	 	

            VerticalLayout addDomainPanelLayout = new VerticalLayout();
            addDomainPanelLayout.setMargin(true);
            addDomainPanelLayout.addComponent(addDomainFormLayout);

            TabSheet domainsTabsheet = new TabSheet();
            domainsTabsheet.addTab(addDomainPanelLayout, "Add Domain");
            domainsTabsheet.addTab(domainAliasesPanel, "Domain aliases");
            domainsTabsheet.addTab(this.domainQuota.getQuotasLayout(), "Quota");

            this.horizontalSplitPanel = new HorizontalSplitPanel();
            this.horizontalSplitPanel.setStyleName(Reindeer.SPLITPANEL_SMALL);
            this.horizontalSplitPanel.setFirstComponent(leftPanelLayout);
            this.horizontalSplitPanel.setSecondComponent(domainsTabsheet);	 
            this.horizontalSplitPanel.setLocked(true);

            this.addComponent(horizontalSplitPanel);			
	}

	/**
	 * Select a domain in the main table and update dependent components
	 */
	public void selectDomain(String selectedDomain) {
	    Notification.show("Selected domain: " + selectedDomain);
	    domainQuota.setDomain(selectedDomain);
	    domainAliasesPanel.setDomain(selectedDomain);
	}
	
	/**
	 * Insert in the Domains table the data-set provided in argument
	 * @param data
	 */
	private void updateTableDataSet(String[] dataSet){
		
            Object newItemId = null;
	    Item row = null;
		
	    domainsTable.removeAllItems();
	    
            for (int i=0; i<dataSet.length; i++) {
        	
	    	newItemId = domainsTable.addItem();
	    	row = domainsTable.getItem(newItemId);
	        row.getItemProperty("Domain").setValue(dataSet[i]);
	    }
		
            domainsTable.refreshRowCache();
            totalDomain.setValue("Total Domain: "+dataSet.length);
	}
	
	/**
	 * Show a window confirmation using Vaadin "confirm window" component
	 * @param message The message to show in the confirm window
	 * @param itemToRemove the domain to delete
	 */
	private void showConfirm(String message, final String itemToRemove, final Client jamesClient) {	
            ConfirmDialog.show(this.getUI(), "Please Confirm:", message,"Yes","No", new ConfirmDialog.Listener() {
                private static final long serialVersionUID = 1L;
                public void onClose(ConfirmDialog dialog) {
                    if (dialog.isConfirmed()) {	                	
                        jamesClient.removeDomain(itemToRemove);
                        updateTableDataSet(jamesClient.getDomains());
                        Notification.show("Domain Removed Successfully !", Type.HUMANIZED_MESSAGE);
                    }
                }
            });
	}
	
	/**
	 * Listener for the "Add domain button"
	 * @author fulvio
	 *
	 */
	private class AddDomainButtonListener implements com.vaadin.ui.Button.ClickListener {
            private static final long serialVersionUID = 1L;

            @Override
            public void buttonClick(ClickEvent event) {
                String newDomain = newDomainTextField.getValue();
                newDomainTextField.validate(); 
				
                jamesClient.addDomain(newDomain);				
                Notification.show("New Domain Added successfully !", Type.HUMANIZED_MESSAGE);				
                updateTableDataSet(jamesClient.getDomains());
            }		
	}
	
	
	/**
	 * Column Generator for the "delete domain" table column
	 * @author fulvio
	 *
	 */
	private class DeleteColoumnGenerator implements ColumnGenerator {
            private static final long serialVersionUID = 1L;

            @Override
	    public Object generateCell(final Table source, final Object itemId, Object columnId) {			 
	        String basepath = VaadinService.getCurrent().getBaseDirectory().getAbsolutePath();
	        FileResource resource = new FileResource(new File(basepath +"/WEB-INF/images/delete.png")); 
	        Image deleteDomainImage = new Image("", resource);
                deleteDomainImage.setHeight("16px");
	        deleteDomainImage.setDescription("Delete Domain");
	        deleteDomainImage.setAlternateText("Delete");
	        deleteDomainImage.addClickListener(new MouseEvents.ClickListener() {
                    private static final long serialVersionUID = 1L;

                    @Override
                    public void click(com.vaadin.event.MouseEvents.ClickEvent event) {

                            Item selectedItem = source.getContainerDataSource().getItem(itemId);
                            showConfirm("Delete ? "+ selectedItem.getItemProperty("Domain").getValue(), selectedItem.getItemProperty("Domain").getValue()+"", jamesClient);							 
                    }
                });	

	        return deleteDomainImage;
	    }		
	}
}
