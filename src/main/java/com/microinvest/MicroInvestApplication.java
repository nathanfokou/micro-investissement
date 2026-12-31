package com.microinvest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MicroInvestApplication {
  public static void main(String[] args) {
    SpringApplication.run(MicroInvestApplication.class, args);
  }
}
