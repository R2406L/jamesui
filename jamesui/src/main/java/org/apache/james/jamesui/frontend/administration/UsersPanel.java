
package org.apache.james.jamesui.frontend.administration;

import java.io.File;

import org.apache.commons.lang.StringUtils;
import org.apache.james.jamesui.backend.api.Client;
import org.apache.james.jamesui.frontend.administration.users.MailboxOperations;
import org.apache.james.jamesui.frontend.administration.users.Quota;
import org.apache.james.jamesui.frontend.administration.users.UserOperations;
import org.apache.james.jamesui.frontend.administration.users.UserQuotaSearch;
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
import com.vaadin.ui.PasswordField;
import com.vaadin.ui.Table;
import com.vaadin.ui.Table.ColumnGenerator;
import com.vaadin.ui.TabSheet;
import com.vaadin.ui.TextField;
import com.vaadin.ui.VerticalLayout;
import com.vaadin.ui.themes.Reindeer;

/**
 * The management panel for James server users
 *
 */
public class UsersPanel extends VerticalLayout {
	
    private Client jamesClient;

    private Quota userQuota;
    private UserOperations userOperations;
    private MailboxOperations mailboxOperations;
    private UserQuotaSearch userQuotaSearch;
    
    private Label totalUsers;
    private PagedTable usersTable;
    private PagedTable mailboxesTable;
    private TextField newUserTextField;
    private PasswordField newUserPasswordTextField;
    private VerticalLayout leftPanelLayout;	
    private HorizontalSplitPanel horizontalSplitPanel;
    private FormLayout addUserFormLayout;
    private FormLayout editUserFormLayout;	
    private VerticalLayout rightPanelLayout;
    private Button addUserButton;

    private TextField selectedUserText;	
    private PasswordField newUserPasswordText;	
    private PasswordField retypeNewUserPasswordText; 		
    private Button changePasswordButton;

    private static final long serialVersionUID = 1L;

