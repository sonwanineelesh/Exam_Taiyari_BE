package com.examprep.neon;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Service
public class NeonFunctionService {
    private final RestClient restClient;
    private final String functionUrl;

    public NeonFunctionService(Environment environment) {
        String branchId = environment.getProperty("NEON_BRANCH_ID");
        String hostSuffix = environment.getProperty("NEON_FUNCTION_HOST_SUFFIX");
        this.functionUrl = StringUtils.hasText(branchId) && StringUtils.hasText(hostSuffix)
            ? "https://" + branchId + "-hello." + hostSuffix.replaceFirst("^\\.+", "") + "/"
            : "";
        this.restClient = RestClient.create();
    }

    public String hello() {
        if (!StringUtils.hasText(functionUrl)) {
            throw new IllegalStateException("Neon Function environment variables are not configured");
        }
        return restClient.get().uri(functionUrl).retrieve().body(String.class);
    }
}
