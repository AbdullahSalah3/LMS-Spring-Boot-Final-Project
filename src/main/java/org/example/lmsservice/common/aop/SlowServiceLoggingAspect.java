package org.example.lmsservice.common.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
public class SlowServiceLoggingAspect {
    private static final long SLOW_METHOD_THRESHOLD_MILLIS = 500;

    @Around("execution(public * org.example.lmsservice..service..*(..))")
    public Object logSlowServiceMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            long durationMillis = (System.nanoTime() - start) / 1_000_000;
            if (durationMillis > SLOW_METHOD_THRESHOLD_MILLIS) {
                log.warn("Slow service method {} took {} ms", joinPoint.getSignature().toShortString(), durationMillis);
            }
        }
    }
}