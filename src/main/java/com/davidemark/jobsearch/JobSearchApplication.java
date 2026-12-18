package com.davidemark.jobsearch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

// Event listeners between modules run asynchronously (see docs/adr/0012).
// The digest is sent on a schedule (see docs/adr/0013).
@EnableAsync
@EnableScheduling
@SpringBootApplication
public class JobSearchApplication {

    public static void main(String[] args) {
        SpringApplication.run(JobSearchApplication.class, args);
    }
}
