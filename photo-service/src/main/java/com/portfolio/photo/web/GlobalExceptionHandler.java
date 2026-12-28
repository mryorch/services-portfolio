package com.portfolio.photo.web;

import com.portfolio.photo.service.InvalidPhotoException;
import com.portfolio.photo.service.PhotoNotFoundException;
import com.portfolio.photo.service.UnsupportedPhotoTypeException;
import com.portfolio.photo.storage.StorageException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(PhotoNotFoundException.class)
    ProblemDetail notFound(PhotoNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({InvalidPhotoException.class, ConstraintViolationException.class})
    ProblemDetail badRequest(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(UnsupportedPhotoTypeException.class)
    ProblemDetail unsupported(UnsupportedPhotoTypeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail tooLarge(MaxUploadSizeExceededException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, "El fichero supera el tamaño máximo permitido");
    }

    @ExceptionHandler(StorageException.class)
    ProblemDetail storage(StorageException ex) {
        log.error("Fallo en el almacenamiento de objetos", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Error en el servicio de almacenamiento");
    }
}
