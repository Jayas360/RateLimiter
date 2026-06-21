package com.limiter.custom_annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimited {
    int seconds() default 1;
    int requests() default 0;

    // Unique name for this endpoints bucket
    String bucketName() default "";

    // Rate limit by user, IP or user per end point
    LimitBy limitBy() default LimitBy.USER;

    enum LimitBy{
        USER, IP, USER_AND_ENDPOINT
    }
}
