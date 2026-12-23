package pay.tante.tz.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class CorsConfig {

  @Bean
  public CorsFilter corsFilter(CorsConfigurationSource corsConfigurationSource)
  {
    return new CorsFilter(corsConfigurationSource);
  }

  @Bean
  public CorsConfigurationSource corsConfigurationSource(CorsProperties corsProperties)
  {
    CorsConfiguration configuration = new CorsConfiguration();

    //Allowed Origins
    configuration.setAllowCredentials(corsProperties.isAllowCredentials());
    configuration.setAllowedOrigins(corsProperties.getAllowedOrigins());
    configuration.setAllowedMethods(corsProperties.getAllowedMethods());

    //Headers
    configuration.setAllowedHeaders(corsProperties.getAllowedHeaders());
    configuration.setExposedHeaders(corsProperties.getExposedHeaders());

    //Map url with configurations
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
  }
}