    /**
     * Constructor
     */
    public UsersPanel(final Client client) {	

        setMargin(true);
        setSizeFull();
		 
        this.jamesClient = client;
        this.userQuota = new Quota(this.jamesClient);
        this.userOperations = new UserOperations(this.jamesClient);
        this.mailboxOperations = new MailboxOperations(this.jamesClient);
        this.userQuotaSearch = new UserQuotaSearch(this.jamesClient, new UserQuotaSearch.UserSelector() {
            @Override
            public void select(String user) {
                selectUser(user);
            }
        });
        String[] dataSet = this.jamesClient.getAllusers();
        
        // table layout
        this.leftPanelLayout = new VerticalLayout();			    

        this.totalUsers = new Label();

        this.usersTable = new PagedTable("");	   
        this.usersTable.setSelectable( true );
        this.usersTable.addContainerProperty("Users", String.class, null);	   
        this.usersTable.addStyleName(Reindeer.TABLE_STRONG);		
        this.usersTable.setWidth(99, Unit.PERCENTAGE);
        this.usersTable.setPageLength(15);
        this.usersTable.addGeneratedColumn("Delete", new DeleteColoumnGenerator());					 
        this.usersTable.setColumnWidth("Delete", 40);

        this.updateUsersTable(dataSet);

        this.leftPanelLayout.addComponent(totalUsers);
        this.leftPanelLayout.addComponent(usersTable);
        this.leftPanelLayout.addComponent(usersTable.createControls());

        // Add new user panel
        this.newUserTextField = new TextField("User:");
        this.newUserTextField.setWidth("300px");
        this.newUserTextField.setRequired(true);        
        this.newUserTextField.setRequiredError("Required field");
        this.newUserTextField.setImmediate(true);	
        this.newUserTextField.addValidator(new StringLengthValidator("Must not be empty", 1, 100, false));	

        this.newUserPasswordTextField = new PasswordField("Password:");
        this.newUserPasswordTextField.setWidth("300px");
        this.newUserPasswordTextField.setRequired(true);        
        this.newUserPasswordTextField.setRequiredError("Required field");
        this.newUserPasswordTextField.setImmediate(true);	
        this.newUserPasswordTextField.addValidator(new StringLengthValidator("Must not be empty", 1, 100, false));	

        this.addUserButton = new Button("Add User");		
        this.addUserButton.addClickListener(new AddUserButtonListener());

        VerticalLayout addUserPanelLayout = new VerticalLayout();
        addUserPanelLayout.setMargin(true);

        this.addUserFormLayout = new FormLayout();	
        this.addUserFormLayout.setSpacing(true);
        this.addUserFormLayout.setMargin(new MarginInfo(false, false, false, true));		
        this.addUserFormLayout.addComponent(new Label("Note: User must contain an existing @domain part"));
        this.addUserFormLayout.addComponent(newUserTextField);
        this.addUserFormLayout.addComponent(newUserPasswordTextField);
        this.addUserFormLayout.addComponent(addUserButton);	

        addUserPanelLayout.addComponent(addUserFormLayout);

        // Editing panel
        this.selectedUserText = new TextField("User:");
        this.selectedUserText.setWidth("300px");

        this.newUserPasswordText = new PasswordField("New password:");
        this.newUserPasswordText.addValidator(new StringLengthValidator("Must not be empty", 1, 100, false));
        this.newUserPasswordText.setRequired(true);        
        this.newUserPasswordText.setRequiredError("Required field");	   
        this.newUserPasswordText.setWidth("300px");

        this.retypeNewUserPasswordText = new PasswordField("Confirm password:");
        this.retypeNewUserPasswordText.addValidator(new StringLengthValidator("Must not be empty", 1, 100, false));
        this.retypeNewUserPasswordText.setRequired(true);        
        this.retypeNewUserPasswordText.setRequiredError("Required field");	 
        this.retypeNewUserPasswordText.setWidth("300px");

        this.changePasswordButton = new Button("Change Password");
        this.changePasswordButton.addClickListener(new ChangeUserPasswordButtonListener());

        VerticalLayout editUserPanelLayout = new VerticalLayout();
        editUserPanelLayout.setMargin(true);
        
        this.editUserFormLayout = new FormLayout();
        this.editUserFormLayout.setMargin(new MarginInfo(true,false,false,true)); 
        this.editUserFormLayout.setSpacing(true);
        this.editUserFormLayout.setEnabled(false);
        this.editUserFormLayout.addComponent(new Label("Editing Form:")); //placeholder
        this.editUserFormLayout.addComponent(selectedUserText);	
        this.editUserFormLayout.addComponent(newUserPasswordText);	
        this.editUserFormLayout.addComponent(retypeNewUserPasswordText);		
        this.editUserFormLayout.addComponent(changePasswordButton);	

        editUserPanelLayout.addComponent(editUserFormLayout);	
        
        // Mailboxes
        VerticalLayout mailboxesPanelLayout = new VerticalLayout();
        mailboxesPanelLayout.setMargin(true);
        
        Button reindexButton = new Button("Reindex mailboxes");
        reindexButton.addClickListener(new ReindexMailboxesButtonListener());
        
        this.mailboxesTable = new PagedTable("");	   
        this.mailboxesTable.setSelectable( true );
        this.mailboxesTable.addContainerProperty("Mailbox", String.class, null);
        this.mailboxesTable.addContainerProperty("Id", String.class, null);
        this.mailboxesTable.addStyleName(Reindeer.TABLE_STRONG);		
        this.mailboxesTable.setWidth(99, Unit.PERCENTAGE);
        this.mailboxesTable.setPageLength(15);
        
        mailboxesPanelLayout.addComponent(reindexButton);
        mailboxesPanelLayout.addComponent(mailboxesTable);
        
        // Quota layout
        VerticalLayout quota = this.userQuota.getQuotasLayout();
        
        // User operations layout
        VerticalLayout userOperationsLayout = this.userOperations.getLayout();
        
        // Mailbox operations layout
        VerticalLayout mailboxOperationsLayout = this.mailboxOperations.getLayout();
        
        // Search by quota ratio layout
        VerticalLayout userQuotaSearchLayout = this.userQuotaSearch.getLayout();
        
        // Global layout
        TabSheet usersTabsheet = new TabSheet();
        usersTabsheet.addTab(addUserPanelLayout,"Add User");
        usersTabsheet.addTab(editUserPanelLayout,"Edit User");
        usersTabsheet.addTab(mailboxesPanelLayout,"Mailboxes");
        usersTabsheet.addTab(quota,"Quotas");
        usersTabsheet.addTab(userOperationsLayout,"User operations");
        usersTabsheet.addTab(mailboxOperationsLayout,"Mailbox operations");
        usersTabsheet.addTab(userQuotaSearchLayout,"Search by ratio");

        this.horizontalSplitPanel = new HorizontalSplitPanel();
        this.horizontalSplitPanel.setStyleName(Reindeer.SPLITPANEL_SMALL);
        this.horizontalSplitPanel.setFirstComponent(leftPanelLayout);	  
        this.horizontalSplitPanel.setSecondComponent(usersTabsheet);	
        this.horizontalSplitPanel.setLocked(true);

        this.addComponent(horizontalSplitPanel);			
    }
	
	
    /**
     * Column generator for Delete column of the user Table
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
            deleteDomainImage.setDescription("Delete user");
            deleteDomainImage.setAlternateText("Delete");
            deleteDomainImage.addClickListener(new MouseEvents.ClickListener() {
                private static final long serialVersionUID = 1L;

                @Override
                public void click(com.vaadin.event.MouseEvents.ClickEvent event) {							
                    Item selectedItem = source.getContainerDataSource().getItem(itemId);
                    showConfirmDeletion("Delete ? "+ selectedItem.getItemProperty("Users").getValue(), selectedItem.getItemProperty("Users").getValue()+"", jamesClient);							 
                }
            });	

            return deleteDomainImage;
        }		
    }	
	
	
    /**
     * Button Listener invoked when the user press the "Change password" button
     * @author fulvio
     *
     */
    private class ChangeUserPasswordButtonListener implements com.vaadin.ui.Button.ClickListener {
        private static final long serialVersionUID = 1L;

