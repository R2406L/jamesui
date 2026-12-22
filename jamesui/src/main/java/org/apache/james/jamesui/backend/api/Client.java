/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package org.apache.james.jamesui.backend.api;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.james.jamesui.backend.configuration.bean.JamesuiConfiguration;
import org.apache.james.jamesui.backend.configuration.bean.RecipientRewriteMappings;
import org.apache.james.jamesui.backend.configuration.bean.RewriteMapping;
import org.json.JSONObject;
import org.json.JSONArray;
import org.json.JSONException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 *
 * @author r2406
 */
public class Client {
    
    private JamesuiConfiguration jamesuiConfiguration;
    private final static Logger LOG = LoggerFactory.getLogger(Client.class);
    
    /**
    * Constructor
    */

    public Client() {
    }
    
    public void setConfiguration(JamesuiConfiguration jamesuiConfiguration) {
        this.jamesuiConfiguration = jamesuiConfiguration;
    }
    
    private static class Response {
        public final int code;
        public final String text;
        
        public Response(int code, String text) {
            this.code = code;
            this.text = text;
        }
    }
    
    private Response Send(String method, String path, String body) {
        return Send(method, path, body, null);
    }

    private Response Send(String method, String path, String body, Map<String, String> headers) {
        URI url;
       
        try {
            url = new URI(jamesuiConfiguration.getJamesApiUrl() + "/" + path);
        } catch (URISyntaxException e) {
            LOG.error(e.toString());
            return new Response(500, "{}");
        }
        HttpRequest.Builder builder = HttpRequest.newBuilder()
            .uri(url)
            .header("X-Applet", "java")
            .header("Content-Type", "application/json");

        if (headers != null) {
            for (Map.Entry<String, String> header : headers.entrySet()) {
                builder.header(header.getKey(), header.getValue());
            }
        }

        HttpRequest request = builder.method(method, BodyPublishers.ofString(body)).build();
        
        HttpResponse<String> response;
        try {
            HttpClient client = HttpClient.newHttpClient();
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch(IOException e) {
            LOG.error(e.toString());
            return new Response(500, "{}");
        } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.error(e.toString());
            return new Response(500, "{}");
        }

        if (response.statusCode() >= 400) {
            LOG.error("Apache James response error " + response.statusCode() + ": " + response.body());
        }
        
        LOG.debug("Server response: " + response.body());
        return new Response(response.statusCode(), response.body());
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20");
        } catch (Exception e) {
            return value;
        }
    }

    private static boolean isSuccess(int code) {
        return code >= 200 && code < 300;
    }

    private static String extractTaskId(Response response) {
        if (!isSuccess(response.code)) {
            return null;
        }
        try {
            return new JSONObject(response.text).optString("taskId", null);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return null;
        }
    }

    public boolean isConnectionValid() {
        Response source = Send("GET", "healthcheck", "");
        return source.code == 200 || source.code == 503;
    }
    
    public JSONObject getHealthCheck() {
        Response source = Send("GET", "healthcheck", "");
        JSONObject health = new JSONObject();

        try {
            health = new JSONObject(source.text);
        } catch(JSONException e) {
            LOG.error(e.toString());
        }
        
        return health;
    }
    
    // Domains
    public String[] getDomains() {
        Response source = Send("GET", "domains", "");
        try {
            JSONArray domains = new JSONArray(source.text);
            String[] domainList = new String[domains.length()];
            for (int i = 0; i < domains.length(); i++) {
                domainList[i] = domains.getString(i);
            }
            return domainList;
        } catch(JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }
    
    public boolean addDomain(String newDomain){
        Response source = Send("PUT", "domains/" + encode(newDomain), "");
        return source.code == 204;
    }
    
    public boolean removeDomain(String domainToRemove){
        Response source = Send("DELETE", "domains/" + encode(domainToRemove), "");
        return source.code == 204;
    }
    
    public boolean containsDomain(String domain){
        Response source = Send("GET", "domains/" + encode(domain), "");
        return source.code == 204;
    }
    
    // Users and mailboxes
    public String[] getAllusers() {
        Response source = Send("GET", "users", "");
        try {
            JSONArray users = new JSONArray(source.text);
            String[] userList = new String[users.length()];
            for (int i = 0; i < users.length(); i++) {
                userList[i] = users.getJSONObject(i).getString("username");
            }
            return userList;
        } catch(JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }

    public String[] getUsersHasNoMailboxes() {
        return getAllusers("users?hasNoMailboxes");
    }

    public String[] getUsersHasNotAllSystemMailboxes() {
        return getAllusers("users?hasNotAllSystemMailboxes");
    }

    private String[] getAllusers(String path) {
        Response source = Send("GET", path, "");
        try {
            JSONArray users = new JSONArray(source.text);
            String[] userList = new String[users.length()];
            for (int i = 0; i < users.length(); i++) {
                userList[i] = users.getJSONObject(i).getString("username");
            }
            return userList;
        } catch(JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }
    
    public boolean addUser(String newUser, String userPassword) {
        JSONObject password = new JSONObject();
        try {
            password.put("password", userPassword);
        } catch(JSONException e) {
            LOG.error(e.toString());
            return false;
        }
        Response source = Send("PUT", "users/" + encode(newUser), password.toString());
        return source.code == 204;
    }
            
    public boolean deleteUser(String userToDelete) {
        Response source = Send("DELETE", "users/" + encode(userToDelete), "");
        return source.code == 204;
    }
    
    public boolean verifyExistUser(String userToCheck) {
        Response source = Send("HEAD", "users/" + encode(userToCheck), "");
        return source.code == 200;
    }
    
    public boolean changeUserPassword(String user, String newPassword) {
        JSONObject password = new JSONObject();
        try {
            password.put("password", newPassword);
        } catch(JSONException e) {
            LOG.error(e.toString());
            return false;
        }
        Response source = Send("PUT", "users/" + encode(user) + "?force", password.toString());
        return source.code == 204;
    }
    
    public String[][] getUserMailboxes(String user) {
        Response source = Send("GET", "users/" + encode(user) + "/mailboxes", "");
        try {
            JSONArray result = new JSONArray(source.text);
            String[][] mailboxes = new String[result.length()][2];
            for (int i = 0; i < result.length(); i++) {
                mailboxes[i][0] = result.getJSONObject(i).optString("mailboxId", "");
                mailboxes[i][1] = result.getJSONObject(i).optString("mailboxName", "");
            }
            return mailboxes;
        } catch(JSONException e) {
            LOG.error(e.toString());
            return new String[0][0];
        }
    }
    
    public boolean reindexUserMailboxes(String user) {
        Response source = Send("POST", "users/" + encode(user) + "/mailboxes?task=reIndex&messagesPerSecond=100&mode=fixOutdated", "");
        return source.code == 201;
    }

    public String reindexUserMailboxesTask(String user) {
        return reindexUserMailboxesTask(user, 50, "rebuildAll");
    }

    public String reindexUserMailboxesTask(String user, int messagesPerSecond, String mode) {
        Response source = Send("POST", "users/" + encode(user) + "/mailboxes?task=reIndex&messagesPerSecond=" + messagesPerSecond + "&mode=" + encode(mode), "");
        return extractTaskId(source);
    }
    
    public boolean setUserQuota(String user, int size, int count){
        JSONObject quota = new JSONObject();
        try {
            quota.put("count", count);
            quota.put("size", size);
        } catch(JSONException e) {
            LOG.error(e.toString());
            return false;
        }
        Response resp = Send("PUT", "quota/users/" + encode(user), quota.toString());
        return resp.code == 204;
    }
    
    public int[][] getUserQuota(String user) {
        Response source = Send("GET", "quota/users/" + encode(user), "");
        int[][] response = new int[2][3];
        try {
            JSONObject quotas = new JSONObject(source.text);
            JSONObject userQuota = quotas.getJSONObject("user");
            response[0][0] = userQuota.optInt("size", 0);
            response[1][0] = userQuota.optInt("count", 0);
            
            JSONObject userOccQuota = quotas.optJSONObject("occupation");
            if (userOccQuota != null) {
                response[0][1] = userOccQuota.optInt("size", 0);
                response[1][1] = userOccQuota.optInt("count", 0);
                
                JSONObject ratio = userOccQuota.optJSONObject("ratio");
                if (ratio != null) {
                    response[0][2] = (int) (ratio.optDouble("size", 0) * 100);
                    response[1][2] = (int) (ratio.optDouble("count", 0) * 100);
                }
            }
        } catch(JSONException e) {
            LOG.error(e.toString());
        }
        return response;
    }
    
    // Extension methods
    public List<RecipientRewriteMappings> listMappings() {
        List<RecipientRewriteMappings> mappings = new ArrayList<RecipientRewriteMappings>();
        Response source = Send("GET", "mappings", "");
        try {
            JSONObject result = new JSONObject(source.text);
            Iterator<String> keys = result.keys();
            
            while(keys.hasNext()) {
                String key = keys.next();
                Set<RewriteMapping> recipients = new HashSet<>();
                JSONArray recipientSources = result.getJSONArray(key);
                for (int i = 0; i < recipientSources.length(); i++) {
                    String map = recipientSources.getJSONObject(i).getString("mapping");
                    String type = recipientSources.getJSONObject(i).getString("type");
                    RewriteMapping target = new RewriteMapping(type, map);
                    recipients.add(target);
                }
                RecipientRewriteMappings mapping = new RecipientRewriteMappings(key, recipients);
                mappings.add(mapping);
            }
            return mappings;
        } catch(JSONException e) {
            LOG.error(e.toString());
            return mappings;
        }
    }
    
    public Collection<String> getUserDomainMappings(String user, String domain) throws Exception {
        Response source = Send("GET", "domainMappings/" + encode(domain), "");
        List<String> mappingList = new ArrayList<>();
        try {
            JSONArray domainMappings = new JSONArray(source.text);
            for (int i = 0; i < domainMappings.length(); i++) {
                mappingList.add(domainMappings.getString(i));
            }
        } catch(JSONException e) {
            LOG.error(e.toString());
        }
        return mappingList;
    }
    
    public boolean addAddressMapping(String user, String domain, String address) throws Exception {
        Response source = Send("POST", "mappings/address/" + encode(user + "@" + domain) + "/targets/" + encode(address), "");
        return source.code == 204;
    }

    public boolean removeAddressMapping(String user, String address) throws Exception {
        Response source = Send("DELETE", "mappings/address/" + encode(user) + "/targets/" + encode(address), "");
        return source.code == 204;
    }
    
    public boolean addRegexMapping(String user, String domain, String aregexp) throws Exception {
        Response source = Send("POST", "mappings/regex/" + encode(user + "@" + domain) + "/targets/" + encode(aregexp), "");
        return source.code == 204;
    }
    
    public boolean removeRegexMapping(String user, String regex) throws Exception {
        Response source = Send("DELETE", "mappings/regex/" + encode(user) + "/targets/" + encode(regex), "");
        return source.code == 204;
    }
    
   public boolean addDomainMapping(String sourcedomain, String targetDomain) throws Exception {
       Response source = Send("PUT", "domainMappings/" + encode(sourcedomain), targetDomain);
       return source.code == 204;
   }
   
   public boolean removeDomainMapping(String domain, String targetDomain) throws Exception {
        Response source = Send("DELETE", "domainMappings/" + encode(domain), targetDomain);
        return source.code == 204;
   }

   public Map<String, String[]> getDomainMappings() {
        Response source = Send("GET", "domainMappings", "");
        Map<String, String[]> result = new LinkedHashMap<>();
        try {
            JSONObject mappings = new JSONObject(source.text);
            Iterator<String> keys = mappings.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONArray targets = mappings.getJSONArray(key);
                String[] values = new String[targets.length()];
                for (int i = 0; i < targets.length(); i++) {
                    values[i] = targets.getString(i);
                }
                result.put(key, values);
            }
        } catch (JSONException e) {
            LOG.error(e.toString());
        }
        return result;
    }

    // Health check details
    public JSONObject getHealthCheckSingleComponent(String componentName) {
        Response source = Send("GET", "healthcheck/checks/" + encode(componentName), "");
        JSONObject result = new JSONObject();
        try {
            result = new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
        }
        return result;
    }

    public String[] listHealthChecks() {
        Response source = Send("GET", "healthcheck/checks", "");
        try {
            JSONArray checks = new JSONArray(source.text);
            String[] names = new String[checks.length()];
            for (int i = 0; i < checks.length(); i++) {
                names[i] = checks.getJSONObject(i).optString("componentName", "");
            }
            return names;
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }

    // Domain aliases
    public String[] getDomainAliases(String destinationDomain) {
        Response source = Send("GET", "domains/" + encode(destinationDomain) + "/aliases", "");
        try {
            JSONArray aliases = new JSONArray(source.text);
            String[] result = new String[aliases.length()];
            for (int i = 0; i < aliases.length(); i++) {
                result[i] = aliases.getJSONObject(i).optString("source", "");
            }
            return result;
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }

    public boolean addDomainAlias(String destinationDomain, String sourceDomain) {
        Response source = Send("PUT", "domains/" + encode(destinationDomain) + "/aliases/" + encode(sourceDomain), "");
        return source.code == 204;
    }

    public boolean removeDomainAlias(String destinationDomain, String sourceDomain) {
        Response source = Send("DELETE", "domains/" + encode(destinationDomain) + "/aliases/" + encode(sourceDomain), "");
        return source.code == 204;
    }

    public String deleteDomainDataTask(String domain) {
        Response source = Send("POST", "domains/" + encode(domain) + "?action=deleteData", "");
        return extractTaskId(source);
    }

    // User extensions
    public String[] getAllowedFromHeaders(String user) {
        Response source = Send("GET", "users/" + encode(user) + "/allowedFromHeaders", "");
        try {
            JSONArray headers = new JSONArray(source.text);
            String[] result = new String[headers.length()];
            for (int i = 0; i < headers.length(); i++) {
                result[i] = headers.getString(i);
            }
            return result;
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }

    public boolean addAuthorizedUser(String baseUser, String delegatedUser) {
        Response source = Send("PUT", "users/" + encode(baseUser) + "/authorizedUsers/" + encode(delegatedUser), "");
        return source.code == 200;
    }

    public boolean removeAuthorizedUser(String baseUser, String delegatedUser) {
        Response source = Send("DELETE", "users/" + encode(baseUser) + "/authorizedUsers/" + encode(delegatedUser), "");
        return source.code == 200;
    }

    public String[] getAuthorizedUsers(String baseUser) {
        Response source = Send("GET", "users/" + encode(baseUser) + "/authorizedUsers", "");
        try {
            JSONArray users = new JSONArray(source.text);
            String[] result = new String[users.length()];
            for (int i = 0; i < users.length(); i++) {
                result[i] = users.getString(i);
            }
            return result;
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }

    public boolean removeAllAuthorizedUsers(String baseUser) {
        Response source = Send("DELETE", "users/" + encode(baseUser) + "/authorizedUsers", "");
        return source.code == 200;
    }

    public String renameUserTask(String oldUser, String newUser) {
        return renameUserTask(oldUser, newUser, null, false);
    }

    public String renameUserTask(String oldUser, String newUser, String fromStep, boolean force) {
        String path = "users/" + encode(oldUser) + "/rename/" + encode(newUser) + "?action=rename";
        if (fromStep != null && !fromStep.isEmpty()) {
            path += "&fromStep=" + encode(fromStep);
        }
        if (force) {
            path += "&force";
        }
        Response source = Send("POST", path, "");
        return extractTaskId(source);
    }

    public String deleteUserDataTask(String user) {
        return deleteUserDataTask(user, null);
    }

    public String deleteUserDataTask(String user, String fromStep) {
        String path = "users/" + encode(user) + "?action=deleteData";
        if (fromStep != null && !fromStep.isEmpty()) {
            path += "&fromStep=" + encode(fromStep);
        }
        Response source = Send("POST", path, "");
        return extractTaskId(source);
    }

    public JSONArray getUserIdentities(String user) {
        Response source = Send("GET", "users/" + encode(user) + "/identities", "");
        try {
            return new JSONArray(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONArray();
        }
    }

    public JSONObject getUserDefaultIdentity(String user) {
        Response source = Send("GET", "users/" + encode(user) + "/identities?default=true", "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    public boolean createUserIdentity(String user, JSONObject identity) {
        Response source = Send("POST", "users/" + encode(user) + "/identities", identity.toString());
        return source.code == 201;
    }

    public boolean updateUserIdentity(String user, String identityId, JSONObject identity) {
        Response source = Send("PUT", "users/" + encode(user) + "/identities/" + encode(identityId), identity.toString());
        return source.code == 204;
    }

    // Mailboxes
    public boolean createMailbox(String user, String mailboxName, boolean force) {
        String path = "users/" + encode(user) + "/mailboxes/" + encode(mailboxName);
        if (force) {
            path += "?force";
        }
        Response source = Send("PUT", path, "");
        return source.code == 204;
    }

    public boolean deleteMailbox(String user, String mailboxName, boolean force) {
        String path = "users/" + encode(user) + "/mailboxes/" + encode(mailboxName);
        if (force) {
            path += "?force";
        }
        Response source = Send("DELETE", path, "");
        return source.code == 204;
    }

    public boolean containsMailbox(String user, String mailboxName) {
        Response source = Send("GET", "users/" + encode(user) + "/mailboxes/" + encode(mailboxName), "");
        return source.code == 204;
    }

    public boolean deleteUserMailboxes(String user, boolean force) {
        String path = "users/" + encode(user) + "/mailboxes";
        if (force) {
            path += "?force";
        }
        Response source = Send("DELETE", path, "");
        return source.code == 204;
    }

    public String exportUserMailboxesTask(String user) {
        Response source = Send("POST", "users/" + encode(user) + "/mailboxes?action=export", "");
        return extractTaskId(source);
    }

    public int getMailboxMessageCount(String user, String mailboxName) {
        Response source = Send("GET", "users/" + encode(user) + "/mailboxes/" + encode(mailboxName) + "/messageCount", "");
        return parseInt(source.text);
    }

    public int getMailboxUnseenMessageCount(String user, String mailboxName) {
        Response source = Send("GET", "users/" + encode(user) + "/mailboxes/" + encode(mailboxName) + "/unseenMessageCount", "");
        return parseInt(source.text);
    }

    public String clearMailboxContentTask(String user, String mailboxName) {
        Response source = Send("DELETE", "users/" + encode(user) + "/mailboxes/" + encode(mailboxName) + "/messages", "");
        return extractTaskId(source);
    }

    public String runFilteringRuleOnMailboxTask(String user, String mailboxName, JSONObject rule) {
        Response source = Send("POST", "users/" + encode(user) + "/mailboxes/" + encode(mailboxName) + "/messages?action=triage", rule.toString());
        return extractTaskId(source);
    }

    public String subscribeAllMailboxesTask(String user) {
        Response source = Send("POST", "users/" + encode(user) + "/mailboxes?task=subscribeAll", "");
        return extractTaskId(source);
    }

    public String recomputeUserFastViewProjectionTask(String user, int messagesPerSecond) {
        Response source = Send("POST", "users/" + encode(user) + "/mailboxes?task=recomputeFastViewProjectionItems&messagesPerSecond=" + messagesPerSecond, "");
        return extractTaskId(source);
    }

    public String reindexAllMailboxesTask() {
        return reindexAllMailboxesTask(null, null, null);
    }

    public String reindexAllMailboxesTask(Integer messagesPerSecond, String mode, String failedTaskId) {
        StringBuilder path = new StringBuilder("mailboxes?task=reIndex");
        if (messagesPerSecond != null) {
            path.append("&messagesPerSecond=").append(messagesPerSecond);
        }
        if (mode != null && !mode.isEmpty()) {
            path.append("&mode=").append(encode(mode));
        }
        if (failedTaskId != null && !failedTaskId.isEmpty()) {
            path.append("&reIndexFailedMessagesOf=").append(encode(failedTaskId));
        }
        Response source = Send("POST", path.toString(), "");
        return extractTaskId(source);
    }

    public String reindexMailboxTask(String mailboxId, Integer messagesPerSecond, String mode) {
        StringBuilder path = new StringBuilder("mailboxes/" + encode(mailboxId) + "?task=reIndex");
        if (messagesPerSecond != null) {
            path.append("&messagesPerSecond=").append(messagesPerSecond);
        }
        if (mode != null && !mode.isEmpty()) {
            path.append("&mode=").append(encode(mode));
        }
        Response source = Send("POST", path.toString(), "");
        return extractTaskId(source);
    }

    public String reindexSingleMailTask(String mailboxId, long uid) {
        Response source = Send("POST", "mailboxes/" + encode(mailboxId) + "/uid/" + uid + "?task=reIndex", "");
        return extractTaskId(source);
    }

    public String reindexMessageTask(String messageId) {
        Response source = Send("POST", "messages/" + encode(messageId) + "?task=reIndex", "");
        return extractTaskId(source);
    }

    public String solveMailboxInconsistenciesTask() {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("I-KNOW-WHAT-I-M-DOING", "ALL-SERVICES-ARE-OFFLINE");
        Response source = Send("POST", "mailboxes?task=SolveInconsistencies", "", headers);
        return extractTaskId(source);
    }

    public String solveMessageDeletedInconsistenciesTask() {
        Response source = Send("POST", "messages?task=SolveMessageDeletedInconsistencies", "");
        return extractTaskId(source);
    }

    public String solveMessageRecentInconsistenciesTask() {
        Response source = Send("POST", "messages?task=SolveMessageRecentInconsistencies", "");
        return extractTaskId(source);
    }

    public String recomputeMailboxCountersTask(boolean trustMessageProjection) {
        Response source = Send("POST", "mailboxes?task=RecomputeMailboxCounters&trustMessageProjection=" + trustMessageProjection, "");
        return extractTaskId(source);
    }

    public String recomputeFastViewProjectionItemsTask(int messagesPerSecond) {
        Response source = Send("POST", "mailboxes?task=recomputeFastViewProjectionItems&messagesPerSecond=" + messagesPerSecond, "");
        return extractTaskId(source);
    }

    public String populateEmailQueryViewTask(int messagesPerSecond) {
        Response source = Send("POST", "mailboxes?task=populateEmailQueryView&messagesPerSecond=" + messagesPerSecond, "");
        return extractTaskId(source);
    }

    public String createMissingParentsTask() {
        Response source = Send("POST", "mailboxes?task=createMissingParents", "");
        return extractTaskId(source);
    }

    public String populateFilteringProjectionTask() {
        Response source = Send("POST", "mailboxes?task=populateFilteringProjection", "");
        return extractTaskId(source);
    }

    public String solveMessageInconsistenciesTask(Integer messagesPerSecond, String mode) {
        StringBuilder path = new StringBuilder("messages?task=SolveInconsistencies");
        if (messagesPerSecond != null) {
            path.append("&messagesPerSecond=").append(messagesPerSecond);
        }
        if (mode != null && !mode.isEmpty()) {
            path.append("&mode=").append(encode(mode));
        }
        Response source = Send("POST", path.toString(), "");
        return extractTaskId(source);
    }

    private static int parseInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private static JSONObject quotaJson(Integer count, Integer size) {
        JSONObject quota = new JSONObject();
        try {
            quota.put("count", count == null ? JSONObject.NULL : count);
            quota.put("size", size == null ? JSONObject.NULL : size);
        } catch (JSONException e) {
            LOG.error(e.toString());
        }
        return quota;
    }

    // User quotas
    public boolean setUserQuotaNullable(String user, Integer count, Integer size) {
        Response resp = Send("PUT", "quota/users/" + encode(user), quotaJson(count, size).toString());
        return resp.code == 204;
    }

    public Integer getUserQuotaCount(String user) {
        Response source = Send("GET", "quota/users/" + encode(user) + "/count", "");
        return source.code == 200 ? parseInt(source.text) : null;
    }

    public boolean setUserQuotaCount(String user, int count) {
        Response source = Send("PUT", "quota/users/" + encode(user) + "/count", String.valueOf(count));
        return source.code == 204;
    }

    public boolean deleteUserQuotaCount(String user) {
        Response source = Send("DELETE", "quota/users/" + encode(user) + "/count", "");
        return source.code == 204;
    }

    public Integer getUserQuotaSize(String user) {
        Response source = Send("GET", "quota/users/" + encode(user) + "/size", "");
        return source.code == 200 ? parseInt(source.text) : null;
    }

    public boolean setUserQuotaSize(String user, int size) {
        Response source = Send("PUT", "quota/users/" + encode(user) + "/size", String.valueOf(size));
        return source.code == 204;
    }

    public boolean deleteUserQuotaSize(String user) {
        Response source = Send("DELETE", "quota/users/" + encode(user) + "/size", "");
        return source.code == 204;
    }

    public JSONArray searchUserByQuotaRatio(String minOccupationRatio, String maxOccupationRatio, Integer limit, Integer offset, String domain) {
        StringBuilder path = new StringBuilder("quota/users");
        boolean hasQuery = false;
        if (minOccupationRatio != null && !minOccupationRatio.isEmpty()) {
            path.append(hasQuery ? "&" : "?").append("minOccupationRatio=").append(encode(minOccupationRatio));
            hasQuery = true;
        }
        if (maxOccupationRatio != null && !maxOccupationRatio.isEmpty()) {
            path.append(hasQuery ? "&" : "?").append("maxOccupationRatio=").append(encode(maxOccupationRatio));
            hasQuery = true;
        }
        if (limit != null) {
            path.append(hasQuery ? "&" : "?").append("limit=").append(limit);
            hasQuery = true;
        }
        if (offset != null) {
            path.append(hasQuery ? "&" : "?").append("offset=").append(offset);
            hasQuery = true;
        }
        if (domain != null && !domain.isEmpty()) {
            path.append(hasQuery ? "&" : "?").append("domain=").append(encode(domain));
            hasQuery = true;
        }
        Response source = Send("GET", path.toString(), "");
        try {
            return new JSONArray(source.text);
        } catch (JSONException e) {
            LOG.error("Cannot parse quota users response: " + source.text, e);
            return new JSONArray();
        }
    }

    public String recomputeCurrentQuotasTask(String usersPerSecond, String[] quotaComponents) {
        StringBuilder path = new StringBuilder("quota/users?task=RecomputeCurrentQuotas");
        if (usersPerSecond != null && !usersPerSecond.isEmpty()) {
            path.append("&usersPerSecond=").append(encode(usersPerSecond));
        }
        if (quotaComponents != null) {
            for (String component : quotaComponents) {
                path.append("&quotaComponent=").append(encode(component));
            }
        }
        Response source = Send("POST", path.toString(), "");
        return extractTaskId(source);
    }

    // Domain quotas
    public JSONObject getDomainQuotaJson(String domain) {
        Response source = Send("GET", "quota/domains/" + encode(domain), "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    public int[][] getDomainQuota(String domain) {
        Response source = Send("GET", "quota/domains/" + encode(domain), "");
        int[][] response = new int[2][3];
        try {
            JSONObject quotas = new JSONObject(source.text);
            JSONObject domainQuota = quotas.optJSONObject("domain");
            if (domainQuota != null) {
                response[0][0] = domainQuota.optInt("size", 0);
                response[1][0] = domainQuota.optInt("count", 0);
            }

            JSONObject computed = quotas.optJSONObject("computed");
            if (computed != null) {
                response[0][1] = computed.optInt("size", 0);
                response[1][1] = computed.optInt("count", 0);
            }

            JSONObject globalQuota = quotas.optJSONObject("global");
            if (globalQuota != null) {
                int globalSize = globalQuota.optInt("size", 0);
                int globalCount = globalQuota.optInt("count", 0);
                int computedSize = response[0][1];
                int computedCount = response[1][1];
                response[0][2] = globalSize > 0 ? (int) (computedSize * 100.0 / globalSize) : 0;
                response[1][2] = globalCount > 0 ? (int) (computedCount * 100.0 / globalCount) : 0;
            }
        } catch (JSONException e) {
            LOG.error(e.toString());
        }
        return response;
    }

    public boolean setDomainQuota(String domain, Integer count, Integer size) {
        Response source = Send("PUT", "quota/domains/" + encode(domain), quotaJson(count, size).toString());
        return source.code == 204;
    }

    public Integer getDomainQuotaCount(String domain) {
        Response source = Send("GET", "quota/domains/" + encode(domain) + "/count", "");
        return source.code == 200 ? parseInt(source.text) : null;
    }

    public boolean setDomainQuotaCount(String domain, int count) {
        Response source = Send("PUT", "quota/domains/" + encode(domain) + "/count", String.valueOf(count));
        return source.code == 204;
    }

    public boolean deleteDomainQuotaCount(String domain) {
        Response source = Send("DELETE", "quota/domains/" + encode(domain) + "/count", "");
        return source.code == 204;
    }

    public Integer getDomainQuotaSize(String domain) {
        Response source = Send("GET", "quota/domains/" + encode(domain) + "/size", "");
        return source.code == 200 ? parseInt(source.text) : null;
    }

    public boolean setDomainQuotaSize(String domain, int size) {
        Response source = Send("PUT", "quota/domains/" + encode(domain) + "/size", String.valueOf(size));
        return source.code == 204;
    }

    public boolean deleteDomainQuotaSize(String domain) {
        Response source = Send("DELETE", "quota/domains/" + encode(domain) + "/size", "");
        return source.code == 204;
    }

    // Global quotas
    public JSONObject getGlobalQuota() {
        Response source = Send("GET", "quota", "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    public boolean setGlobalQuota(Integer count, Integer size) {
        Response source = Send("PUT", "quota", quotaJson(count, size).toString());
        return source.code == 204;
    }

    public Integer getGlobalQuotaCount() {
        Response source = Send("GET", "quota/count", "");
        return source.code == 200 ? parseInt(source.text) : null;
    }

    public boolean setGlobalQuotaCount(int count) {
        Response source = Send("PUT", "quota/count", String.valueOf(count));
        return source.code == 204;
    }

    public boolean deleteGlobalQuotaCount() {
        Response source = Send("DELETE", "quota/count", "");
        return source.code == 204;
    }

    public Integer getGlobalQuotaSize() {
        Response source = Send("GET", "quota/size", "");
        return source.code == 200 ? parseInt(source.text) : null;
    }

    public boolean setGlobalQuotaSize(int size) {
        Response source = Send("PUT", "quota/size", String.valueOf(size));
        return source.code == 204;
    }

    public boolean deleteGlobalQuotaSize() {
        Response source = Send("DELETE", "quota/size", "");
        return source.code == 204;
    }

    // DropLists
    public String[] getDropList(String scope, String owner, String deniedEntityType) {
        String path = dropListPath(scope, owner);
        if (deniedEntityType != null && !deniedEntityType.isEmpty()) {
            path += "?deniedEntityType=" + encode(deniedEntityType);
        }
        Response source = Send("GET", path, "");
        try {
            JSONArray entities = new JSONArray(source.text);
            String[] result = new String[entities.length()];
            for (int i = 0; i < entities.length(); i++) {
                result[i] = entities.getString(i);
            }
            return result;
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }

    public boolean containsDeniedEntity(String scope, String owner, String entity) {
        Response source = Send("HEAD", dropListPath(scope, owner) + "/" + encode(entity), "");
        return source.code == 200;
    }

    public boolean addDeniedEntity(String scope, String owner, String entity) {
        Response source = Send("PUT", dropListPath(scope, owner) + "/" + encode(entity), "");
        return source.code == 204;
    }

    public boolean removeDeniedEntity(String scope, String owner, String entity) {
        Response source = Send("DELETE", dropListPath(scope, owner) + "/" + encode(entity), "");
        return source.code == 204;
    }

    private static String dropListPath(String scope, String owner) {
        if (owner == null || owner.isEmpty()) {
            return "droplist/" + encode(scope);
        }
        return "droplist/" + encode(scope) + "/" + encode(owner);
    }

    // Cassandra
    public int getCassandraVersion() {
        Response source = Send("GET", "cassandra/version", "");
        try {
            return new JSONObject(source.text).optInt("version", 0);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return 0;
        }
    }

    public int getCassandraLatestVersion() {
        Response source = Send("GET", "cassandra/version/latest", "");
        try {
            return new JSONObject(source.text).optInt("version", 0);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return 0;
        }
    }

    public String upgradeCassandraVersionTask(int version) {
        Response source = Send("POST", "cassandra/version/upgrade", String.valueOf(version));
        return extractTaskId(source);
    }

    public String upgradeCassandraLatestVersionTask() {
        Response source = Send("POST", "cassandra/version/upgrade/latest", "");
        return extractTaskId(source);
    }

    public String mergeMailboxesTask(String mergeOrigin, String mergeDestination) {
        JSONObject body = new JSONObject();
        try {
            body.put("mergeOrigin", mergeOrigin);
            body.put("mergeDestination", mergeDestination);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return null;
        }
        Response source = Send("POST", "cassandra/mailbox/merging", body.toString());
        return extractTaskId(source);
    }

    public String solveMappingsSourcesInconsistenciesTask() {
        Response source = Send("POST", "cassandra/mappings?action=SolveInconsistencies", "");
        return extractTaskId(source);
    }

    // Address groups
    public String[] listAddressGroups() {
        Response source = Send("GET", "address/groups", "");
        return parseStringArray(source.text);
    }

    public boolean deleteAllAddressGroups() {
        Response source = Send("DELETE", "address/groups", "");
        return source.code == 204;
    }

    public String[] listAddressGroupMembers(String group) {
        Response source = Send("GET", "address/groups/" + encode(group), "");
        return parseStringArray(source.text);
    }

    public boolean addAddressGroupMember(String group, String member) {
        Response source = Send("PUT", "address/groups/" + encode(group) + "/" + encode(member), "");
        return source.code == 204;
    }

    public boolean removeAddressGroupMember(String group, String member) {
        Response source = Send("DELETE", "address/groups/" + encode(group) + "/" + encode(member), "");
        return source.code == 204;
    }

    // Address forwards
    public String[] listAddressForwards() {
        Response source = Send("GET", "address/forwards", "");
        return parseStringArray(source.text);
    }

    public String[] listAddressForwardDestinations(String user) {
        Response source = Send("GET", "address/forwards/" + encode(user), "");
        try {
            JSONArray destinations = new JSONArray(source.text);
            String[] result = new String[destinations.length()];
            for (int i = 0; i < destinations.length(); i++) {
                result[i] = destinations.getJSONObject(i).optString("mailAddress", "");
            }
            return result;
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }

    public boolean addAddressForwardDestination(String user, String destination) {
        Response source = Send("PUT", "address/forwards/" + encode(user) + "/targets/" + encode(destination), "");
        return source.code == 204;
    }

    public boolean removeAddressForwardDestination(String user, String destination) {
        Response source = Send("DELETE", "address/forwards/" + encode(user) + "/targets/" + encode(destination), "");
        return source.code == 204;
    }

    // Address aliases
    public String[] listAddressAliases() {
        Response source = Send("GET", "address/aliases", "");
        return parseStringArray(source.text);
    }

    public String[] listUserAliasSources(String user) {
        Response source = Send("GET", "address/aliases/" + encode(user), "");
        try {
            JSONArray sources = new JSONArray(source.text);
            String[] result = new String[sources.length()];
            for (int i = 0; i < sources.length(); i++) {
                result[i] = sources.getJSONObject(i).optString("source", "");
            }
            return result;
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }

    public boolean addUserAliasSource(String user, String alias) {
        Response source = Send("PUT", "address/aliases/" + encode(user) + "/sources/" + encode(alias), "");
        return source.code == 204;
    }

    public boolean removeUserAliasSource(String user, String alias) {
        Response source = Send("DELETE", "address/aliases/" + encode(user) + "/sources/" + encode(alias), "");
        return source.code == 204;
    }

    // User mappings
    public JSONArray getUserMappings(String userAddress) {
        Response source = Send("GET", "mappings/user/" + encode(userAddress), "");
        try {
            return new JSONArray(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONArray();
        }
    }

    public String[] listMappingSources(String userAddress, String type) {
        Response source = Send("GET", "mappings/sources/" + encode(userAddress) + "?type=" + encode(type), "");
        return parseStringArray(source.text);
    }

    public boolean deleteMappingSources(String userAddress, String type) {
        Response source = Send("DELETE", "mappings/sources/" + encode(userAddress) + "?type=" + encode(type), "");
        return source.code == 204;
    }

    private static String[] parseStringArray(String text) {
        try {
            JSONArray array = new JSONArray(text);
            String[] result = new String[array.length()];
            for (int i = 0; i < array.length(); i++) {
                result[i] = array.getString(i);
            }
            return result;
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new String[0];
        }
    }

    // Mail repositories
    public boolean createMailRepository(String encodedPath, String protocol) {
        String path = "mailRepositories/" + encodedPath;
        if (protocol != null && !protocol.isEmpty()) {
            path += "?protocol=" + encode(protocol);
        }
        Response source = Send("PUT", path, "");
        return source.code == 204;
    }

    public JSONArray listMailRepositories() {
        Response source = Send("GET", "mailRepositories", "");
        try {
            return new JSONArray(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONArray();
        }
    }

    public JSONObject getMailRepository(String encodedPath) {
        Response source = Send("GET", "mailRepositories/" + encodedPath, "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    public String[] listMailRepositoryMails(String encodedPath) {
        Response source = Send("GET", "mailRepositories/" + encodedPath + "/mails", "");
        return parseStringArray(source.text);
    }

    public JSONObject getMailRepositoryMail(String encodedPath, String mailKey) {
        Response source = Send("GET", "mailRepositories/" + encodedPath + "/mails/" + encode(mailKey), "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    public boolean removeMailFromRepository(String encodedPath, String mailKey) {
        Response source = Send("DELETE", "mailRepositories/" + encodedPath + "/mails/" + encode(mailKey), "");
        return source.code == 204;
    }

    public String clearMailRepositoryTask(String encodedPath) {
        Response source = Send("DELETE", "mailRepositories/" + encodedPath + "/mails", "");
        return extractTaskId(source);
    }

    public String reprocessMailRepositoryTask(String encodedPath, String queue, String processor, Boolean consume, Integer limit, Integer maxRetries) {
        return reprocessMailRepositoryTask(encodedPath, null, queue, processor, consume, limit, maxRetries);
    }

    public String reprocessMailRepositoryTask(String encodedPath, String mailKey, String queue, String processor, Boolean consume, Integer limit, Integer maxRetries) {
        StringBuilder path = new StringBuilder("mailRepositories/" + encodedPath + "/mails");
        if (mailKey != null) {
            path.append("/").append(encode(mailKey));
        }
        path.append("?action=reprocess");
        if (queue != null && !queue.isEmpty()) {
            path.append("&queue=").append(encode(queue));
        }
        if (processor != null && !processor.isEmpty()) {
            path.append("&processor=").append(encode(processor));
        }
        if (consume != null) {
            path.append("&consume=").append(consume);
        }
        if (limit != null) {
            path.append("&limit=").append(limit);
        }
        if (maxRetries != null) {
            path.append("&maxRetries=").append(maxRetries);
        }
        Response source = Send("PATCH", path.toString(), "");
        return extractTaskId(source);
    }

    // Mail queues
    public String[] listMailQueues() {
        Response source = Send("GET", "mailQueues", "");
        return parseStringArray(source.text);
    }

    public JSONObject getMailQueueDetails(String queueName) {
        Response source = Send("GET", "mailQueues/" + encode(queueName), "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    public JSONArray listMailQueueMails(String queueName, Integer limit) {
        String path = "mailQueues/" + encode(queueName) + "/mails";
        if (limit != null) {
            path += "?limit=" + limit;
        }
        Response source = Send("GET", path, "");
        try {
            return new JSONArray(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONArray();
        }
    }

    public String deleteMailsFromQueueTask(String queueName, String sender, String name, String recipient) {
        StringBuilder path = new StringBuilder("mailQueues/" + encode(queueName) + "/mails?");
        if (sender != null) {
            path.append("sender=").append(encode(sender));
        } else if (name != null) {
            path.append("name=").append(encode(name));
        } else if (recipient != null) {
            path.append("recipient=").append(encode(recipient));
        }
        Response source = Send("DELETE", path.toString(), "");
        return extractTaskId(source);
    }

    public String clearMailQueueTask(String queueName) {
        Response source = Send("DELETE", "mailQueues/" + encode(queueName) + "/mails", "");
        return extractTaskId(source);
    }

    public boolean flushMailQueue(String queueName) {
        JSONObject body = new JSONObject();
        try {
            body.put("delayed", false);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return false;
        }
        Response source = Send("PATCH", "mailQueues/" + encode(queueName) + "?delayed=true", body.toString());
        return source.code == 204;
    }

    public String republishNotProcessedMailsTask(String queueName, String olderThan) {
        Response source = Send("POST", "mailQueues/" + encode(queueName) + "?action=RepublishNotProcessedMails&olderThan=" + encode(olderThan), "");
        return extractTaskId(source);
    }

    public String updateMailQueueBrowseStartTask(String queueName) {
        Response source = Send("POST", "mailQueues/" + encode(queueName) + "?action=updateBrowseStart", "");
        return extractTaskId(source);
    }

    // DLP
    public JSONObject getDlpRules(String senderDomain) {
        Response source = Send("GET", "dlp/rules/" + encode(senderDomain), "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    public boolean storeDlpRules(String senderDomain, JSONObject rules) {
        Response source = Send("PUT", "dlp/rules/" + encode(senderDomain), rules.toString());
        return source.code == 204;
    }

    public boolean removeDlpRules(String senderDomain) {
        Response source = Send("DELETE", "dlp/rules/" + encode(senderDomain), "");
        return source.code == 204;
    }

    public JSONObject getDlpRule(String senderDomain, String ruleId) {
        Response source = Send("GET", "dlp/rules/" + encode(senderDomain) + "/rules/" + encode(ruleId), "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    // Sieve quotas
    public Integer getDefaultSieveQuota() {
        Response source = Send("GET", "sieve/quota/default", "");
        return source.code == 200 ? parseInt(source.text) : null;
    }

    public boolean setDefaultSieveQuota(int quota) {
        Response source = Send("PUT", "sieve/quota/default", String.valueOf(quota));
        return source.code == 204;
    }

    public boolean removeDefaultSieveQuota() {
        Response source = Send("DELETE", "sieve/quota/default", "");
        return source.code == 204;
    }

    public Integer getUserSieveQuota(String user) {
        Response source = Send("GET", "sieve/quota/users/" + encode(user), "");
        return source.code == 200 ? parseInt(source.text) : null;
    }

    public boolean setUserSieveQuota(String user, int quota) {
        Response source = Send("PUT", "sieve/quota/users/" + encode(user), String.valueOf(quota));
        return source.code == 204;
    }

    public boolean removeUserSieveQuota(String user) {
        Response source = Send("DELETE", "sieve/quota/users/" + encode(user), "");
        return source.code == 204;
    }

    // Blobs and JMAP uploads
    public String runBlobGarbageCollectionTask(String scope, Double associatedProbability, Integer expectedBlobCount) {
        StringBuilder path = new StringBuilder("blobs");
        if (scope != null && !scope.isEmpty()) {
            path.append("?scope=").append(encode(scope));
        }
        if (associatedProbability != null) {
            path.append(path.indexOf("?") >= 0 ? "&" : "?").append("associatedProbability=").append(associatedProbability);
        }
        if (expectedBlobCount != null) {
            path.append(path.indexOf("?") >= 0 ? "&" : "?").append("expectedBlobCount=").append(expectedBlobCount);
        }
        Response source = Send("DELETE", path.toString(), "");
        return extractTaskId(source);
    }

    public String cleanJmapUploadsTask() {
        Response source = Send("DELETE", "jmap/uploads?scope=expired", "");
        return extractTaskId(source);
    }

    // Event dead letter
    public String[] listDeadLetterGroups() {
        Response source = Send("GET", "events/deadLetter/groups", "");
        return parseStringArray(source.text);
    }

    public String[] listDeadLetterEvents(String group) {
        Response source = Send("GET", "events/deadLetter/groups/" + encode(group), "");
        return parseStringArray(source.text);
    }

    public JSONObject getDeadLetterEvent(String group, String insertionId) {
        Response source = Send("GET", "events/deadLetter/groups/" + encode(group) + "/" + encode(insertionId), "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    public boolean deleteDeadLetterEvent(String group, String insertionId) {
        Response source = Send("DELETE", "events/deadLetter/groups/" + encode(group) + "/" + encode(insertionId), "");
        return source.code == 204;
    }

    public boolean deleteDeadLetterGroupEvents(String group) {
        Response source = Send("DELETE", "events/deadLetter/groups/" + encode(group), "");
        return source.code == 204;
    }

    public String redeliverAllDeadLetterEventsTask() {
        Response source = Send("POST", "events/deadLetter?action=reDeliver", "");
        return extractTaskId(source);
    }

    public String redeliverDeadLetterGroupEventsTask(String group) {
        Response source = Send("POST", "events/deadLetter/groups/" + encode(group), "");
        return extractTaskId(source);
    }

    public String redeliverDeadLetterEventTask(String group, String insertionId) {
        Response source = Send("POST", "events/deadLetter/groups/" + encode(group) + "/" + encode(insertionId) + "?action=reDeliver", "");
        return extractTaskId(source);
    }

    // Deleted messages vault
    public String restoreDeletedMessagesTask(String user, JSONObject query) {
        Response source = Send("POST", "deletedMessages/users/" + encode(user) + "?action=restore", query.toString());
        return extractTaskId(source);
    }

    public String exportDeletedMessagesTask(String user, String exportTo, JSONObject query) {
        Response source = Send("POST", "deletedMessages/users/" + encode(user) + "?action=export&exportTo=" + encode(exportTo), query.toString());
        return extractTaskId(source);
    }

    public String purgeDeletedMessagesTask() {
        Response source = Send("DELETE", "deletedMessages?scope=expired", "");
        return extractTaskId(source);
    }

    public String permanentlyRemoveDeletedMessageTask(String user, String messageId) {
        Response source = Send("DELETE", "deletedMessages/users/" + encode(user) + "/messages/" + encode(messageId), "");
        return extractTaskId(source);
    }

    // Tasks
    public JSONObject getTaskDetails(String taskId) {
        Response source = Send("GET", "tasks/" + encode(taskId), "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    public JSONObject awaitTask(String taskId, String timeout) {
        String path = "tasks/" + encode(taskId) + "/await";
        if (timeout != null && !timeout.isEmpty()) {
            path += "?timeout=" + encode(timeout);
        }
        Response source = Send("GET", path, "");
        try {
            return new JSONObject(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONObject();
        }
    }

    public boolean cancelTask(String taskId) {
        Response source = Send("DELETE", "tasks/" + encode(taskId), "");
        return source.code == 204;
    }

    public JSONArray listTasks(String status, String type, Integer offset, Integer limit) {
        StringBuilder path = new StringBuilder("tasks");
        boolean hasQuery = false;
        if (status != null && !status.isEmpty()) {
            path.append(hasQuery ? "&" : "?").append("status=").append(encode(status));
            hasQuery = true;
        }
        if (type != null && !type.isEmpty()) {
            path.append(hasQuery ? "&" : "?").append("type=").append(encode(type));
            hasQuery = true;
        }
        if (offset != null) {
            path.append(hasQuery ? "&" : "?").append("offset=").append(offset);
            hasQuery = true;
        }
        if (limit != null) {
            path.append(hasQuery ? "&" : "?").append("limit=").append(limit);
            hasQuery = true;
        }
        Response source = Send("GET", path.toString(), "");
        if (!isSuccess(source.code)) {
            LOG.error("listTasks failed: HTTP " + source.code + " " + source.text);
            return new JSONArray();
        }
        try {
            return new JSONArray(source.text);
        } catch (JSONException e) {
            LOG.error("Cannot parse tasks response: " + source.text, e);
            return new JSONArray();
        }
    }

    // Server administration
    public boolean reloadCertificates(Integer port) {
        String path = "servers?reload-certificate";
        if (port != null) {
            path += "&port=" + port;
        }
        Response source = Send("POST", path, "");
        return source.code == 204;
    }

    public boolean disconnectUser(String user) {
        Response source = Send("DELETE", "servers/channels/" + encode(user), "");
        return source.code == 204;
    }

    public boolean disconnectAllUsers() {
        Response source = Send("DELETE", "servers/channels", "");
        return source.code == 204;
    }

    public boolean disconnectUsers(String[] users) {
        JSONArray body = new JSONArray();
        if (users != null) {
            for (String user : users) {
                body.put(user);
            }
        }
        Response source = Send("DELETE", "servers/channels", body.toString());
        return source.code == 204;
    }

    public String[] listConnectedUsers() {
        Response source = Send("GET", "servers/connectedUsers", "");
        return parseStringArray(source.text);
    }

    public JSONArray listUserChannels(String user) {
        Response source = Send("GET", "servers/channels/" + encode(user), "");
        try {
            return new JSONArray(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONArray();
        }
    }

    public JSONArray listAllChannels() {
        Response source = Send("GET", "servers/channels", "");
        try {
            return new JSONArray(source.text);
        } catch (JSONException e) {
            LOG.error(e.toString());
            return new JSONArray();
        }
    }

    // Send email over webAdmin
    public boolean sendEmail(String mimeMessage) {
        Response source = SendRaw("POST", "mail-transfer-service", mimeMessage, "message/rfc822");
        return isSuccess(source.code);
    }

    private Response SendRaw(String method, String path, String body, String contentType) {
        URI url;

        try {
            url = new URI(jamesuiConfiguration.getJamesApiUrl() + "/" + path);
        } catch (URISyntaxException e) {
            LOG.error(e.toString());
            return new Response(500, "{}");
        }
        HttpRequest request = HttpRequest.newBuilder()
            .uri(url)
            .header("X-Applet", "java")
            .header("Content-Type", contentType)
            .method(method, BodyPublishers.ofString(body))
            .build();

        HttpResponse<String> response;
        try {
            HttpClient client = HttpClient.newHttpClient();
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            LOG.error(e.toString());
            return new Response(500, "{}");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.error(e.toString());
            return new Response(500, "{}");
        }

        if (response.statusCode() >= 400) {
            LOG.error("Apache James response error " + response.statusCode() + ": " + response.body());
        }

        LOG.debug("Server response: " + response.body());
        return new Response(response.statusCode(), response.body());
    }
}
