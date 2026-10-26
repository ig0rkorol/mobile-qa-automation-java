package io.github.ig0rkorol.qa.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

/** Root Spring configuration: picks up all framework components and the run settings. */
@Configuration
@ComponentScan("io.github.ig0rkorol.qa")
@PropertySource("classpath:framework.properties")
public class FrameworkConfig {
}
