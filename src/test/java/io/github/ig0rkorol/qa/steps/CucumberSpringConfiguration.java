package io.github.ig0rkorol.qa.steps;

import org.springframework.test.context.ContextConfiguration;

import io.cucumber.spring.CucumberContextConfiguration;
import io.github.ig0rkorol.qa.config.FrameworkConfig;

/** Wires Cucumber glue to the framework's Spring context (one context for the whole run). */
@CucumberContextConfiguration
@ContextConfiguration(classes = FrameworkConfig.class)
public class CucumberSpringConfiguration {
}