        public void buttonClick(ClickEvent event) {			
            if( newUserPasswordText.getValue().equals(retypeNewUserPasswordText.getValue()) && StringUtils.isNotEmpty(newUserPasswordText.getValue()) && StringUtils.isNotEmpty(retypeNewUserPasswordText.getValue()))				
                showConfirmEdit("Confirm new password ?", selectedUserText.getValue(),newUserPasswordText.getValue(), jamesClient);
            else{
                Notification.show("The two passwords must be equals and not empty, retry", Type.ERROR_MESSAGE);
                newUserPasswordText.setValue("");
                retypeNewUserPasswordText.setValue("");
            }	
        }
    }

    /**
     * Button Listener invoked when the user press the "Reindex mailboxes" button
     * @author r2406
     *
     */
    private class ReindexMailboxesButtonListener implements com.vaadin.ui.Button.ClickListener {
        private static final long serialVersionUID = 1L;

        public void buttonClick(ClickEvent event) {			
            showConfirmReindex("Confirm reindex task?", selectedUserText.getValue(), jamesClient);
        }
    }
    
	
    /**
     * Button Listener invoked when the user press the "Add User" button
     * @author fulvio
     *
     */
    private class AddUserButtonListener implements com.vaadin.ui.Button.ClickListener {
        private static final long serialVersionUID = 1L;

        public void buttonClick(ClickEvent event) {

            /* call the validators assigned at the input field: if fail, execution is stopped */
            newUserTextField.validate(); 
            newUserPasswordTextField.validate();

            if(!newUserTextField.getValue().contains("@"))
                Notification.show("Error, Username must have a @domainpart with existing domain", Type.ERROR_MESSAGE);
            else{					
                String domainToCheck = newUserTextField.getValue().split("@")[1]; 

                if(jamesClient.containsDomain(domainToCheck)){
                    jamesClient.addUser(newUserTextField.getValue(), newUserPasswordTextField.getValue());
                    Notification.show("New User Added successfully", Type.HUMANIZED_MESSAGE);
                    updateUsersTable(jamesClient.getAllusers());					
                }else{
                    Notification.show("Provided domain: "+domainToCheck+" does not exist in James", Type.ERROR_MESSAGE);
                }
            }
        }		
    }
	
