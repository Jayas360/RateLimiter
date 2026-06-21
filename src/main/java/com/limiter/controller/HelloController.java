package com.limiter.controller;

import com.limiter.custom_annotations.RateLimited;
import com.limiter.services.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @Autowired
    private UserService userService;

    @GetMapping("/hello")
    @RateLimited(seconds = 1, requests = 5)
    public ResponseEntity<String> getHello(HttpServletRequest httpServletRequest) {

        System.out.println("request served");
        return ResponseEntity.ok("Hello! How are you. This is my first CI/CD project.");
    }

    @GetMapping("/hello2")
    @RateLimited(
            requests = 1,
            limitBy = RateLimited.LimitBy.IP,
            bucketName = "hello"
    )
    public ResponseEntity<String> getHello2(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {

        System.out.println("request served");
        System.out.println("=============================================");
        String remainingLimit = httpServletResponse.getHeader("X-RateLimit-Remaining");
        return ResponseEntity.ok("Hello! " + "Remaining limit: " + remainingLimit);
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<String> getUser(@PathVariable("id") String userId) {
        String response = userService.getUser(userId);

        return ResponseEntity.ok(response);
    }
}
