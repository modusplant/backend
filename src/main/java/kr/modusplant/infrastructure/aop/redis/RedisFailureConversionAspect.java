package kr.modusplant.infrastructure.aop.redis;

import kr.modusplant.shared.exception.ConnectionFailedException;
import org.aopalliance.intercept.MethodInterceptor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.Cursor;
import org.springframework.stereotype.Component;

import static kr.modusplant.shared.exception.enums.GeneralErrorCode.CONNECTION_FAILED;

@Aspect
@Component
public class RedisFailureConversionAspect {

    // opsFor*()와 bound*Ops()가 반환하는 객체는 빈이 아니며 프록시가 아닌 원본 템플릿으로 명령을 실행하므로, 별도의 프록시로 감싼다.
    @Around("execution(* org.springframework.data.redis.core.RedisOperations.opsFor*(..))"
            + " || execution(* org.springframework.data.redis.core.RedisOperations.bound*Ops(..))")
    public Object convertFailureOfReturnedOperations(ProceedingJoinPoint joinPoint) throws Throwable {
        Object operations = proceedWithFailureConversion(joinPoint::proceed);
        return operations == null ? null : createFailureConvertingProxy(operations);
    }

    @Around("execution(* org.springframework.data.redis.core.RedisOperations.*(..))"
            + " && !execution(* org.springframework.data.redis.core.RedisOperations.opsFor*(..))"
            + " && !execution(* org.springframework.data.redis.core.RedisOperations.bound*Ops(..))")
    public Object convertFailure(ProceedingJoinPoint joinPoint) throws Throwable {
        return proceedWithFailureConversion(joinPoint::proceed);
    }

    private Object proceedWithFailureConversion(RedisInvocation redisInvocation) throws Throwable {
        try {
            Object result = redisInvocation.proceed();
            // 커서는 순회하는 동안에도 Redis 명령을 실행한다.
            return result instanceof Cursor<?> ? createFailureConvertingProxy(result) : result;
        } catch (DataAccessException e) {
            throw new ConnectionFailedException(CONNECTION_FAILED, "redis", e);
        }
    }

    private Object createFailureConvertingProxy(Object target) {
        ProxyFactory proxyFactory = new ProxyFactory(target);
        proxyFactory.addAdvice((MethodInterceptor) invocation -> proceedWithFailureConversion(invocation::proceed));
        return proxyFactory.getProxy(getClass().getClassLoader());
    }

    @FunctionalInterface
    private interface RedisInvocation {
        Object proceed() throws Throwable;
    }
}
