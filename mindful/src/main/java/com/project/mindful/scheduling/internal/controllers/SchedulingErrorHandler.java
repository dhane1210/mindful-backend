package com.project.mindful.scheduling.internal.controllers;

import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = AppointmentController.class)
class SchedulingErrorHandler {
    @ExceptionHandler({PessimisticLockingFailureException.class, jakarta.persistence.LockTimeoutException.class,
            jakarta.persistence.PessimisticLockException.class})
    ResponseEntity<Void> retryScheduling() {
        return ResponseEntity.status(503).header("Retry-After", "1").build();
    }
}
