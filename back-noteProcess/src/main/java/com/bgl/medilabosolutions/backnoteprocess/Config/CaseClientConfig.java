package com.bgl.medilabosolutions.backnoteprocess.Config;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class CaseClientConfig {

//    @Bean
//    public RestClient caseRestClient(
//            @Value("${case.service.url:http://back-case:8082}") String baseUrl
//    ) {
//        return RestClient.builder().baseUrl(baseUrl).build();
//    }

    @Bean
    public RestClient caseRestClient(
            @Value("${case.service.url:http://back-case:8082}") String baseUrl) {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestInterceptor((request, body, execution) -> {
                    ServletRequestAttributes attrs = (ServletRequestAttributes)
                            RequestContextHolder.getRequestAttributes();
                    if (attrs != null) {
                        String auth = attrs.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                        if (auth != null) {
                            request.getHeaders().set(HttpHeaders.AUTHORIZATION, auth);
                        }
                    }
                    return execution.execute(request, body);
                })
                .build();
    }

}