    /**
     * Utility method to Insert/Update the Users table with the dataset provided in argument
     */
    private void updateUsersTable(String[] dataSet){

        //String[] dataSet = this.jamesClient.getAllusers();		
        Object newItemId = null;
        Item row = null;

        usersTable.removeAllItems();

        for (String user : dataSet) {
            newItemId = usersTable.addItem();
            row = usersTable.getItem(newItemId);
            row.getItemProperty("Users").setValue(user);
        }
        
        usersTable.addItemClickListener(new ItemClickEvent.ItemClickListener() {
            @Override
            public void itemClick(ItemClickEvent event) {
                String selectedUser = (String) event.getItem().getItemProperty("Users").getValue();
                selectUser(selectedUser);
            }
        });

        usersTable.refreshRowCache();
        totalUsers.setValue("Total User: " + dataSet.length);
    }

    /**
     * Select a user in the main table and update dependent components
     */
    public void selectUser(String selectedUser) {
        Notification.show("Selected user: " + selectedUser);

        editUserFormLayout.setEnabled(true);
        newUserPasswordText.setValue("");
        retypeNewUserPasswordText.setValue("");
        selectedUserText.setValue(selectedUser);
        selectedUserText.setEnabled(false);

        userQuota.setUser(selectedUser);
        userOperations.setUser(selectedUser);
        mailboxOperations.setUser(selectedUser);
        updateMailboxTable(selectedUser);
    }

    private void updateMailboxTable(String user) {

        String[][] mailboxes = jamesClient.getUserMailboxes(user);		
        Object newItemId = null;
        Item row = null;

        mailboxesTable.removeAllItems();
        for (String[] mailbox : mailboxes) {
            newItemId = mailboxesTable.addItem();
            row = mailboxesTable.getItem(newItemId);
            row.getItemProperty("Id").setValue(mailbox[0]);
            row.getItemProperty("Mailbox").setValue(mailbox[1]);
        }
        
        mailboxesTable.refreshRowCache();
    }
    
    /**
     * Utility method  that show a window confirmation using Vaadin "confirm window" component
     * @param message The message to show in the confirm window
     * @param itemToRemove the User to delete
     */
    private void showConfirmDeletion(String message, final String itemToRemove, final Client jamesClient) {	

        ConfirmDialog.show(this.getUI(), "Please Confirm:", message, "Yes","No", new ConfirmDialog.Listener() {

            private static final long serialVersionUID = 1L;

            public void onClose(ConfirmDialog dialog) {

                if (dialog.isConfirmed()) {		                	
                   jamesClient.deleteUser(itemToRemove);
                   Notification.show("Operation Executed Successfully !", Type.HUMANIZED_MESSAGE);
                   updateUsersTable(jamesClient.getAllusers());		                	
                }
            }
        });
    }
	
    /**
     * Show a window confirmation using Vaadin "confirm window" component to ask confirmation for change password
     * @param message The message to show in the confirm window
     * @param userToEdit the User to change password
     * @param newPassword The new user password
     * @param jamesClient The client to connect with James
     */
    private void showConfirmEdit(String message, final String userToEdit,final String newPassword, final Client jamesClient) {	
        ConfirmDialog.show(this.getUI(), "Please Confirm:", message, "Yes","No", new ConfirmDialog.Listener() {
            private static final long serialVersionUID = 1L;
            public void onClose(ConfirmDialog dialog) {
                if (dialog.isConfirmed()) {		                	
                   jamesClient.changeUserPassword(userToEdit, newPassword);
                   Notification.show("Operation Executed Successfully !", Type.HUMANIZED_MESSAGE);    	
                }
            }
        });
    }
    
    
    /**
     * Show a window confirmation using Vaadin "confirm window" component to ask confirmation for change password
     * @param message The message to show in the confirm window
     * @param userToEdit the User to change password
     * @param newPassword The new user password
     * @param jamesClient The client to connect with James
     */
    private void showConfirmReindex(String message, final String user, final Client jamesClient) {	
        ConfirmDialog.show(this.getUI(), "Please Confirm:", message, "Yes", "No", new ConfirmDialog.Listener() {
            private static final long serialVersionUID = 1L;
            public void onClose(ConfirmDialog dialog) {
                if (dialog.isConfirmed()) {		                	
                   jamesClient.reindexUserMailboxes(user);
                   Notification.show("Operation Executed Successfully!", Type.HUMANIZED_MESSAGE);    	
                }
            }
        });
    }
}
