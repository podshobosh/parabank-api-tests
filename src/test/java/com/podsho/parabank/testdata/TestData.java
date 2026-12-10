package com.podsho.parabank.testdata;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Loads named test cases from JSON files under testdata/, keeping data out of
 * the feature files.
 */
public class TestData {
    private static final String ACCOUNT_ID_PLACEHOLDER = "{accountId}";
    private static final String CUSTOMER_ID_PLACEHOLDER = "{customerId}";

    public static Map<String, Object> validParamsFor(String endpoint, String accountId, String customerId) {
        Map<String, Object> params = validRequest(endpoint);
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            if (ACCOUNT_ID_PLACEHOLDER.equals(entry.getValue())) {
                entry.setValue(accountId);
            }
            if (CUSTOMER_ID_PLACEHOLDER.equals(entry.getValue())) {
                entry.setValue(customerId);
            }
        }
        return params;
    }

    public static LoginCase invalidLogin(String name) {
        try (InputStream in = TestData.class.getClassLoader().getResourceAsStream("testdata/invalidLogins.json")) {
            if (in == null) {
                throw new IllegalArgumentException("testdata/invalidLogins.json not found on the classpath");
            }

            LoginCase[] cases = new ObjectMapper().readValue(in, LoginCase[].class);

            for (LoginCase c : cases) {
                if (c.getName().equals(name)) {
                    return c;
                }
            }
            throw new IllegalArgumentException("No login case named: " + name);
        } catch (IOException e) {
            throw new RuntimeException("Could not read invalidLogins.json", e);
        }
    }

    public static Map<String, Object> validRequest(String endpoint) { // new, goes here
        try (InputStream in = TestData.class.getClassLoader().getResourceAsStream("testdata/validRequests.json")) {
            if (in == null) {
                throw new IllegalArgumentException("testdata/validRequests.json not found on the classpath");
            }

            Map<String, Map<String, Object>> requests = new ObjectMapper().readValue(in,
                    new TypeReference<Map<String, Map<String, Object>>>() {
                    });

            Map<String, Object> params = requests.get(endpoint);
            if (params == null) {
                throw new IllegalArgumentException("No valid request defined for endpoint: " + endpoint);
            }
            return params;
            
        } catch (IOException e) {
            throw new RuntimeException("Could not read validRequests.json", e);
        }
    }

}
