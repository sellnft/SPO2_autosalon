package org.example.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class ApplicationExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> statusException(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of(
                "status", ex.getStatusCode().value(),
                "message", ex.getReason() == null ? ex.getStatusCode().toString() : ex.getReason()
        ));
    }

    // 404 — сущность не найдена
    @ExceptionHandler({AnnouncementNotFoundException.class, UserNotFoundException.class})
    public ResponseEntity<Map<String, Object>> notFoundExceptionsHandler(Exception ex) {
        Map<String, Object> response = Map.of(
                "status", HttpStatus.NOT_FOUND,
                "message", ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler({
            IllegalArgumentException.class
    })
    public ResponseEntity<Map<String, Object>> badRequestExceptionHandler(Exception ex) {
        Map<String, Object> response = Map.of(
                "status", HttpStatus.BAD_REQUEST,
                "message", ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler({UserAlreadyExistsException.class, VinAlreadyExistsException.class})
    public ResponseEntity<Map<String, Object>> alreadyExistsHandler(Exception ex) {
        Map<String, Object> response = Map.of(
                "status", HttpStatus.CONFLICT,
                "message", ex.getMessage()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, Object> response = new HashMap<>();
        response.put("status", HttpStatus.BAD_REQUEST);

        String errorMessage = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage() != null ? error.getDefaultMessage() : "Ошибка валидации")
                .findFirst()
                .orElse("Ошибка валидации");

        response.put("message", errorMessage);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }
}
