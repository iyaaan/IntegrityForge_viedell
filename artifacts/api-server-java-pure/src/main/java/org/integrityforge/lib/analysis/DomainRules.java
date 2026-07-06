package org.integrityforge.lib.analysis;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class DomainRules {

    private static final ObjectMapper mapper = new ObjectMapper();
    public static Map<String, Object> DOMAIN_RULES = new HashMap<>();

    static {
        try (InputStream is = DomainRules.class.getResourceAsStream("/domain_rules.json")) {
            if (is != null) {
                Map<String, Object> data = mapper.readValue(is, Map.class);
                if (data != null && data.containsKey("domains")) {
                    DOMAIN_RULES = (Map<String, Object>) data.get("domains");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static Map<String, Object> getDomains() {
        return DOMAIN_RULES;
    }
}
