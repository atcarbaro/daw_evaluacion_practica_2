package com.cibertec.evaluacion2.configuration;

import com.cibertec.evaluacion2.dtos.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> manejarEstado(ResponseStatusException ex, HttpServletRequest solicitud) {
        return responder(ex.getStatusCode(), ex.getReason(), solicitud);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarValidacion(MethodArgumentNotValidException ex,
                                                          HttpServletRequest solicitud) {
        String mensaje = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return responder(HttpStatus.BAD_REQUEST, mensaje, solicitud);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> manejarJson(HttpServletRequest solicitud) {
        return responder(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud debe ser un JSON válido", solicitud);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> manejarTipo(HttpServletRequest solicitud) {
        return responder(HttpStatus.BAD_REQUEST, "El identificador del libro debe ser un entero", solicitud);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarError(Exception ex, HttpServletRequest solicitud) {
        if (ex instanceof org.springframework.web.ErrorResponse respuesta && respuesta.getStatusCode().is4xxClientError()) {
            return responder(respuesta.getStatusCode(), "La solicitud no pudo procesarse", solicitud);
        }
        log.error("Error interno al atender {}", solicitud.getRequestURI(), ex);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor", solicitud);
    }

    private ResponseEntity<ErrorResponse> responder(HttpStatusCode estado, String mensaje,
                                                    HttpServletRequest solicitud) {
        ErrorResponse respuesta = new ErrorResponse();
        respuesta.setTimestamp(Instant.now());
        respuesta.setStatus(estado.value());
        respuesta.setError(HttpStatus.valueOf(estado.value()).getReasonPhrase());
        respuesta.setMessage(mensaje);
        respuesta.setPath(solicitud.getRequestURI());
        return ResponseEntity.status(estado).body(respuesta);
    }
}
