package com.quickbite.order.config;

 
import org.springframework.beans.factory.annotation.Value;
import java.time.Duration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;


@Configuration
public class RestClientConfig {

	@Value("${restaurant.service.url}")
	private String restaurantServiceUrl;
	
	
	@Value("${inventory.service.url}")
	private String inventoryServiceUrl;
	
	
	@Value("${payment.service.url}")
	private String paymentServiceUrl;
	
	
	@Bean
	public RestClient restaurantRestClient() {
		
	 
		
		return RestClient.builder().baseUrl(restaurantServiceUrl).requestFactory(requestFactory()).build();
	}
	
	@Bean
	public RestClient inventoryRestClient() {
		
		
		return RestClient.builder().baseUrl(inventoryServiceUrl).requestFactory(requestFactory()).build();
	}
	
	@Bean
	public RestClient paymentRestClient() {
		
		
		return RestClient.builder().baseUrl(paymentServiceUrl).requestFactory(requestFactory()).build();
	}
	
	public SimpleClientHttpRequestFactory  requestFactory() {
		
		  SimpleClientHttpRequestFactory factory =
		            new SimpleClientHttpRequestFactory();

		    factory.setConnectTimeout(Duration.ofSeconds(2));
		    factory.setReadTimeout(Duration.ofSeconds(5));
		    
		    return factory;
		
	}
	
}

