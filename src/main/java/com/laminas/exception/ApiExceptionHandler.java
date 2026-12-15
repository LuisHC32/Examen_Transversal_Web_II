package com.laminas.exception;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.laminas.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

/** Traduce errores de validación, negocio y persistencia al formato único de la API. */
@RestControllerAdvice
public class ApiExceptionHandler {

	private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleInvalid(MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<String> details = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> error.getField() + ": " + error.getDefaultMessage())
				.toList();
		return respond(HttpStatus.BAD_REQUEST, "Los datos enviados no son válidos", request, details);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ErrorResponse> handleConstraint(ConstraintViolationException exception,
			HttpServletRequest request) {
		List<String> details = exception.getConstraintViolations().stream()
				.map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
				.toList();
		return respond(HttpStatus.BAD_REQUEST, "Los datos enviados no son válidos", request, details);
	}

	@ExceptionHandler({
			HttpMessageNotReadableException.class,
			MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class,
			MissingServletRequestPartException.class
	})
	public ResponseEntity<ErrorResponse> handleUnreadable(Exception exception, HttpServletRequest request) {
		String message = exception instanceof MissingServletRequestPartException
				? "La solicitud debe incluir la parte file"
				: "El cuerpo o un parámetro de la solicitud no es válido";
		return respond(HttpStatus.BAD_REQUEST, message, request, List.of());
	}

	@ExceptionHandler(BusinessRuleException.class)
	public ResponseEntity<ErrorResponse> handleRule(BusinessRuleException exception, HttpServletRequest request) {
		return respond(HttpStatus.BAD_REQUEST, exception.getMessage(), request, List.of());
	}

	@ExceptionHandler(NotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException exception, HttpServletRequest request) {
		return respond(HttpStatus.NOT_FOUND, exception.getMessage(), request, List.of());
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ErrorResponse> handleConflict(ConflictException exception, HttpServletRequest request) {
		return respond(HttpStatus.CONFLICT, exception.getMessage(), request, List.of());
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ErrorResponse> handleData(DataIntegrityViolationException exception,
			HttpServletRequest request) {
		LOG.warn("Conflicto de integridad en {}", request.getRequestURI());
		return respond(HttpStatus.CONFLICT, "El registro entra en conflicto con datos existentes", request, List.of());
	}

	@ExceptionHandler({PhotoTooLargeException.class, MaxUploadSizeExceededException.class})
	public ResponseEntity<ErrorResponse> handleTooLarge(Exception exception, HttpServletRequest request) {
		return respond(HttpStatus.CONTENT_TOO_LARGE, "La foto no puede superar 5 MB", request, List.of());
	}

	@ExceptionHandler(MultipartException.class)
	public ResponseEntity<ErrorResponse> handleMultipart(MultipartException exception, HttpServletRequest request) {
		if (exception.getCause() instanceof MaxUploadSizeExceededException) {
			return respond(HttpStatus.CONTENT_TOO_LARGE, "La foto no puede superar 5 MB", request, List.of());
		}
		return respond(HttpStatus.BAD_REQUEST, "No se pudo leer el archivo enviado", request, List.of());
	}

	@ExceptionHandler(UnsupportedPhotoException.class)
	public ResponseEntity<ErrorResponse> handleMedia(UnsupportedPhotoException exception, HttpServletRequest request) {
		return respond(HttpStatus.UNSUPPORTED_MEDIA_TYPE, exception.getMessage(), request, List.of());
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException exception, HttpServletRequest request) {
		return respond(HttpStatus.NOT_FOUND, "No existe el recurso solicitado", request, List.of());
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethod(HttpRequestMethodNotSupportedException exception,
			HttpServletRequest request) {
		return respond(HttpStatus.METHOD_NOT_ALLOWED, "El método HTTP no está permitido", request, List.of());
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleUnsupportedMedia(HttpMediaTypeNotSupportedException exception,
			HttpServletRequest request) {
		return respond(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "El tipo de contenido no está soportado", request, List.of());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
		LOG.error("Error no controlado en {}", request.getRequestURI(), exception);
		return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error interno", request, List.of());
	}

	private ResponseEntity<ErrorResponse> respond(HttpStatus status, String message, HttpServletRequest request,
			List<String> details) {
		String error = status == HttpStatus.CONTENT_TOO_LARGE ? "Payload Too Large" : status.getReasonPhrase();
		ErrorResponse body = new ErrorResponse(Instant.now(), status.value(), error, message, request.getRequestURI(),
				details);
		return ResponseEntity.status(status).body(body);
	}
}
